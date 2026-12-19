package com.example.core

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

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

    // PIN hashing keys
    private const val KEY_PIN_ALGO = "pin_algo"
    private const val KEY_PIN_SALT = "pin_salt"
    private const val KEY_PIN_HASH = "pin_hash"

    private const val ALGO_PBKDF2_SHA256 = "pbkdf2_sha256"
    private const val ALGO_PBKDF2_SHA1 = "pbkdf2_sha1"
    private const val ALGO_LEGACY_SHA256 = "legacy_sha256"

    private const val PBKDF2_ITERATIONS = 100_000
    private const val PBKDF2_KEY_LENGTH = 256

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

    // --- Salted PBKDF2 PIN Hashing (Zero plaintext PIN on disk or cloud) ---

    private fun pinKey(uid: String, suffix: String) = "$suffix$uid"

    private fun currentPbkdf2Algo(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ALGO_PBKDF2_SHA256
        } else {
            ALGO_PBKDF2_SHA1
        }

    suspend fun hasPinConfigured(context: Context, uid: String): Boolean {
        if (uid.isBlank()) return false
        return withContext(Dispatchers.IO) {
            val p = prefs(context)
            val algo = p.getString(pinKey(uid, KEY_PIN_ALGO), null)
            val salt = p.getString(pinKey(uid, KEY_PIN_SALT), null)
            val hash = p.getString(pinKey(uid, KEY_PIN_HASH), null)
            val isSupportedAlgo = algo == null ||
                algo == ALGO_PBKDF2_SHA256 ||
                algo == ALGO_PBKDF2_SHA1 ||
                algo == ALGO_LEGACY_SHA256
            isSupportedAlgo && !salt.isNullOrBlank() && !hash.isNullOrBlank()
        }
    }

    suspend fun savePin(context: Context, uid: String, rawPin: String): Boolean {
        val clean = rawPin.trim()
        if (uid.isBlank() || clean.length !in 4..8 || !clean.all { it.isDigit() }) {
            return false
        }
        return withContext(Dispatchers.IO) {
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val algo = currentPbkdf2Algo()
            val hash = computePbkdf2Hash(algo, salt, clean)
            prefs(context).edit()
                .putString(pinKey(uid, KEY_PIN_ALGO), algo)
                .putString(pinKey(uid, KEY_PIN_SALT), Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(pinKey(uid, KEY_PIN_HASH), Base64.encodeToString(hash, Base64.NO_WRAP))
                .commit()
        }
    }

    suspend fun verifyPin(context: Context, uid: String, candidatePin: String): Boolean {
        val clean = candidatePin.trim()
        if (uid.isBlank() || clean.isEmpty()) return false
        return withContext(Dispatchers.IO) {
            val p = prefs(context)
            // Hash legacy SHA-256 tidak memiliki key pin_algo
            val algo = p.getString(pinKey(uid, KEY_PIN_ALGO), null) ?: ALGO_LEGACY_SHA256
            val saltB64 = p.getString(pinKey(uid, KEY_PIN_SALT), null) ?: return@withContext false
            val hashB64 = p.getString(pinKey(uid, KEY_PIN_HASH), null) ?: return@withContext false

            val salt = runCatching { Base64.decode(saltB64, Base64.NO_WRAP) }
                .getOrElse { return@withContext false }
            val expectedHash = runCatching { Base64.decode(hashB64, Base64.NO_WRAP) }
                .getOrElse { return@withContext false }
            if (salt.isEmpty() || expectedHash.isEmpty()) return@withContext false

            val candidateHash = when (algo) {
                ALGO_PBKDF2_SHA256 -> {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return@withContext false
                    computePbkdf2Hash(ALGO_PBKDF2_SHA256, salt, clean)
                }
                ALGO_PBKDF2_SHA1 -> computePbkdf2Hash(ALGO_PBKDF2_SHA1, salt, clean)
                ALGO_LEGACY_SHA256 -> computeLegacySha256Hash(salt, clean)
                else -> return@withContext false
            }

            val match = MessageDigest.isEqual(expectedHash, candidateHash)
            val shouldUpgradeToCurrentAlgo = match && (
                algo == ALGO_LEGACY_SHA256 ||
                    (algo == ALGO_PBKDF2_SHA1 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                )

            if (shouldUpgradeToCurrentAlgo) {
                val newSalt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                val newAlgo = currentPbkdf2Algo()
                val newHash = computePbkdf2Hash(newAlgo, newSalt, clean)
                p.edit()
                    .putString(pinKey(uid, KEY_PIN_ALGO), newAlgo)
                    .putString(pinKey(uid, KEY_PIN_SALT), Base64.encodeToString(newSalt, Base64.NO_WRAP))
                    .putString(pinKey(uid, KEY_PIN_HASH), Base64.encodeToString(newHash, Base64.NO_WRAP))
                    .commit()
            }
            match
        }
    }

    suspend fun clearPin(context: Context, uid: String) {
        if (uid.isBlank()) return
        withContext(Dispatchers.IO) {
            prefs(context).edit()
                .remove(pinKey(uid, KEY_PIN_ALGO))
                .remove(pinKey(uid, KEY_PIN_SALT))
                .remove(pinKey(uid, KEY_PIN_HASH))
                .commit()
        }
    }

    private fun computePbkdf2Hash(algo: String, salt: ByteArray, pin: String): ByteArray {
        val algorithm = when (algo) {
            ALGO_PBKDF2_SHA256 -> "PBKDF2WithHmacSHA256"
            ALGO_PBKDF2_SHA1 -> "PBKDF2WithHmacSHA1"
            else -> throw IllegalArgumentException("Unsupported PIN algorithm: $algo")
        }
        val chars = pin.toCharArray()
        val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_LENGTH)
        return try {
            val factory = SecretKeyFactory.getInstance(algorithm)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun computeLegacySha256Hash(salt: ByteArray, pin: String): ByteArray {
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
        if (uid.isBlank()) return
        val p = prefs(context)
        p.edit()
            .remove(pinKey(uid, KEY_PIN_ALGO))
            .remove(pinKey(uid, KEY_PIN_SALT))
            .remove(pinKey(uid, KEY_PIN_HASH))
            .apply()
    }
}