package app.cambiocalc

import android.content.SharedPreferences
import androidx.core.content.edit

internal class SupporterPreviewSettings(private val preferences: SharedPreferences) {
    fun read(): Boolean = preferences.getBoolean("unlocked", false)

    fun save(unlocked: Boolean) {
        preferences.edit { putBoolean("unlocked", unlocked) }
    }
}
