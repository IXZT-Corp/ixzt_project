package com.example.core

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.security.SecureRandom

object SecureStorage {
    private const val PREFS_NAME = "ixzt_secure_prefs"
    private const val ACCOUNTS_PREFS_NAME = "ixzt_secure_accounts"
    private const val LEGACY_PREFS = "ixzt_prefs"
    private const val LEGACY_ACCOUNTS_PREFS = "ixzt_saved_accounts"

    private const val KEY_ACCOUNTS_LIST = "accounts_v1"
    private const val KEY_DISMISSED_ANNOUNCEMENTS = "dismissed_announcements"
    private const val KEY_SEEN_WARN_NONCE = "seen_warn_nonce"
    private const val KEY_MIGRATED_LEGACY = "migrated_legacy_v1"
    private const val KEY_FCM_TOKEN = "fcm_token"

    private fun masterKey(context: Context): MasterKey =
        MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

    private fun openEncryptedPrefs(context: Context, name: String): SharedPreferences {
        val appCtx = context.applicationContext
        return try {
            EncryptedSharedPreferences.create(
                appCtx,
                name,
                masterKey(appCtx),
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // If Keystore entry was invalidated after OS backup/reinstall, recreate cleanly
            runCatching { appCtx.deleteSharedPreferences(name) }
            EncryptedSharedPreferences.create(
                appCtx,
                name,
                masterKey(appCtx),
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }
    }

    private fun prefs(context: Context): SharedPreferences {
        val secure = openEncryptedPrefs(context, PREFS_NAME)
        if (!secure.getBoolean(KEY_MIGRATED_LEGACY, false)) {
            migrateLegacyPrefs(context.applicationContext, secure)
        }
        return secure
    }

    private fun accountPrefs(context: Context): SharedPreferences =
        openEncryptedPrefs(context, ACCOUNTS_PREFS_NAME)

    private fun migrateLegacyPrefs(appCtx: Context, secure: SharedPreferences) {
        runCatching {
            val legacy = appCtx.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            val dismissed = legacy.getStringSet(KEY_DISMISSED_ANNOUNCEMENTS, emptySet()).orEmpty()
            val warnNonce = legacy.getLong(KEY_SEEN_WARN_NONCE, 0L)
            secure.edit()
                .apply {
                    if (dismissed.isNotEmpty()) putStringSet(KEY_DISMISSED_ANNOUNCEMENTS, dismissed)
                    if (warnNonce > 0L) putLong(KEY_SEEN_WARN_NONCE, warnNonce)
                    putBoolean(KEY_MIGRATED_LEGACY, true)
                }
                .apply()
            legacy.edit().clear().apply()
            appCtx.deleteSharedPreferences(LEGACY_PREFS)
        }
        runCatching {
            val legacyAcc = appCtx.getSharedPreferences(LEGACY_ACCOUNTS_PREFS, Context.MODE_PRIVATE)
            val rawAcc = legacyAcc.getString(KEY_ACCOUNTS_LIST, "").orEmpty()
            if (rawAcc.isNotBlank()) {
                accountPrefs(appCtx).edit().putString(KEY_ACCOUNTS_LIST, rawAcc).apply()
            }
            legacyAcc.edit().clear().apply()
            appCtx.deleteSharedPreferences(LEGACY_ACCOUNTS_PREFS)
        }
    }

    // --- Salted SHA-256 PIN Storage (Zero plaintext PIN on disk or cloud) ---
    // shortcut: one salted SHA-256 round is enough only while these prefs stay inside Keystore-backed
    // EncryptedSharedPreferences; upgrade to PBKDF2WithHmacSHA256 (versioned key + lazy rehash) if a hash ever leaves that storage

    fun hasPinConfigured(context: Context, uid: String): Boolean {
        if (uid.isBlank()) return false
        val p = prefs(context)
        return !p.getString("pin_hash_$uid", null).isNullOrBlank() &&
            !p.getString("pin_salt_$uid", null).isNullOrBlank()
    }

    fun savePin(context: Context, uid: String, rawPin: String): Boolean {
        val clean = rawPin.trim()
        if (uid.isBlank() || clean.length !in 4..8 || !clean.all { it.isDigit() }) {
            return false
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = computeSaltedHash(salt, clean)
        prefs(context).edit()
            .putString("pin_salt_$uid", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("pin_hash_$uid", Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
        return true
    }

    fun verifyPin(context: Context, uid: String, candidatePin: String): Boolean {
        val clean = candidatePin.trim()
        if (uid.isBlank() || clean.isEmpty()) return false
        val p = prefs(context)
        val saltB64 = p.getString("pin_salt_$uid", null) ?: return false
        val hashB64 = p.getString("pin_hash_$uid", null) ?: return false
        return try {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(hashB64, Base64.NO_WRAP)
            val candidateHash = computeSaltedHash(salt, clean)
            MessageDigest.isEqual(expectedHash, candidateHash)
        } catch (_: Exception) {
            false
        }
    }

    fun clearPin(context: Context, uid: String) {
        if (uid.isBlank()) return
        prefs(context).edit()
            .remove("pin_salt_$uid")
            .remove("pin_hash_$uid")
            .apply()
    }

    private fun computeSaltedHash(salt: ByteArray, pin: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        return digest.digest(pin.toByteArray(Charsets.UTF_8))
    }

    // --- FCM device token (device-scoped; the uid mapping lives in Firestore `fcm_tokens`) ---

    fun getFcmToken(context: Context): String =
        prefs(context).getString(KEY_FCM_TOKEN, "").orEmpty()

    fun setFcmToken(context: Context, token: String) {
        prefs(context).edit().putString(KEY_FCM_TOKEN, token).apply()
    }

    // --- Encrypted App & Session Preferences ---

    fun getDismissedAnnouncementIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_DISMISSED_ANNOUNCEMENTS, emptySet())?.toSet() ?: emptySet()

    fun dismissAnnouncement(context: Context, id: String) {
        val updated = getDismissedAnnouncementIds(context) + id
        prefs(context).edit().putStringSet(KEY_DISMISSED_ANNOUNCEMENTS, updated).apply()
    }

    fun getSeenWarningNonce(context: Context): Long =
        prefs(context).getLong(KEY_SEEN_WARN_NONCE, 0L)

    fun setSeenWarningNonce(context: Context, nonce: Long) {
        prefs(context).edit().putLong(KEY_SEEN_WARN_NONCE, nonce).apply()
    }

    fun getSavedAccountsRaw(context: Context): String =
        accountPrefs(context).getString(KEY_ACCOUNTS_LIST, "").orEmpty()

    fun setSavedAccountsRaw(context: Context, raw: String) {
        accountPrefs(context).edit().putString(KEY_ACCOUNTS_LIST, raw).apply()
    }

    fun clearUserSecrets(context: Context, uid: String) {
        clearPin(context, uid)
    }
}
