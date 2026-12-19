package app.cambiocalc

import java.math.BigDecimal
import java.math.RoundingMode

// Preserve the exact ratio until a result is rounded for display.
internal data class DecimalRatio(
    val numerator: BigDecimal,
    val denominator: BigDecimal = BigDecimal.ONE,
) {
    init {
        require(denominator.signum() > 0)
    }

    fun rounded(scale: Int): BigDecimal = numerator.divide(denominator, scale, RoundingMode.HALF_UP)

    operator fun compareTo(value: BigDecimal): Int = numerator.compareTo(value * denominator)
}

internal data class ConversionCost(
    val inPaidCurrency: DecimalRatio,
    val inReceivedCurrency: DecimalRatio,
    val shareOfAmountPaid: DecimalRatio,
)

internal fun referenceAmount(paid: BigDecimal, rate: DecimalRatio): DecimalRatio =
    DecimalRatio(paid * rate.numerator, rate.denominator)

internal fun conversionCost(paid: BigDecimal, received: BigDecimal, rate: DecimalRatio): ConversionCost {
    val referenceNumerator = paid * rate.numerator
    // Express both sides with the same denominator before subtracting.
    val difference = referenceNumerator - received * rate.denominator
    return ConversionCost(
        inPaidCurrency = DecimalRatio(difference, rate.numerator),
        inReceivedCurrency = DecimalRatio(difference, rate.denominator),
        shareOfAmountPaid = DecimalRatio(difference, referenceNumerator),
    )
}
