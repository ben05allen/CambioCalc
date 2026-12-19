package app.cambiocalc

import java.math.BigDecimal
import java.time.LocalDate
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
        val rate = DecimalRatio(BigDecimal("160"))
        val paid = BigDecimal("102")
        val cost = conversionCost(paid, BigDecimal("15520"), rate)

        assertEquals(0, referenceAmount(paid, rate).compareTo(BigDecimal("16320")))
        assertEquals(0, cost.inReceivedCurrency.compareTo(BigDecimal("800")))
        assertEquals(0, cost.inPaidCurrency.compareTo(BigDecimal("5")))
        assertEquals("4.90%", formatShare(cost.shareOfAmountPaid, Locale.US))
    }

    @Test
    fun favorableConversionKeepsNegativeDifferenceWithFractionalRate() {
        val rate = DecimalRatio(BigDecimal("149.37"))
        val cost = conversionCost(BigDecimal("1.01"), BigDecimal("150"), rate)
        val favorableCost = conversionCost(BigDecimal("1.01"), BigDecimal("151"), rate)

        assertEquals(0, cost.inReceivedCurrency.compareTo(BigDecimal("0.8637")))
        assertEquals(0, favorableCost.inReceivedCurrency.compareTo(BigDecimal("-0.1363")))
        assertEquals(-1, favorableCost.inPaidCurrency.compareTo(BigDecimal.ZERO))
        assertEquals(-1, favorableCost.shareOfAmountPaid.compareTo(BigDecimal.ZERO))
    }

    @Test
    fun reversingAnExchangeRecalculatesThePercentageUsingTheNewPaidAmount() {
        val reverseCost = conversionCost(BigDecimal("15520"), BigDecimal("102"), DecimalRatio(BigDecimal("0.00625")))

        assertEquals(0, reverseCost.inReceivedCurrency.compareTo(BigDecimal("-5")))
        assertEquals(0, reverseCost.inPaidCurrency.compareTo(BigDecimal("-800")))
        assertEquals("-5.15%", formatShare(reverseCost.shareOfAmountPaid, Locale.US))
    }

    @Test
    fun repeatingCrossRateRoundsMoneyOnlyAtDisplayInBothDirections() {
        val table = UsdRateTable(mapOf(jpy to UsdQuote(BigDecimal("144"), LocalDate.of(2026, 12, 18))))
        val rate = requireNotNull(table.referenceRate(jpy, usdCurrency)).value
        val paid = BigDecimal("14418")
        val cost = conversionCost(paid, BigDecimal("100"), rate)
        val favorableCost = conversionCost(paid, BigDecimal("100.25"), rate)

        assertEquals("$100.13", formatMoney(referenceAmount(paid, rate), usdCurrency, Locale.US))
        assertEquals("$0.13", formatMoney(cost.inReceivedCurrency, usdCurrency, Locale.US))
        assertEquals(BigDecimal("18"), cost.inPaidCurrency.rounded(0))
        assertEquals(BigDecimal("-0.13"), favorableCost.inReceivedCurrency.rounded(2))

        val reverse = requireNotNull(table.referenceRate(usdCurrency, jpy)).value
        val reverseCost = conversionCost(BigDecimal("100.13"), paid, reverse)
        assertEquals("$0.01", formatMoney(reverseCost.inPaidCurrency, usdCurrency, Locale.US))
        assertEquals(BigDecimal.ONE, reverseCost.inReceivedCurrency.rounded(0))
    }

    @Test
    fun repeatingCrossRateKeepsExactThresholds() {
        val table = UsdRateTable(mapOf(jpy to UsdQuote(BigDecimal("144"), LocalDate.of(2026, 12, 18))))
        val rate = requireNotNull(table.referenceRate(jpy, usdCurrency)).value
        val paid = BigDecimal("14400")
        val thresholds = CostThresholds.Default
        val exactFour = conversionCost(paid, BigDecimal("96"), rate)
        val exactTwo = conversionCost(paid, BigDecimal("98"), rate)
        val justBelowFour = conversionCost(paid, BigDecimal("96.01"), rate)
        val veryCloseToFour = conversionCost(
            paid.movePointRight(34),
            BigDecimal("96").movePointRight(34) + BigDecimal("0.01"),
            rate,
        )

        assertEquals("4.00%", formatShare(exactFour.shareOfAmountPaid, Locale.US))
        assertEquals(CostAssessment.EXPENSIVE, thresholds.assess(exactFour.shareOfAmountPaid))
        assertEquals(CostAssessment.FAIR, thresholds.assess(exactTwo.shareOfAmountPaid))
        assertEquals(CostAssessment.FAIR, thresholds.assess(justBelowFour.shareOfAmountPaid))
        assertEquals("4.00%", formatShare(veryCloseToFour.shareOfAmountPaid, Locale.US))
        assertEquals(CostAssessment.FAIR, thresholds.assess(veryCloseToFour.shareOfAmountPaid))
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
