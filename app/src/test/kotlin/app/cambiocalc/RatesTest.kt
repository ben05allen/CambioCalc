package app.cambiocalc

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatesTest {
    private val eur = Currency.getInstance("EUR")
    private val jpy = Currency.getInstance("JPY")
    private val eurDate = LocalDate.of(2026, 12, 15)
    private val jpyDate = eurDate.plusDays(1)
    private val table = UsdRateTable(
        mapOf(
            eur to UsdQuote(BigDecimal("0.8"), eurDate),
            jpy to UsdQuote(BigDecimal("160"), jpyDate),
        ),
    )

    @Test
    fun crossRatesWorkInBothDirectionsAndKeepBothDates() {
        val forward = requireNotNull(table.referenceRate(eur, jpy))
        assertEquals("200", forward.value.toPlainString())
        assertEquals(eurDate, forward.paidDate)
        assertEquals(jpyDate, forward.receivedDate)
        assertEquals(ReferenceRate(BigDecimal("0.005"), jpyDate, eurDate), table.referenceRate(jpy, eur))
    }

    @Test
    fun usdUsesUnitRateAndTheOtherCurrencyDate() {
        assertEquals(ReferenceRate(BigDecimal("160"), null, jpyDate), table.referenceRate(usdCurrency, jpy))
        assertEquals(ReferenceRate(BigDecimal("1.25"), eurDate, null), table.referenceRate(eur, usdCurrency))
    }

    @Test
    fun identicalCurrenciesNeedNoRateDateAndMissingCurrenciesHaveNoQuote() {
        assertEquals(ReferenceRate(BigDecimal.ONE, null, null), table.referenceRate(eur, eur))
        assertEquals(listOf(eur, jpy, usdCurrency), table.currencies)
        assertNull(table.referenceRate(Currency.getInstance("GBP"), jpy))
    }

    @Test
    fun cacheExpiresAfterAnHourOfElapsedTimeEvenAcrossUtcMidnight() {
        val fetchedAt = Instant.parse("2026-12-16T23:30:00Z")
        val cached = RateSnapshot(table, fetchedAt)

        assertTrue(cached.isFresh(fetchedAt.plusSeconds(3599)))
        assertFalse(cached.isFresh(fetchedAt.plusSeconds(3600)))
        assertFalse(cached.isFresh(fetchedAt.minusSeconds(1)))
    }
}
