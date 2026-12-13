package com.example.data

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Device-local privacy vault enforcing:
 * - Zero shared database usage for chat/prompts
 * - Unique UUID per visitor session
 * - Owner chat stored under ownerId only, never loaded for Viewers
 * - Empty chat on load for Viewers
 * - Salted PBKDF2-HMAC-SHA256 Owner password verification (no hardcoded passwords)
 */
object PrivacyVault {
    private const val PREFS_NAME = "app_factory_privacy_vault"
    private const val KEY_PRIVATE_SPACE_UUID = "private_space_uuid"
    private const val KEY_OWNER_PW_SALT = "owner_pw_salt"
    private const val KEY_OWNER_PW_HASH = "owner_pw_hash"
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256

    @Volatile
    private var cachedPrivateSpaceUuid: String? = null

    fun generateVisitorId(): String = try {
        UUID.randomUUID().toString()
    } catch (_: Throwable) {
        "visitor-${System.currentTimeMillis()}"
    }

    /**
     * Generates and persists a unique private space UUID safely with try/catch
     * so device storage errors never crash app startup.
     */
    fun getOrCreatePrivateSpaceUuid(context: Context): String {
        cachedPrivateSpaceUuid?.let { return it }
        return try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existing = prefs.getString(KEY_PRIVATE_SPACE_UUID, null)
            if (!existing.isNullOrBlank()) {
                cachedPrivateSpaceUuid = existing
                existing
            } else {
                val created = UUID.randomUUID().toString()
                prefs.edit().putString(KEY_PRIVATE_SPACE_UUID, created).apply()
                cachedPrivateSpaceUuid = created
                created
            }
        } catch (_: Throwable) {
            val fallback = try {
                UUID.randomUUID().toString()
            } catch (_: Throwable) {
                "space-${System.currentTimeMillis()}"
            }
            cachedPrivateSpaceUuid = fallback
            fallback
        }
    }

    fun hasOwnerPassword(context: Context): Boolean = try {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        !prefs.getString(KEY_OWNER_PW_SALT, null).isNullOrBlank() &&
            !prefs.getString(KEY_OWNER_PW_HASH, null).isNullOrBlank()
    } catch (_: Throwable) {
        false
    }

    fun setOwnerPassword(context: Context, password: String): Boolean = try {
        val clean = password.trim()
        if (clean.length < 4) {
            false
        } else {
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val hash = deriveHash(clean, salt)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_OWNER_PW_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_OWNER_PW_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
                .apply()
            true
        }
    } catch (_: Throwable) {
        false
    }

    fun verifyOwnerPassword(context: Context, candidate: String): Boolean = try {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saltB64 = prefs.getString(KEY_OWNER_PW_SALT, null)
        val hashB64 = prefs.getString(KEY_OWNER_PW_HASH, null)
        if (saltB64 == null || hashB64 == null) {
            false
        } else {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(hashB64, Base64.NO_WRAP)
            val candidateHash = deriveHash(candidate.trim(), salt)
            MessageDigest.isEqual(expectedHash, candidateHash)
        }
    } catch (_: Throwable) {
        false
    }

    fun saveOwnerChatMessage(context: Context, ownerId: String, message: String) {
        if (ownerId.isBlank() || message.isBlank()) return
        appendMessage(context, "owner_chat_${sanitizeKey(ownerId)}", message.trim().take(2000))
    }

    fun getOwnerChatMessages(context: Context, ownerId: String, isOwnerUnlocked: Boolean): List<String> {
        if (!isOwnerUnlocked || ownerId.isBlank()) return emptyList()
        return readMessages(context, "owner_chat_${sanitizeKey(ownerId)}")
    }

    fun clearOwnerChatMessages(context: Context, ownerId: String, isOwnerUnlocked: Boolean) {
        if (!isOwnerUnlocked || ownerId.isBlank()) return
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove("owner_chat_${sanitizeKey(ownerId)}")
                .apply()
        } catch (_: Throwable) {
        }
    }

    fun saveVisitorChatMessage(context: Context, visitorId: String, message: String) {
        if (visitorId.isBlank() || message.isBlank()) return
        appendMessage(context, "visitor_chat_${sanitizeKey(visitorId)}", message.trim().take(2000))
    }

    fun getVisitorChatMessages(context: Context, visitorId: String): List<String> {
        if (visitorId.isBlank()) return emptyList()
        return readMessages(context, "visitor_chat_${sanitizeKey(visitorId)}")
    }

    fun clearVisitorChatMessages(context: Context, visitorId: String) {
        if (visitorId.isBlank()) return
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove("visitor_chat_${sanitizeKey(visitorId)}")
                .apply()
        } catch (_: Throwable) {
        }
    }

    fun clearAllLocalPrivacyData(context: Context) {
        try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
            context.getSharedPreferences("app_factory_slugs", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
            cachedPrivateSpaceUuid = null
        } catch (_: Throwable) {
        }
    }

    private fun appendMessage(context: Context, storageKey: String, message: String) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existing = readMessages(context, storageKey).toMutableList()
            existing.add(0, message)
            val bounded = existing.take(40)
            val jsonArr = JSONArray().apply {
                bounded.forEach { put(it) }
            }
            prefs.edit().putString(storageKey, jsonArr.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    private fun readMessages(context: Context, storageKey: String): List<String> {
        return try {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(storageKey, null) ?: return emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx)?.takeIf { it.isNotBlank() }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun sanitizeKey(id: String): String = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private fun deriveHash(password: String, salt: ByteArray): ByteArray {
        return try {
            val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } catch (_: Throwable) {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt)
            digest.digest(password.toByteArray(Charsets.UTF_8))
        }
    }
}
