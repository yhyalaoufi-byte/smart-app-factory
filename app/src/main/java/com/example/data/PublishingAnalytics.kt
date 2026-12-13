package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppPreferences
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyVisitPoint(
    val dayKey: String,
    val shortLabel: String,
    val visitors: Int
)

data class CountryStatItem(
    val countryCode: String,
    val countryName: String,
    val flagEmoji: String,
    val visitors: Int
)

data class PublishingAnalyticsSnapshot(
    val visitsCount: Int = 1,
    val totalUsersCount: Int = 1,
    val lifetimeAppsCreated: Int = 0,
    val todayVisitorsCount: Int = 1,
    val weeklyVisitors: List<DailyVisitPoint> = emptyList(),
    val topCountries: List<CountryStatItem> = emptyList(),
    val liveNowCount: Int = 1,
    val sharesCount: Int = 0,
    val exportsCount: Int = 0,
    val firebaseSynced: Boolean = false,
    val isRefreshing: Boolean = false,
    val lastSyncedEpochMs: Long = 0L
)

object PublishingAnalytics {
    private const val TAG = "PublishingAnalytics"
    private const val PREFS_NAME = "app_factory_analytics"

    private const val KEY_VISITS = "visits_count"
    private const val KEY_TOTAL_USERS = "total_users_count"
    private const val KEY_REGISTERED_DEVICES = "registered_devices_json"
    private const val KEY_LIFETIME_APPS = "lifetime_apps_created"
    private const val KEY_DAILY_VISITS = "daily_visits_json"
    private const val KEY_COUNTRY_STATS = "country_stats_json"
    private const val KEY_ACTIVE_PRESENCE = "active_presence_json"
    private const val KEY_SHARES = "shares_count"
    private const val KEY_EXPORTS = "exports_count"
    private const val KEY_FIREBASE_SYNCED = "firebase_synced"
    private const val KEY_LAST_SYNC_MS = "last_sync_ms"

    private const val LIVE_WINDOW_MS = 5 * 60 * 1000L

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()

    private val _stats = MutableStateFlow(PublishingAnalyticsSnapshot())
    val stats: StateFlow<PublishingAnalyticsSnapshot> = _stats.asStateFlow()

    fun refresh(context: Context) {
        try {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val todayKey = formatDayKey(0)

            val visits = prefs.getInt(KEY_VISITS, 1).coerceAtLeast(1)
            val devices = readDeviceSet(prefs)
            val localUsers = maxOf(devices.size, prefs.getInt(KEY_TOTAL_USERS, 1)).coerceAtLeast(1)
            val apps = prefs.getInt(KEY_LIFETIME_APPS, 0).coerceAtLeast(0)
            val dailyMap = readDailyMap(prefs)
            val todayCount = (dailyMap[todayKey] ?: 1).coerceAtLeast(1)
            val weekly = buildLast7Days(dailyMap, todayCount)
            val countries = readCountryList(prefs, appCtx)
            val liveCount = countActiveLocalSessions(prefs)

            _stats.value = PublishingAnalyticsSnapshot(
                visitsCount = visits,
                totalUsersCount = localUsers,
                lifetimeAppsCreated = apps,
                todayVisitorsCount = todayCount,
                weeklyVisitors = weekly,
                topCountries = countries,
                liveNowCount = liveCount.coerceAtLeast(1),
                sharesCount = prefs.getInt(KEY_SHARES, 0).coerceAtLeast(0),
                exportsCount = prefs.getInt(KEY_EXPORTS, 0).coerceAtLeast(0),
                firebaseSynced = prefs.getBoolean(KEY_FIREBASE_SYNCED, false),
                isRefreshing = _stats.value.isRefreshing,
                lastSyncedEpochMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L)
            )
        } catch (_: Throwable) {
        }
    }

    fun recordVisit(context: Context) {
        try {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val deviceId = safeDeviceId(appCtx)
            val todayKey = formatDayKey(0)
            val country = resolveCountryInfo(appCtx)

            val nextVisits = prefs.getInt(KEY_VISITS, 0) + 1
            val devices = readDeviceSet(prefs).toMutableSet()
            val isNewLocalDevice = devices.add(deviceId)
            val nextTotalUsers = maxOf(devices.size, prefs.getInt(KEY_TOTAL_USERS, 0))

            val dailyMap = readDailyMap(prefs).toMutableMap()
            dailyMap[todayKey] = (dailyMap[todayKey] ?: 0) + 1

            val countryMap = readCountryMap(prefs).toMutableMap()
            val existingCountry = countryMap[country.countryCode]
            countryMap[country.countryCode] = CountryStatItem(
                countryCode = country.countryCode,
                countryName = country.countryName,
                flagEmoji = country.flagEmoji,
                visitors = (existingCountry?.visitors ?: 0) + 1
            )

            val presenceMap = readPresenceMap(prefs).toMutableMap()
            presenceMap[deviceId] = System.currentTimeMillis()
            val cutoff = System.currentTimeMillis() - LIVE_WINDOW_MS
            val prunedPresence = presenceMap.filterValues { it >= cutoff }

            prefs.edit()
                .putInt(KEY_VISITS, nextVisits)
                .putInt(KEY_TOTAL_USERS, nextTotalUsers)
                .putString(KEY_REGISTERED_DEVICES, JSONArray(devices.toList()).toString())
                .putString(KEY_DAILY_VISITS, encodeDailyMap(dailyMap))
                .putString(KEY_COUNTRY_STATS, encodeCountryMap(countryMap))
                .putString(KEY_ACTIVE_PRESENCE, encodePresenceMap(prunedPresence))
                .apply()

            refresh(appCtx)

            ioScope.launch {
                syncVisitToFirebase(
                    context = appCtx,
                    deviceId = deviceId,
                    todayKey = todayKey,
                    country = country,
                    languageCode = resolveLanguageTag(appCtx),
                    isNewLocalDevice = isNewLocalDevice
                )
            }
        } catch (_: Throwable) {
        }
    }

    fun recordAppCreated(context: Context) {
        try {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val nextApps = prefs.getInt(KEY_LIFETIME_APPS, 0) + 1
            prefs.edit().putInt(KEY_LIFETIME_APPS, nextApps).apply()
            refresh(appCtx)

            val todayKey = formatDayKey(0)
            ioScope.launch {
                syncAppCreatedToFirebase(appCtx, todayKey)
            }
        } catch (_: Throwable) {
        }
    }

    fun recordShare(context: Context) {
        try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val next = prefs.getInt(KEY_SHARES, 0) + 1
            prefs.edit().putInt(KEY_SHARES, next).apply()
            refresh(context)
        } catch (_: Throwable) {
        }
    }

    fun recordExportOrInstall(context: Context) {
        try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val next = prefs.getInt(KEY_EXPORTS, 0) + 1
            prefs.edit().putInt(KEY_EXPORTS, next).apply()
            refresh(context)
        } catch (_: Throwable) {
        }
    }

    fun sendPresenceHeartbeat(context: Context) {
        try {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val deviceId = safeDeviceId(appCtx)
            val country = resolveCountryInfo(appCtx)
            val nowMs = System.currentTimeMillis()
            val presenceMap = readPresenceMap(prefs).toMutableMap()
            presenceMap[deviceId] = nowMs
            val cutoff = nowMs - LIVE_WINDOW_MS
            prefs.edit()
                .putString(KEY_ACTIVE_PRESENCE, encodePresenceMap(presenceMap.filterValues { it >= cutoff }))
                .apply()
            refresh(appCtx)

            ioScope.launch {
                syncPresenceOnly(appCtx, deviceId, country.countryCode)
            }
        } catch (_: Throwable) {
        }
    }

    fun refreshAdminDashboardFromCloud(context: Context) {
        val appCtx = context.applicationContext
        _stats.value = _stats.value.copy(isRefreshing = true)
        ioScope.launch {
            try {
                syncDashboardSnapshotFromFirebase(appCtx)
            } finally {
                _stats.value = _stats.value.copy(isRefreshing = false)
            }
        }
    }

    private suspend fun syncVisitToFirebase(
        context: Context,
        deviceId: String,
        todayKey: String,
        country: CountryInfo,
        languageCode: String,
        isNewLocalDevice: Boolean
    ) {
        syncMutex.withLock {
            val uid = safeAuthUid() ?: return
            val db = safeFirestore(context) ?: return
            try {
                // 1. Register or update device doc
                val deviceRef = db.collection("analytics_devices").document(deviceId)
                val deviceSnap = deviceRef.get().await()
                val isNewCloudDevice = !deviceSnap.exists()
                if (isNewCloudDevice) {
                    val payload = mapOf(
                        "userId" to uid,
                        "deviceId" to deviceId,
                        "countryCode" to country.countryCode,
                        "countryName" to country.countryName,
                        "languageCode" to languageCode,
                        "visitCount" to 1,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                    deviceRef.set(payload).await()
                } else {
                    deviceRef.update(
                        mapOf(
                            "countryCode" to country.countryCode,
                            "countryName" to country.countryName,
                            "languageCode" to languageCode,
                            "visitCount" to FieldValue.increment(1),
                            "lastSeenAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                // 2. Global summary atomic increment
                val summaryRef = db.collection("analytics_global").document("summary")
                val summarySnap = summaryRef.get().await()
                val userInc = if (isNewCloudDevice || isNewLocalDevice) 1L else 0L
                if (!summarySnap.exists()) {
                    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    summaryRef.set(
                        mapOf(
                            "totalVisitors" to prefs.getInt(KEY_VISITS, 1).coerceAtLeast(1),
                            "totalUsers" to prefs.getInt(KEY_TOTAL_USERS, 1).coerceAtLeast(1),
                            "totalAppsCreated" to prefs.getInt(KEY_LIFETIME_APPS, 0).coerceAtLeast(0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val updates = mutableMapOf<String, Any>(
                        "totalVisitors" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (userInc > 0L) {
                        updates["totalUsers"] = FieldValue.increment(userInc)
                    }
                    summaryRef.update(updates).await()
                }

                // 3. Daily bucket increment
                val dailyRef = db.collection("analytics_daily").document(todayKey)
                val dailySnap = dailyRef.get().await()
                if (!dailySnap.exists()) {
                    dailyRef.set(
                        mapOf(
                            "dayKey" to todayKey,
                            "visitors" to 1,
                            "appsCreated" to 0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    dailyRef.update(
                        mapOf(
                            "visitors" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                // 4. Country breakdown increment
                val countryRef = db.collection("analytics_countries").document(country.countryCode)
                val countrySnap = countryRef.get().await()
                if (!countrySnap.exists()) {
                    countryRef.set(
                        mapOf(
                            "countryCode" to country.countryCode,
                            "countryName" to country.countryName,
                            "visitors" to 1,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    countryRef.update(
                        mapOf(
                            "countryName" to country.countryName,
                            "visitors" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                // 5. Presence heartbeat
                upsertPresence(db, uid, deviceId, country.countryCode)

                // 6. Pull fresh remote aggregate back into local backup
                syncDashboardSnapshotFromFirebaseLocked(context, db)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                handleFirestoreError(t, OperationType.WRITE, "analytics_global/summary")
                Log.w(TAG, "Firebase analytics sync unavailable; using localStorage backup", t)
            }
        }
    }

    private suspend fun syncAppCreatedToFirebase(context: Context, todayKey: String) {
        syncMutex.withLock {
            safeAuthUid() ?: return
            val db = safeFirestore(context) ?: return
            try {
                val summaryRef = db.collection("analytics_global").document("summary")
                val summarySnap = summaryRef.get().await()
                if (!summarySnap.exists()) {
                    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    summaryRef.set(
                        mapOf(
                            "totalVisitors" to prefs.getInt(KEY_VISITS, 1).coerceAtLeast(1),
                            "totalUsers" to prefs.getInt(KEY_TOTAL_USERS, 1).coerceAtLeast(1),
                            "totalAppsCreated" to prefs.getInt(KEY_LIFETIME_APPS, 1).coerceAtLeast(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    summaryRef.update(
                        mapOf(
                            "totalAppsCreated" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                val dailyRef = db.collection("analytics_daily").document(todayKey)
                val dailySnap = dailyRef.get().await()
                if (!dailySnap.exists()) {
                    dailyRef.set(
                        mapOf(
                            "dayKey" to todayKey,
                            "visitors" to 1,
                            "appsCreated" to 1,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    dailyRef.update(
                        mapOf(
                            "appsCreated" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                syncDashboardSnapshotFromFirebaseLocked(context, db)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                handleFirestoreError(t, OperationType.UPDATE, "analytics_global/summary")
                Log.w(TAG, "Firebase app-created sync fallback to local backup", t)
            }
        }
    }

    private suspend fun syncPresenceOnly(context: Context, deviceId: String, countryCode: String) {
        val uid = safeAuthUid() ?: return
        val db = safeFirestore(context) ?: return
        try {
            upsertPresence(db, uid, deviceId, countryCode)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
        }
    }

    private suspend fun upsertPresence(
        db: FirebaseFirestore,
        uid: String,
        deviceId: String,
        countryCode: String
    ) {
        val ref = db.collection("analytics_presence").document(deviceId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "deviceId" to deviceId,
                    "countryCode" to countryCode,
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "countryCode" to countryCode,
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend fun syncDashboardSnapshotFromFirebase(context: Context) {
        syncMutex.withLock {
            val uid = safeAuthUid()
            val db = safeFirestore(context)
            if (uid == null || db == null) {
                refresh(context)
                return
            }
            syncDashboardSnapshotFromFirebaseLocked(context, db)
        }
    }

    private suspend fun syncDashboardSnapshotFromFirebaseLocked(
        context: Context,
        db: FirebaseFirestore
    ) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            var mergedVisits = prefs.getInt(KEY_VISITS, 1).coerceAtLeast(1)
            var mergedUsers = prefs.getInt(KEY_TOTAL_USERS, 1).coerceAtLeast(1)
            var mergedApps = prefs.getInt(KEY_LIFETIME_APPS, 0).coerceAtLeast(0)
            val dailyMap = readDailyMap(prefs).toMutableMap()
            val countryMap = readCountryMap(prefs).toMutableMap()
            var liveNow = countActiveLocalSessions(prefs)

            // 1. Read global summary (allowed for any signed-in user)
            try {
                val summary = db.collection("analytics_global").document("summary").get().await()
                if (summary.exists()) {
                    val data = summary.data.orEmpty()
                    val remoteVisits = (data["totalVisitors"] as? Number)?.toInt() ?: 0
                    val remoteUsers = (data["totalUsers"] as? Number)?.toInt() ?: 0
                    val remoteApps = (data["totalAppsCreated"] as? Number)?.toInt() ?: 0
                    mergedVisits = maxOf(mergedVisits, remoteVisits)
                    mergedUsers = maxOf(mergedUsers, remoteUsers)
                    mergedApps = maxOf(mergedApps, remoteApps)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                handleFirestoreError(t, OperationType.GET, "analytics_global/summary")
            }

            // 2. Read last 7 days explicitly by dayKey (allowed for any signed-in user via allow get)
            for (offset in 0..6) {
                val key = formatDayKey(-offset)
                try {
                    val dayDoc = db.collection("analytics_daily").document(key).get().await()
                    if (dayDoc.exists()) {
                        val remoteDayVisitors = (dayDoc.get("visitors") as? Number)?.toInt() ?: 0
                        dailyMap[key] = maxOf(dailyMap[key] ?: 0, remoteDayVisitors)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }

            // 3. Admin-only collections (unique devices count, full top countries, live presence)
            try {
                val countriesSnap = db.collection("analytics_countries")
                    .orderBy("visitors", Query.Direction.DESCENDING)
                    .limit(10)
                    .get()
                    .await()
                countriesSnap.documents.forEach { doc ->
                    val code = doc.getString("countryCode") ?: doc.id
                    val name = doc.getString("countryName") ?: code
                    val visitors = (doc.get("visitors") as? Number)?.toInt() ?: 0
                    val prev = countryMap[code]?.visitors ?: 0
                    countryMap[code] = CountryStatItem(
                        countryCode = code,
                        countryName = name,
                        flagEmoji = flagForCountryCode(code),
                        visitors = maxOf(prev, visitors)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Non-admin viewer fallback: try reading own country doc by ID
                val localCountry = resolveCountryInfo(context)
                try {
                    val ownDoc = db.collection("analytics_countries")
                        .document(localCountry.countryCode)
                        .get()
                        .await()
                    if (ownDoc.exists()) {
                        val visitors = (ownDoc.get("visitors") as? Number)?.toInt() ?: 0
                        val prev = countryMap[localCountry.countryCode]?.visitors ?: 0
                        countryMap[localCountry.countryCode] = CountryStatItem(
                            countryCode = localCountry.countryCode,
                            countryName = localCountry.countryName,
                            flagEmoji = localCountry.flagEmoji,
                            visitors = maxOf(prev, visitors)
                        )
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                }
            }

            try {
                val devicesSnap = db.collection("analytics_devices").get().await()
                if (!devicesSnap.isEmpty) {
                    mergedUsers = maxOf(mergedUsers, devicesSnap.size())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }

            try {
                val presenceSnap = db.collection("analytics_presence").get().await()
                val cutoffMs = System.currentTimeMillis() - LIVE_WINDOW_MS
                val activeRemote = presenceSnap.documents.count { doc ->
                    val ts = doc.get("lastActiveAt") as? Timestamp
                    val millis = ts?.toDate()?.time ?: 0L
                    millis >= cutoffMs
                }
                if (activeRemote > 0) {
                    liveNow = maxOf(liveNow, activeRemote)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }

            val nowMs = System.currentTimeMillis()
            prefs.edit()
                .putInt(KEY_VISITS, mergedVisits)
                .putInt(KEY_TOTAL_USERS, mergedUsers)
                .putInt(KEY_LIFETIME_APPS, mergedApps)
                .putString(KEY_DAILY_VISITS, encodeDailyMap(dailyMap))
                .putString(KEY_COUNTRY_STATS, encodeCountryMap(countryMap))
                .putBoolean(KEY_FIREBASE_SYNCED, true)
                .putLong(KEY_LAST_SYNC_MS, nowMs)
                .apply()

            val todayKey = formatDayKey(0)
            val todayCount = (dailyMap[todayKey] ?: 1).coerceAtLeast(1)
            _stats.value = PublishingAnalyticsSnapshot(
                visitsCount = mergedVisits,
                totalUsersCount = mergedUsers,
                lifetimeAppsCreated = mergedApps,
                todayVisitorsCount = todayCount,
                weeklyVisitors = buildLast7Days(dailyMap, todayCount),
                topCountries = countryMap.values.sortedByDescending { it.visitors }.take(8),
                liveNowCount = liveNow.coerceAtLeast(1),
                sharesCount = prefs.getInt(KEY_SHARES, 0).coerceAtLeast(0),
                exportsCount = prefs.getInt(KEY_EXPORTS, 0).coerceAtLeast(0),
                firebaseSynced = true,
                isRefreshing = false,
                lastSyncedEpochMs = nowMs
            )
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Log.w(TAG, "Cloud dashboard sync fell back to local storage", t)
            refresh(context)
        }
    }

    private fun safeFirestore(context: Context): FirebaseFirestore? = try {
        val dbId = context.getString(R.string.firestore_database_id)
        if (dbId.isBlank()) null else FirebaseFirestore.getInstance(dbId)
    } catch (_: Throwable) {
        null
    }

    private fun safeAuthUid(): String? = try {
        Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
        null
    }

    private fun safeDeviceId(context: Context): String = try {
        PrivacyVault.getOrCreatePrivateSpaceUuid(context)
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(100)
            .ifBlank { "device_default" }
    } catch (_: Throwable) {
        "device_default"
    }

    private fun formatDayKey(dayOffset: Int): String {
        val cal = Calendar.getInstance()
        if (dayOffset != 0) cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun formatShortDayLabel(dayOffset: Int): String {
        val cal = Calendar.getInstance()
        if (dayOffset != 0) cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        return SimpleDateFormat("MM/dd", Locale.US).format(cal.time)
    }

    private fun buildLast7Days(
        dailyMap: Map<String, Int>,
        todayFallback: Int
    ): List<DailyVisitPoint> {
        val list = mutableListOf<DailyVisitPoint>()
        for (offset in 6 downTo 0) {
            val key = formatDayKey(-offset)
            val label = formatShortDayLabel(-offset)
            val count = if (offset == 0) {
                maxOf(dailyMap[key] ?: 0, todayFallback)
            } else {
                (dailyMap[key] ?: 0).coerceAtLeast(0)
            }
            list.add(DailyVisitPoint(dayKey = key, shortLabel = label, visitors = count))
        }
        return list
    }

    private fun readDeviceSet(prefs: android.content.SharedPreferences): Set<String> {
        return try {
            val raw = prefs.getString(KEY_REGISTERED_DEVICES, null) ?: return emptySet()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx)?.takeIf { it.isNotBlank() }
            }.toSet()
        } catch (_: Throwable) {
            emptySet()
        }
    }

    private fun readDailyMap(prefs: android.content.SharedPreferences): Map<String, Int> {
        return try {
            val raw = prefs.getString(KEY_DAILY_VISITS, null) ?: return emptyMap()
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = obj.optInt(k, 0).coerceAtLeast(0)
            }
            out
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun encodeDailyMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.entries.sortedByDescending { it.key }.take(30).forEach { (k, v) ->
            obj.put(k, v.coerceAtLeast(0))
        }
        return obj.toString()
    }

    private fun readCountryMap(prefs: android.content.SharedPreferences): Map<String, CountryStatItem> {
        return try {
            val raw = prefs.getString(KEY_COUNTRY_STATS, null) ?: return emptyMap()
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, CountryStatItem>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val code = keys.next()
                val item = obj.optJSONObject(code) ?: continue
                val name = item.optString("name", code).ifBlank { code }
                val count = item.optInt("count", 0).coerceAtLeast(0)
                out[code] = CountryStatItem(
                    countryCode = code,
                    countryName = name,
                    flagEmoji = flagForCountryCode(code),
                    visitors = count
                )
            }
            out
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun readCountryList(
        prefs: android.content.SharedPreferences,
        context: Context
    ): List<CountryStatItem> {
        val existing = readCountryMap(prefs).values.sortedByDescending { it.visitors }
        if (existing.isNotEmpty()) return existing.take(8)
        val fallback = resolveCountryInfo(context)
        return listOf(
            CountryStatItem(
                countryCode = fallback.countryCode,
                countryName = fallback.countryName,
                flagEmoji = fallback.flagEmoji,
                visitors = 1
            )
        )
    }

    private fun encodeCountryMap(map: Map<String, CountryStatItem>): String {
        val obj = JSONObject()
        map.values.forEach { item ->
            obj.put(
                item.countryCode,
                JSONObject().apply {
                    put("name", item.countryName)
                    put("count", item.visitors.coerceAtLeast(0))
                }
            )
        }
        return obj.toString()
    }

    private fun readPresenceMap(prefs: android.content.SharedPreferences): Map<String, Long> {
        return try {
            val raw = prefs.getString(KEY_ACTIVE_PRESENCE, null) ?: return emptyMap()
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out[k] = obj.optLong(k, 0L)
            }
            out
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun encodePresenceMap(map: Map<String, Long>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun countActiveLocalSessions(prefs: android.content.SharedPreferences): Int {
        val cutoff = System.currentTimeMillis() - LIVE_WINDOW_MS
        val active = readPresenceMap(prefs).count { (_, ts) -> ts >= cutoff }
        return active.coerceAtLeast(1)
    }

    private data class CountryInfo(
        val countryCode: String,
        val countryName: String,
        val flagEmoji: String
    )

    private fun resolveLanguageTag(context: Context): String {
        return try {
            val locale = Locale.getDefault()
            val lang = locale.language.ifBlank { AppPreferences.getLanguage(context).shortCode.lowercase(Locale.US) }
            val ctry = locale.country
            if (ctry.isNotBlank()) "$lang-$ctry" else lang
        } catch (_: Throwable) {
            "en-US"
        }
    }

    private fun resolveCountryInfo(context: Context): CountryInfo {
        return try {
            val locale = Locale.getDefault()
            val rawCountry = locale.country.uppercase(Locale.US)
            val code = if (rawCountry.length == 2 && rawCountry.all { it in 'A'..'Z' }) {
                rawCountry
            } else {
                when (AppPreferences.getLanguage(context)) {
                    AppLanguage.AR -> "DZ"
                    AppLanguage.FR -> "FR"
                    AppLanguage.ES -> "ES"
                    AppLanguage.DE -> "DE"
                    AppLanguage.TR -> "TR"
                    AppLanguage.HI -> "IN"
                    AppLanguage.EN -> when (locale.language.lowercase(Locale.US)) {
                        "ar" -> "DZ"
                        "fr" -> "FR"
                        "es" -> "ES"
                        "de" -> "DE"
                        "tr" -> "TR"
                        "hi" -> "IN"
                        else -> "US"
                    }
                }
            }
            val name = when (code) {
                "DZ" -> "Algeria"
                "US" -> "USA"
                "FR" -> "France"
                "SA" -> "Saudi Arabia"
                "MA" -> "Morocco"
                "TN" -> "Tunisia"
                "EG" -> "Egypt"
                "AE" -> "UAE"
                "GB" -> "UK"
                "CA" -> "Canada"
                "ES" -> "Spain"
                "DE" -> "Germany"
                "TR" -> "Turkey"
                "IN" -> "India"
                else -> Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code }.take(50)
            }
            CountryInfo(
                countryCode = code,
                countryName = name,
                flagEmoji = flagForCountryCode(code)
            )
        } catch (_: Throwable) {
            CountryInfo("US", "USA", "🇺🇸")
        }
    }

    private fun flagForCountryCode(code: String): String {
        val clean = code.uppercase(Locale.US)
        if (clean.length != 2 || clean.any { it !in 'A'..'Z' }) return "🌍"
        val first = Character.codePointAt(clean, 0) - 'A'.code + 0x1F1E6
        val second = Character.codePointAt(clean, 1) - 'A'.code + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    fun formatCompactDate(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        return try {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
        } catch (_: Throwable) {
            ""
        }
    }
}
