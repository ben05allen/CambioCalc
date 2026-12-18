package app.cambiocalc

import android.content.SharedPreferences
import androidx.core.content.edit

internal class ThresholdSettings(private val preferences: SharedPreferences) {
    fun read(): CostThresholds = CostThresholds.create(
        preferences.getString("pleased_below_percent", null)?.toBigDecimalOrNull(),
        preferences.getString("fair_below_percent", null)?.toBigDecimalOrNull(),
    ) ?: CostThresholds.Default

    fun save(thresholds: CostThresholds) {
        preferences.edit {
            putString("pleased_below_percent", thresholds.pleasedBelowPercent.toPlainString())
            putString("fair_below_percent", thresholds.fairBelowPercent.toPlainString())
        }
    }
}
