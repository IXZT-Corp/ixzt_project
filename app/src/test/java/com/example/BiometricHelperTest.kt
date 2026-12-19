package com.example

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.fragment.app.FragmentActivity
import androidx.test.core.app.ApplicationProvider
import com.example.core.findFragmentActivity
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BiometricHelperTest {

    @Test
    fun `finds fragment activity behind context theme wrapper`() {
        val activity = Robolectric.buildActivity(FragmentActivity::class.java).setup().get()
        val wrapped: Context = ContextThemeWrapper(activity, android.R.style.Theme_DeviceDefault)

        assertNotNull(wrapped.findFragmentActivity())
    }

    @Test
    fun `returns null when context chain has no fragment activity`() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        val wrapped: Context = ContextThemeWrapper(appContext, android.R.style.Theme_DeviceDefault)

        assertNull(wrapped.findFragmentActivity())
    }
}
