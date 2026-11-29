package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CrosshairStyle
import com.example.data.PanelPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `app name matches RT Pro Panel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("RT Pro Panel", appName)
    }

    @Test
    fun `offline vip key generator produces valid keys and rejects invalid keys`() {
        val generated = PanelPreferences.generateLocalTrialKey()
        assertTrue(PanelPreferences.isValidOfflineKey(generated))
        assertTrue(PanelPreferences.isValidOfflineKey("RT-ZENE-2026-VIP1"))
        assertFalse(PanelPreferences.isValidOfflineKey("INVALID-KEY-0000"))
        assertFalse(PanelPreferences.isValidOfflineKey(""))
    }

    @Test
    fun `shared preferences persists crosshair fov and logout state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PanelPreferences.getInstance(context)
        val generated = PanelPreferences.generateLocalTrialKey()

        val loginResult = prefs.validateAndLogin(generated)
        assertTrue(loginResult.success)
        assertTrue(prefs.current().isLoggedIn)

        prefs.setCrosshairEnabled(true)
        prefs.setCrosshairStyle(CrosshairStyle.CYBER_BRACKET)
        prefs.setCrosshairSizeDp(42f)
        prefs.setFovEnabled(true)
        prefs.setFovRadiusDp(120f)

        val saved = prefs.current()
        assertTrue(saved.crosshairEnabled)
        assertEquals(CrosshairStyle.CYBER_BRACKET, saved.crosshairStyle)
        assertEquals(42f, saved.crosshairSizeDp, 0.01f)
        assertTrue(saved.fovEnabled)
        assertEquals(120f, saved.fovRadiusDp, 0.01f)

        prefs.logout()
        assertFalse(prefs.current().isLoggedIn)
        assertFalse(prefs.current().overlayServiceActive)
    }
}
