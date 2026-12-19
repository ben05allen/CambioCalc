package app.cambiocalc

import android.content.SharedPreferences
import androidx.core.content.edit
import java.util.Currency

private const val RECENT_CURRENCIES_KEY = "recent_currencies"
private const val MAX_RECENT_CURRENCIES = 5

internal class RecentCurrencySettings(private val preferences: SharedPreferences) {
    fun read(): List<String> = preferences.getString(RECENT_CURRENCIES_KEY, "").orEmpty()
        .split(',')
        .filter { it.isNotBlank() }
        .distinct()
        .take(MAX_RECENT_CURRENCIES)

    fun recordSelection(currency: Currency): List<String> {
        val recent = updateRecentCurrencies(read(), currency.currencyCode)
        preferences.edit { putString(RECENT_CURRENCIES_KEY, recent.joinToString(",")) }
        return recent
    }
}

internal fun updateRecentCurrencies(recent: List<String>, selectedCode: String): List<String> =
    (listOf(selectedCode) + recent).distinct().take(MAX_RECENT_CURRENCIES)
