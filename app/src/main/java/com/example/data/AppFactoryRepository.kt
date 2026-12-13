package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class AppFactoryRepository(
    private val db: FirebaseFirestore? = null,
    private val auth: FirebaseAuth? = null,
    appContext: Context? = null
) {
    private val context: Context? = try {
        appContext?.applicationContext
    } catch (_: Throwable) {
        null
    }

    private val localAppsByUser = MutableStateFlow<Map<String, List<GeneratedApp>>>(emptyMap())

    constructor(context: Context) : this(
        db = safeFirestore(context),
        auth = safeFirebaseAuth(),
        appContext = context
    )

    private fun isCloudAuthenticated(userId: String): Boolean = try {
        db != null && auth?.currentUser?.uid == userId && !userId.startsWith("local_")
    } catch (_: Throwable) {
        false
    }

    fun observeApps(userId: String): Flow<List<GeneratedApp>> = channelFlow {
        if (userId.isBlank()) {
            send(emptyList())
            return@channelFlow
        }

        val initialLocal = ensureUserLoaded(userId)
        send(initialLocal)

        val localJob = launch {
            localAppsByUser
                .map { it[userId] ?: emptyList() }
                .collectLatest { localList ->
                    send(localList)
                }
        }

        if (isCloudAuthenticated(userId) && db != null) {
            val path = "users/$userId/apps"
            launch {
                try {
                    db.collection("users")
                        .document(userId)
                        .collection("apps")
                        .orderBy("updatedAt", Query.Direction.DESCENDING)
                        .snapshots()
                        .map { snapshot ->
                            snapshot.toObjects(
                                GeneratedApp::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val exceptionToLog = firestoreError ?: (error as? Exception)
                            if (exceptionToLog != null) {
                                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                            }
                            Log.w(TAG, "Cloud snapshot fallback to local storage for $userId", error)
                        }
                        .collectLatest { cloudApps ->
                            val merged = mergeCloudWithLocal(userId, cloudApps)
                            saveLocalApps(userId, merged)
                        }
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.w(TAG, "Unable to attach cloud apps observer; running offline", t)
                }
            }
        }

        awaitCloseSafely(localJob)
    }

    private suspend fun awaitCloseSafely(job: kotlinx.coroutines.Job) {
        try {
            job.join()
        } catch (e: CancellationException) {
            job.cancel()
            throw e
        }
    }

    suspend fun createApp(
        userId: String,
        prompt: String,
        blueprint: GeneratedAppBlueprint
    ): Result<String> {
        var docPath = "users/$userId/apps"
        return try {
            val cleanTitle = blueprint.title.trim().take(120).ifBlank { "New App" }
            val cleanTagline = blueprint.tagline.trim().take(240)
            val cleanPrompt = prompt.trim().take(2000).ifBlank { cleanTitle }
            val cleanCategory = blueprint.category.trim().take(40).ifBlank { "Tools" }
            val cleanIconKey = blueprint.iconKey.trim().take(40).ifBlank { "sparkles" }
            val cleanAccentHex = normalizeHex(blueprint.accentHex)
            val cleanFeatures = blueprint.features.map { it.trim().take(120) }.filter { it.isNotEmpty() }.take(10)
            val cleanHtml = blueprint.htmlCode.trim().take(200_000)
            require(cleanHtml.length >= 10) { "Generated app code is too short." }

            val useCloud = isCloudAuthenticated(userId) && db != null
            val docRef = if (useCloud) {
                try {
                    db!!.collection("users")
                        .document(userId)
                        .collection("apps")
                        .document()
                } catch (_: Throwable) {
                    null
                }
            } else {
                null
            }
            val appId = docRef?.id ?: "local_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            if (docRef != null) {
                docPath = docRef.path
            }

            val now = Timestamp.now()
            val newApp = GeneratedApp(
                id = appId,
                userId = userId,
                title = cleanTitle,
                tagline = cleanTagline,
                prompt = cleanPrompt,
                category = cleanCategory,
                iconKey = cleanIconKey,
                accentHex = cleanAccentHex,
                features = cleanFeatures,
                htmlCode = cleanHtml,
                appStateJson = "{}",
                favorite = false,
                runCount = 0L,
                createdAt = now,
                updatedAt = now
            )

            // Save locally first so offline / private-space mode always works instantaneously
            val existing = ensureUserLoaded(userId)
            saveLocalApps(userId, listOf(newApp) + existing.filterNot { it.id == appId })

            if (docRef != null) {
                try {
                    val payload = mapOf(
                        "userId" to userId,
                        "title" to cleanTitle,
                        "tagline" to cleanTagline,
                        "prompt" to cleanPrompt,
                        "category" to cleanCategory,
                        "iconKey" to cleanIconKey,
                        "accentHex" to cleanAccentHex,
                        "features" to cleanFeatures,
                        "htmlCode" to cleanHtml,
                        "appStateJson" to "{}",
                        "favorite" to false,
                        "runCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(payload).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    handleFirestoreError(e, OperationType.CREATE, docPath)
                }
            }

            Result.success(appId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refineApp(
        userId: String,
        appId: String,
        refinePrompt: String,
        blueprint: GeneratedAppBlueprint
    ): Result<Unit> {
        val docPath = "users/$userId/apps/$appId"
        return try {
            require(appId.isNotBlank()) { "Invalid app ID" }

            val cleanTitle = blueprint.title.trim().take(120).ifBlank { "Updated App" }
            val cleanTagline = blueprint.tagline.trim().take(240)
            val cleanPrompt = refinePrompt.trim().take(2000).ifBlank { cleanTitle }
            val cleanCategory = blueprint.category.trim().take(40).ifBlank { "Tools" }
            val cleanIconKey = blueprint.iconKey.trim().take(40).ifBlank { "sparkles" }
            val cleanAccentHex = normalizeHex(blueprint.accentHex)
            val cleanFeatures = blueprint.features.map { it.trim().take(120) }.filter { it.isNotEmpty() }.take(10)
            val cleanHtml = blueprint.htmlCode.trim().take(200_000)
            require(cleanHtml.length >= 10) { "Generated app code is incomplete." }

            val now = Timestamp.now()
            val updatedList = ensureUserLoaded(userId).map { existing ->
                if (existing.id == appId) {
                    existing.copy(
                        title = cleanTitle,
                        tagline = cleanTagline,
                        prompt = cleanPrompt,
                        category = cleanCategory,
                        iconKey = cleanIconKey,
                        accentHex = cleanAccentHex,
                        features = cleanFeatures,
                        htmlCode = cleanHtml,
                        updatedAt = now
                    )
                } else {
                    existing
                }
            }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            saveLocalApps(userId, updatedList)

            if (isCloudAuthenticated(userId) && db != null && !appId.startsWith("local_")) {
                try {
                    db.collection("users")
                        .document(userId)
                        .collection("apps")
                        .document(appId)
                        .update(
                            mapOf(
                                "title" to cleanTitle,
                                "tagline" to cleanTagline,
                                "prompt" to cleanPrompt,
                                "category" to cleanCategory,
                                "iconKey" to cleanIconKey,
                                "accentHex" to cleanAccentHex,
                                "features" to cleanFeatures,
                                "htmlCode" to cleanHtml,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    handleFirestoreError(e, OperationType.UPDATE, docPath)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(
        userId: String,
        appId: String,
        favorite: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/apps/$appId"
        return try {
            require(appId.isNotBlank()) { "Invalid app ID" }

            val now = Timestamp.now()
            val updated = ensureUserLoaded(userId).map { app ->
                if (app.id == appId) app.copy(favorite = favorite, updatedAt = now) else app
            }
            saveLocalApps(userId, updated)

            if (isCloudAuthenticated(userId) && db != null && !appId.startsWith("local_")) {
                try {
                    db.collection("users")
                        .document(userId)
                        .collection("apps")
                        .document(appId)
                        .update(
                            mapOf(
                                "favorite" to favorite,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    handleFirestoreError(e, OperationType.UPDATE, docPath)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementRunCount(
        userId: String,
        appId: String
    ): Result<Unit> {
        val docPath = "users/$userId/apps/$appId"
        return try {
            require(appId.isNotBlank()) { "Invalid app ID" }

            val now = Timestamp.now()
            val updated = ensureUserLoaded(userId).map { app ->
                if (app.id == appId) app.copy(runCount = app.runCount + 1L, updatedAt = now) else app
            }
            saveLocalApps(userId, updated)

            if (isCloudAuthenticated(userId) && db != null && !appId.startsWith("local_")) {
                try {
                    db.collection("users")
                        .document(userId)
                        .collection("apps")
                        .document(appId)
                        .update(
                            mapOf(
                                "runCount" to FieldValue.increment(1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    handleFirestoreError(e, OperationType.UPDATE, docPath)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteApp(
        userId: String,
        appId: String
    ): Result<Unit> {
        val docPath = "users/$userId/apps/$appId"
        return try {
            require(appId.isNotBlank()) { "Invalid app ID" }

            val remaining = ensureUserLoaded(userId).filterNot { it.id == appId }
            saveLocalApps(userId, remaining)

            if (isCloudAuthenticated(userId) && db != null && !appId.startsWith("local_")) {
                try {
                    db.collection("users")
                        .document(userId)
                        .collection("apps")
                        .document(appId)
                        .delete()
                        .await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    handleFirestoreError(e, OperationType.DELETE, docPath)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAllApps(userId: String): Result<Unit> {
        val colPath = "users/$userId/apps"
        return try {
            saveLocalApps(userId, emptyList())

            if (isCloudAuthenticated(userId) && db != null) {
                try {
                    val snapshot = db.collection("users")
                        .document(userId)
                        .collection("apps")
                        .get()
                        .await()
                    if (!snapshot.isEmpty) {
                        val batch = db.batch()
                        snapshot.documents.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    handleFirestoreError(e, OperationType.DELETE, colPath)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun ensureUserLoaded(userId: String): List<GeneratedApp> {
        val cached = localAppsByUser.value[userId]
        if (cached != null) return cached
        val disk = readLocalAppsFromDisk(userId)
        localAppsByUser.value = localAppsByUser.value + (userId to disk)
        return disk
    }

    private fun saveLocalApps(userId: String, apps: List<GeneratedApp>) {
        localAppsByUser.value = localAppsByUser.value + (userId to apps)
        writeLocalAppsToDisk(userId, apps)
    }

    private fun mergeCloudWithLocal(
        userId: String,
        cloudApps: List<GeneratedApp>
    ): List<GeneratedApp> {
        val localOnly = ensureUserLoaded(userId).filter { it.id.startsWith("local_") }
        val byId = LinkedHashMap<String, GeneratedApp>()
        cloudApps.forEach { byId[it.id] = it }
        localOnly.forEach { byId.putIfAbsent(it.id, it) }
        return byId.values.sortedByDescending { it.updatedAt?.seconds ?: 0L }
    }

    private fun readLocalAppsFromDisk(userId: String): List<GeneratedApp> {
        val ctx = context ?: return emptyList()
        return try {
            val prefs = ctx.getSharedPreferences(LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(appsKeyFor(userId), null) ?: return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val featuresArr = obj.optJSONArray("features") ?: JSONArray()
                    val features = buildList {
                        for (j in 0 until featuresArr.length()) {
                            featuresArr.optString(j)?.takeIf { it.isNotBlank() }?.let(::add)
                        }
                    }
                    val createdSec = obj.optLong("createdAtSec", 0L)
                    val updatedSec = obj.optLong("updatedAtSec", createdSec)
                    add(
                        GeneratedApp(
                            id = obj.optString("id"),
                            userId = obj.optString("userId", userId),
                            title = obj.optString("title"),
                            tagline = obj.optString("tagline"),
                            prompt = obj.optString("prompt"),
                            category = obj.optString("category", "Tools"),
                            iconKey = obj.optString("iconKey", "sparkles"),
                            accentHex = normalizeHex(obj.optString("accentHex", "#7C3AED")),
                            features = features,
                            htmlCode = obj.optString("htmlCode"),
                            appStateJson = obj.optString("appStateJson", "{}"),
                            favorite = obj.optBoolean("favorite", false),
                            runCount = obj.optLong("runCount", 0L),
                            createdAt = if (createdSec > 0L) Timestamp(createdSec, 0) else null,
                            updatedAt = if (updatedSec > 0L) Timestamp(updatedSec, 0) else null
                        )
                    )
                }
            }.filter { it.id.isNotBlank() && it.htmlCode.isNotBlank() }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun writeLocalAppsToDisk(userId: String, apps: List<GeneratedApp>) {
        val ctx = context ?: return
        try {
            val arr = JSONArray()
            apps.take(MAX_LOCAL_APPS).forEach { app ->
                val featuresArr = JSONArray()
                app.features.forEach { featuresArr.put(it) }
                val obj = JSONObject().apply {
                    put("id", app.id)
                    put("userId", app.userId)
                    put("title", app.title)
                    put("tagline", app.tagline)
                    put("prompt", app.prompt)
                    put("category", app.category)
                    put("iconKey", app.iconKey)
                    put("accentHex", app.accentHex)
                    put("features", featuresArr)
                    put("htmlCode", app.htmlCode)
                    put("appStateJson", app.appStateJson)
                    put("favorite", app.favorite)
                    put("runCount", app.runCount)
                    put("createdAtSec", app.createdAt?.seconds ?: 0L)
                    put("updatedAtSec", app.updatedAt?.seconds ?: (app.createdAt?.seconds ?: 0L))
                }
                arr.put(obj)
            }
            ctx.getSharedPreferences(LOCAL_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(appsKeyFor(userId), arr.toString())
                .apply()
        } catch (_: Throwable) {
        }
    }

    private fun appsKeyFor(userId: String): String {
        val safe = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
        return "apps_$safe"
    }

    private fun normalizeHex(raw: String): String {
        val trimmed = raw.trim()
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(trimmed)) {
            trimmed
        } else {
            "#7C3AED"
        }
    }

    companion object {
        private const val TAG = "AppFactoryRepository"
        private const val LOCAL_PREFS_NAME = "app_factory_local_apps"
        private const val MAX_LOCAL_APPS = 100

        fun safeFirestore(context: Context): FirebaseFirestore? = try {
            val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(databaseId)
        } catch (_: Throwable) {
            null
        }

        fun safeFirebaseAuth(): FirebaseAuth? = try {
            Firebase.auth
        } catch (_: Throwable) {
            null
        }

        fun createSafe(context: Context): AppFactoryRepository = AppFactoryRepository(
            db = safeFirestore(context),
            auth = safeFirebaseAuth(),
            appContext = context
        )
    }
}
