package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_PREFS_NAME = "com.example.appcheck.debug.prefs"
private const val DEBUG_TOKEN_KEY = "appcheck_debug_token"
private const val DEBUG_STORAGE_VERSION_KEY = "appcheck_debug_storage_version"
private const val DEBUG_STORAGE_VERSION = 1

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

        if (!debugToken.isNullOrEmpty()) {
            storeDebugTokenEncrypted(context, debugToken)
            Log.d(TAG, "App Check debug secret configured successfully.")
        } else {
            Log.w(TAG, "No debug token found in Intent extra.")
        }

        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
        Log.d(TAG, "DebugAppCheckProviderFactory installed.")
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check (${e.javaClass.simpleName})")
    }
}

private fun storeDebugTokenEncrypted(context: Context, token: String) {
    try {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SCHEME)
        val prefs = EncryptedSharedPreferences.create(
            DEBUG_PREFS_NAME,
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        val storedVersion = prefs.getInt(DEBUG_STORAGE_VERSION_KEY, 0)
        if (storedVersion != 0 && storedVersion != DEBUG_STORAGE_VERSION) {
            prefs.edit().clear().commit()
            Log.w(TAG, "Storage version mismatch — cleared stale debug token.")
        }

        prefs.edit()
            .putInt(DEBUG_STORAGE_VERSION_KEY, DEBUG_STORAGE_VERSION)
            .putString(DEBUG_TOKEN_KEY, token)
            .commit()
    } catch (e: Exception) {
        Log.e(TAG, "Failed to encrypt debug token (${e.javaClass.simpleName})")
    }
}

/**
 * Clears the stored debug token. Call this when rotating the debug token
 * or when a compromise is suspected. After clearing, a new debug token must
 * be supplied via Intent extra before App Check can operate in debug mode.
 */
fun clearDebugToken(context: Context) {
    try {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SCHEME)
        val prefs = EncryptedSharedPreferences.create(
            DEBUG_PREFS_NAME,
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        prefs.edit().clear().commit()
        Log.w(TAG, "Debug token cleared — rotation required.")
    } catch (e: Exception) {
        Log.e(TAG, "Failed to clear debug token (${e.javaClass.simpleName})")
    }
}
