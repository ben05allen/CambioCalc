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
        assertEquals(DecimalRatio(BigDecimal("160"), BigDecimal("0.8")), forward.value)
        assertEquals(0, forward.value.compareTo(BigDecimal("200")))
        assertEquals(eurDate, forward.paidDate)
        assertEquals(jpyDate, forward.receivedDate)
        val reverse = requireNotNull(table.referenceRate(jpy, eur))
        assertEquals(ReferenceRate(DecimalRatio(BigDecimal("0.8"), BigDecimal("160")), jpyDate, eurDate), reverse)
        assertEquals(0, reverse.value.compareTo(BigDecimal("0.005")))
    }

    @Test
    fun usdUsesUnitRateAndTheOtherCurrencyDate() {
        assertEquals(ReferenceRate(DecimalRatio(BigDecimal("160")), null, jpyDate), table.referenceRate(usdCurrency, jpy))
        val reverse = requireNotNull(table.referenceRate(eur, usdCurrency))
        assertEquals(ReferenceRate(DecimalRatio(BigDecimal.ONE, BigDecimal("0.8")), eurDate, null), reverse)
        assertEquals(0, reverse.value.compareTo(BigDecimal("1.25")))
    }

    @Test
    fun identicalCurrenciesNeedNoRateDateAndMissingCurrenciesHaveNoQuote() {
        assertEquals(ReferenceRate(DecimalRatio(BigDecimal.ONE), null, null), table.referenceRate(eur, eur))
        val unavailable: UsdRateTable? = null
        assertEquals(table.referenceRate(eur, eur), unavailable.referenceRate(eur, eur))
        assertNull(unavailable.referenceRate(eur, jpy))
        val empty = UsdRateTable(emptyMap())
        assertEquals(ReferenceRate(DecimalRatio(BigDecimal.ONE), null, null), empty.referenceRate(eur, eur))
        assertNull(empty.referenceRate(eur, jpy))
        assertEquals(listOf(eur, jpy, usdCurrency), table.currencies)
        assertNull(table.referenceRate(Currency.getInstance("GBP"), jpy))
    }

    @Test
    fun historicalEstimateUsesTheObservationDatesOfTheRequiredCurrencies() {
        val exact = requireNotNull(table.referenceRate(usdCurrency, jpy))
        val mixed = requireNotNull(table.referenceRate(eur, jpy))
        val reversed = requireNotNull(table.referenceRate(jpy, eur))
        assertFalse(exact.isEstimatedFor(jpyDate))
        assertTrue(exact.isEstimatedFor(jpyDate.plusDays(1)))
        assertTrue(mixed.isEstimatedFor(jpyDate))
        assertTrue(reversed.isEstimatedFor(jpyDate))
        assertFalse(requireNotNull(table.referenceRate(eur, eur)).isEstimatedFor(jpyDate))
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
