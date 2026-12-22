package app.cambiocalc

import android.app.LocaleManager
import android.app.UiAutomation
import android.os.LocaleList
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceChecksTest : CalculatorUiChecks() {
    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun decimalEntryWorksInEnglishAndGermanLocales() {
        val manager = context.getSystemService(LocaleManager::class.java)
        val original = manager.applicationLocales
        try {
            for (language in listOf("en-US", "de-DE")) {
                manager.applicationLocales = LocaleList.forLanguageTags(language)
                compose.waitUntil(20_000) { locale.toLanguageTag() == language }
                chooseCurrency(R.string.picker_received, "JPY", "EUR")
                editAmount(R.string.amount_paid, "125${decimal}50")
                editAmount(R.string.amount_received, "100${decimal}40")
                assertReference("125.50", eur)
                assertCost("25.10", eur, "20", R.string.assessment_expensive)
                restartCalculator()
            }
        } finally {
            manager.applicationLocales = original
        }
    }

    @Test
    @Suppress("DEPRECATION") // WindowManager.defaultDisplay is needed on API 26.
    fun largeTextAndRotationKeepCalculatorState() {
        editAmount(R.string.amount_paid, "100")
        editAmount(R.string.amount_received, "9000")
        selectToday()
        assertCost("28", eur, "28", R.string.assessment_expensive)
        val automation = instrumentation.uiAutomation
        val originalFontScale = Settings.System.getString(context.contentResolver, Settings.System.FONT_SCALE)
        val autoRotate = Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0)
        var originalRotation = 0
        scenario.onActivity { originalRotation = it.windowManager.defaultDisplay.rotation }
        val originalOrientation = context.resources.configuration.orientation
        try {
            shell("settings put system font_scale 1.5")
            compose.waitUntil(20_000) { context.resources.configuration.fontScale >= 1.49f }
            assertCost("28", eur, "28", R.string.assessment_expensive)
            assertTrue(automation.setRotation((originalRotation + 1) % 4))
            compose.waitUntil(20_000) { context.resources.configuration.orientation != originalOrientation }
            assertAmount(R.string.amount_paid, "100")
            assertAmount(R.string.amount_received, "9000")
            compose.onNodeWithContentDescription(string(R.string.change_rate_date_accessibility, dateLabel(today)))
                .performScrollTo().assertIsDisplayed()
            assertCost("28", eur, "28", R.string.assessment_expensive)
        } finally {
            automation.setRotation(originalRotation)
            if (autoRotate == 1) automation.setRotation(UiAutomation.ROTATION_UNFREEZE)
            if (originalFontScale == null) shell("settings delete system font_scale")
            else shell("settings put system font_scale $originalFontScale")
        }
    }

    private fun shell(command: String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .use { it.readBytes() }
    }
}
