package app.cambiocalc

import android.content.SharedPreferences
import androidx.core.content.edit
import java.util.Currency

private const val RECENT_CURRENCIES_KEY = "recent_currencies"
private const val PAID_CURRENCY_KEY = "paid_currency"
private const val RECEIVED_CURRENCY_KEY = "received_currency"
private const val MAX_RECENT_CURRENCIES = 5

internal class RecentCurrencySettings(private val preferences: SharedPreferences) {
    fun readPair(): FxPair = try {
        FxPair(
            Currency.getInstance(preferences.getString(PAID_CURRENCY_KEY, "EUR")),
            Currency.getInstance(preferences.getString(RECEIVED_CURRENCY_KEY, "JPY")),
        )
    } catch (_: IllegalArgumentException) {
        FxPair(Currency.getInstance("EUR"), Currency.getInstance("JPY"))
    }

    fun savePair(pair: FxPair) {
        preferences.edit {
            putString(PAID_CURRENCY_KEY, pair.base.currencyCode)
            putString(RECEIVED_CURRENCY_KEY, pair.quote.currencyCode)
        }
    }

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
