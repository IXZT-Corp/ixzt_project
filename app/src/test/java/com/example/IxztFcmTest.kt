package com.example

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.example.core.IxztFcmTokenManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IxztFcmTokenManagerTest {

    @Test
    fun `storeToken and getStoredToken roundtrip preserves token`() {
        val context: Context = androidx.test.core.app.ApplicationProvider.getApplicationContext()
        val token = "fcm_token_abc123_def456"

        IxztFcmTokenManager.storeToken(context, token)
        val retrieved = IxztFcmTokenManager.getStoredToken(context)

        assertNotNull(retrieved)
        assertEquals(token, retrieved)
    }

    @Test
    fun `getStoredToken returns null when no token stored`() {
        val context: Context = androidx.test.core.app.ApplicationProvider.getApplicationContext()
        val retrieved = IxztFcmTokenManager.getStoredToken(context)
        assertNull(retrieved)
    }

    @Test
    fun `stored token uses EncryptedSharedPreferences`() {
        val context: Context = androidx.test.core.app.ApplicationProvider.getApplicationContext()
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SCHEME)
        val prefs = EncryptedSharedPreferences.create(
            "com.example.ixzt.fcm.prefs",
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        IxztFcmTokenManager.storeToken(context, "test_token_999")
        val raw = prefs.getString("fcm_registration_token", null)

        assertNotNull(raw)
        assertEquals("test_token_999", raw)
    }
}
