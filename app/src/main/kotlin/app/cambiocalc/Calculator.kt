package app.cambiocalc

import java.math.BigDecimal
import java.math.MathContext

internal data class ConversionCost(
    val inPaidCurrency: BigDecimal,
    val inReceivedCurrency: BigDecimal,
    val shareOfAmountPaid: BigDecimal,
)

internal fun referenceAmount(paid: BigDecimal, rate: BigDecimal): BigDecimal = paid * rate

internal fun conversionCost(paid: BigDecimal, received: BigDecimal, rate: BigDecimal): ConversionCost {
    val reference = referenceAmount(paid, rate)
    val difference = reference - received
    return ConversionCost(
        inPaidCurrency = difference.divide(rate, MathContext.DECIMAL128),
        inReceivedCurrency = difference,
        shareOfAmountPaid = difference.divide(reference, MathContext.DECIMAL128),
    )
}
