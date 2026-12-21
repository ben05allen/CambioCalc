package app.cambiocalc

import android.content.Context
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class SupporterPreviewSettingsTest {
    @Test
    fun previewStartsLockedAndPersistsUnlockAndReset() {
        val preferences = RuntimeEnvironment.getApplication()
            .getSharedPreferences("supporter-preview-test", Context.MODE_PRIVATE)
        val settings = SupporterPreviewSettings(preferences)

        assertFalse(settings.read())
        settings.save(true)
        assertTrue(SupporterPreviewSettings(preferences).read())
        settings.save(false)
        assertFalse(SupporterPreviewSettings(preferences).read())
    }
}
