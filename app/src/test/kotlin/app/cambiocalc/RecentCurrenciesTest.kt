package app.cambiocalc

import java.util.Currency
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentCurrenciesTest {
    @Test
    fun keepsOnlyTheFiveMostRecentlySelectedDistinctCurrencies() {
        val recent = listOf("EUR", "JPY", "USD", "GBP", "CAD", "AUD")
            .fold(emptyList<String>(), ::updateRecentCurrencies)
        assertEquals(listOf("AUD", "CAD", "GBP", "USD", "JPY"), recent)
        assertEquals(
            listOf("GBP", "AUD", "CAD", "USD", "JPY"),
            updateRecentCurrencies(recent, "GBP"),
        )
    }

    @Test
    fun availableRecentCurrenciesAppearInRecencyOrderWithoutDuplication() {
        val available = listOf("AUD", "EUR", "GBP", "JPY", "USD").map(Currency::getInstance)
        val options = currencyPickerOptions(available, listOf("USD", "CAD", "EUR"), Locale.US, "")

        assertEquals(listOf("USD", "EUR"), options.recent.map { it.currencyCode })
        assertEquals(listOf("AUD", "GBP", "JPY"), options.other.map { it.currencyCode })
    }

    @Test
    fun searchesBothRecentAndOtherCurrenciesByNameOrCode() {
        val available = listOf("AUD", "EUR", "JPY", "USD").map(Currency::getInstance)
        val recent = listOf("USD", "JPY")

        val byName = currencyPickerOptions(available, recent, Locale.US, "dollar")
        assertEquals(listOf("USD"), byName.recent.map { it.currencyCode })
        assertEquals(listOf("AUD"), byName.other.map { it.currencyCode })

        val byCode = currencyPickerOptions(available, recent, Locale.US, "jpy")
        assertEquals(listOf("JPY"), byCode.recent.map { it.currencyCode })
        assertEquals(emptyList<Currency>(), byCode.other)
    }
}
