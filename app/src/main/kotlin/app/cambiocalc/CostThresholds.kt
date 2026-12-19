package app.cambiocalc

import java.math.BigDecimal

internal enum class CostAssessment { PLEASED, FAIR, EXPENSIVE }

internal class CostThresholds private constructor(
    val pleasedBelowPercent: BigDecimal,
    val fairBelowPercent: BigDecimal,
) {
    fun assess(shareOfAmountPaid: DecimalRatio): CostAssessment {
        return when {
            shareOfAmountPaid < pleasedBelowPercent.movePointLeft(2) -> CostAssessment.PLEASED
            shareOfAmountPaid < fairBelowPercent.movePointLeft(2) -> CostAssessment.FAIR
            else -> CostAssessment.EXPENSIVE
        }
    }

    companion object {
        val Default = CostThresholds(BigDecimal("2"), BigDecimal("4"))

        fun create(pleased: BigDecimal?, fair: BigDecimal?): CostThresholds? {
            if (pleased == null || fair == null || pleased.signum() < 0 ||
                pleased >= fair || fair > BigDecimal("100")
            ) return null

            return CostThresholds(pleased, fair)
        }
    }
}
