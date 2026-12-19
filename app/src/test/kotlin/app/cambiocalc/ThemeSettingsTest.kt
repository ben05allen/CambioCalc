package app.cambiocalc

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class ThemeSettingsTest {
    private val preferences
        get() = RuntimeEnvironment.getApplication().getSharedPreferences("theme-test", Context.MODE_PRIVATE)

    @Test
    fun defaultAndUnknownPreferenceFollowDeviceAppearance() {
        assertEquals(ThemeMode.DEVICE, ThemeSettings(preferences).read())
        preferences.edit().putString("theme_mode", "unknown").apply()
        assertEquals(ThemeMode.DEVICE, ThemeSettings(preferences).read())
    }

    @Test
    fun everyThemeChoicePersists() {
        for (mode in ThemeMode.entries) {
            ThemeSettings(preferences).save(mode)
            assertEquals(mode, ThemeSettings(preferences).read())
        }
    }

    @Test
    fun explicitThemeOverridesDeviceAppearance() {
        assertFalse(ThemeMode.LIGHT.isDark(deviceIsDark = true))
        assertFalse(ThemeMode.LIGHT.isDark(deviceIsDark = false))
        assertTrue(ThemeMode.DARK.isDark(deviceIsDark = true))
        assertTrue(ThemeMode.DARK.isDark(deviceIsDark = false))
        assertTrue(ThemeMode.DEVICE.isDark(deviceIsDark = true))
        assertFalse(ThemeMode.DEVICE.isDark(deviceIsDark = false))
    }
}
