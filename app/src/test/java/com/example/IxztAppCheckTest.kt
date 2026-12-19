package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.core.configureAppCheck
import org.junit.Assert.assertDoesNotThrow
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IxztAppCheckTest {

    @Test
    fun `configureAppCheck does not crash with null intent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertDoesNotThrow {
            configureAppCheck(context, null)
        }
    }

    @Test
    fun `configureAppCheck does not crash with intent lacking debug token extra`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertDoesNotThrow {
            configureAppCheck(context, Intent())
        }
    }

    @Test
    fun `configureAppCheck accepts intent with debug token extra`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent().putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", "debug_token_123")
        assertDoesNotThrow {
            configureAppCheck(context, intent)
        }
    }
}
