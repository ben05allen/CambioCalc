package app.cambiocalc

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CostThresholdsTest {
    @Test
    fun defaultBandsUseExclusiveUpperCutoffs() {
        val thresholds = CostThresholds.Default

        assertEquals(CostAssessment.PLEASED, thresholds.assess(DecimalRatio(BigDecimal("-0.01"))))
        assertEquals(CostAssessment.PLEASED, thresholds.assess(DecimalRatio(BigDecimal("0.019999"))))
        assertEquals(CostAssessment.FAIR, thresholds.assess(DecimalRatio(BigDecimal("0.02"))))
        assertEquals(CostAssessment.FAIR, thresholds.assess(DecimalRatio(BigDecimal("0.039999"))))
        assertEquals(CostAssessment.EXPENSIVE, thresholds.assess(DecimalRatio(BigDecimal("0.04"))))
    }

    @Test
    fun customDecimalThresholdsApplyToCostShares() {
        val thresholds = checkNotNull(CostThresholds.create(BigDecimal("1.25"), BigDecimal("5.5")))
        val cost = conversionCost(BigDecimal("102"), BigDecimal("15520"), DecimalRatio(BigDecimal("160")))

        assertEquals(CostAssessment.PLEASED, thresholds.assess(DecimalRatio(BigDecimal("0.0124"))))
        assertEquals(CostAssessment.FAIR, thresholds.assess(DecimalRatio(BigDecimal("0.0125"))))
        assertEquals(CostAssessment.FAIR, thresholds.assess(cost.shareOfAmountPaid))
        assertEquals(CostAssessment.EXPENSIVE, thresholds.assess(DecimalRatio(BigDecimal("0.055"))))
    }

    @Test
    fun negativeCostIsAlwaysPleasedAtTheLowestAllowedCutoff() {
        val thresholds = checkNotNull(CostThresholds.create(BigDecimal.ZERO, BigDecimal("1")))
        val cost = conversionCost(BigDecimal("100"), BigDecimal("10100"), DecimalRatio(BigDecimal("100")))

        assertEquals(CostAssessment.PLEASED, thresholds.assess(cost.shareOfAmountPaid))
        assertEquals(CostAssessment.PLEASED, thresholds.assess(DecimalRatio(BigDecimal("-0.000001"))))
    }

    @Test
    fun invalidThresholdsCannotBeSaved() {
        assertNull(CostThresholds.create(null, BigDecimal("4")))
        assertNull(CostThresholds.create(BigDecimal("-1"), BigDecimal("4")))
        assertNull(CostThresholds.create(BigDecimal("4"), BigDecimal("4")))
        assertNull(CostThresholds.create(BigDecimal("4"), BigDecimal("2")))
        assertNull(CostThresholds.create(BigDecimal("2"), BigDecimal("101")))
    }
}
