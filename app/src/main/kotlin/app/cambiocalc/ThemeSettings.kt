package app.cambiocalc

import android.content.SharedPreferences
import androidx.core.content.edit

internal enum class ThemeMode {
    LIGHT,
    DARK,
    DEVICE;

    fun isDark(deviceIsDark: Boolean): Boolean = when (this) {
        LIGHT -> false
        DARK -> true
        DEVICE -> deviceIsDark
    }
}

internal class ThemeSettings(private val preferences: SharedPreferences) {
    fun read(): ThemeMode {
        val stored = preferences.getString("theme_mode", null)
        return ThemeMode.entries.firstOrNull { it.name == stored } ?: ThemeMode.DEVICE
    }

    fun save(mode: ThemeMode) {
        preferences.edit { putString("theme_mode", mode.name) }
    }
}
