package app.cambiocalc

import java.math.BigDecimal
import java.util.Currency
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculatorTest {
    private val eur = Currency.getInstance("EUR")
    private val jpy = Currency.getInstance("JPY")

    @Test
    fun workedExampleUsesTotalPaidForBothCurrencyDisplays() {
        val rate = BigDecimal("160")
        val paid = BigDecimal("102")
        val cost = conversionCost(paid, BigDecimal("15520"), rate)

        assertEquals(BigDecimal("16320"), referenceAmount(paid, rate))
        assertEquals(BigDecimal("800"), cost.inReceivedCurrency)
        assertEquals(BigDecimal("5"), cost.inPaidCurrency)
        assertEquals("4.90%", formatShare(cost.shareOfAmountPaid, Locale.US))
    }

    @Test
    fun favorableConversionKeepsNegativeDifferenceWithFractionalRate() {
        val cost = conversionCost(BigDecimal("1.01"), BigDecimal("150"), BigDecimal("149.37"))
        val favorableCost = conversionCost(BigDecimal("1.01"), BigDecimal("151"), BigDecimal("149.37"))

        assertEquals(BigDecimal("0.8637"), cost.inReceivedCurrency)
        assertEquals(BigDecimal("-0.1363"), favorableCost.inReceivedCurrency)
        assertEquals(-1, favorableCost.inPaidCurrency.signum())
        assertEquals(-1, favorableCost.shareOfAmountPaid.signum())
    }

    @Test
    fun reversingAnExchangeRecalculatesThePercentageUsingTheNewPaidAmount() {
        val reverseCost = conversionCost(BigDecimal("15520"), BigDecimal("102"), BigDecimal("0.00625"))

        assertEquals(0, BigDecimal("-5").compareTo(reverseCost.inReceivedCurrency))
        assertEquals(0, BigDecimal("-800").compareTo(reverseCost.inPaidCurrency))
        assertEquals("-5.15%", formatShare(reverseCost.shareOfAmountPaid, Locale.US))
    }

    @Test
    fun parsesLocalDecimalsAndGroupedYenWithoutMisreadingSeparators() {
        assertEquals(BigDecimal("102.50"), parseAmount("102,50", eur, Locale.GERMANY))
        assertEquals(BigDecimal("15520"), parseAmount("15,520", jpy, Locale.US))
        assertEquals(BigDecimal("15520"), parseAmount("15\u202F520", jpy, Locale.FRANCE))
        assertEquals(BigDecimal("0"), parseAmount("0", jpy, Locale.JAPAN))
        assertNull(parseAmount("102,50", eur, Locale.US))
        assertNull(parseAmount("15.5", jpy, Locale.US))
        assertNull(parseAmount("102.500", eur, Locale.US))
    }
}
