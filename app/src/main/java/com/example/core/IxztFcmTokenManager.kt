package com.example.core

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

private const val TAG = "IxztFcmTokenManager"
private const val PREFS_NAME = "com.example.ixzt.fcm.prefs"
private const val KEY_FCM_TOKEN = "fcm_registration_token"
private const val KEY_TOKEN_VERSION = "fcm_token_version"
private const val TOKEN_VERSION = 1

class IxztFcmTokenManager private constructor() {

    fun storeToken(context: Context, token: String) {
        try {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SCHEME)
            val prefs: SharedPreferences = EncryptedSharedPreferences.create(
                PREFS_NAME,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            val storedVersion = prefs.getInt(KEY_TOKEN_VERSION, 0)
            if (storedVersion != 0 && storedVersion != TOKEN_VERSION) {
                prefs.edit().clear().commit()
                Log.w(TAG, "Token version mismatch — cleared stale FCM token.")
            }

            prefs.edit()
                .putInt(KEY_TOKEN_VERSION, TOKEN_VERSION)
                .putString(KEY_FCM_TOKEN, token)
                .commit()
            Log.d(TAG, "FCM token stored securely.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to store FCM token (${e.javaClass.simpleName})")
        }
    }

    fun getStoredToken(context: Context): String? {
        return try {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SCHEME)
            val prefs: SharedPreferences = EncryptedSharedPreferences.create(
                PREFS_NAME,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            prefs.getString(KEY_FCM_TOKEN, null)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read FCM token (${e.javaClass.simpleName})")
            null
        }
    }

    companion object {
        @JvmStatic
        fun storeToken(context: Context, token: String) {
            IxztFcmTokenManager().storeToken(context, token)
        }

        @JvmStatic
        fun getStoredToken(context: Context): String? {
            return IxztFcmTokenManager().getStoredToken(context)
        }
    }
}
