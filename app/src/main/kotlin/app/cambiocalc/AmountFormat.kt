package app.cambiocalc

import java.math.BigDecimal
import java.math.MathContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

internal fun parseAmount(text: String, currency: Currency, locale: Locale): BigDecimal? =
    parseDecimal(text, locale, currency.defaultFractionDigits)

internal fun parseDecimal(text: String, locale: Locale, maxFractionDigits: Int = 2): BigDecimal? {
    val symbols = DecimalFormatSymbols.getInstance(locale)
    val parts = text.trim().split(symbols.decimalSeparator, limit = 2)
    val fraction = parts.getOrElse(1) { "" }
    if (fraction.length > maxFractionDigits ||
        (parts.size == 2 && maxFractionDigits == 0)
    ) {
        return null
    }

    val groupingSeparator = symbols.groupingSeparator
    val integer = if (Character.isSpaceChar(groupingSeparator)) {
        parts[0].map { if (Character.isSpaceChar(it)) groupingSeparator else it }.joinToString("")
    } else {
        parts[0]
    }
    val groups = integer.split(groupingSeparator)
    val groupingSize = (NumberFormat.getIntegerInstance(locale) as? DecimalFormat)?.groupingSize ?: 3
    if (groups.size > 1 &&
        (groups.first().length !in 1..groupingSize || groups.drop(1).any { it.length != groupingSize })
    ) {
        return null
    }

    val integerDigits = groups.joinToString("").decimalDigits() ?: return null
    val fractionDigits = fraction.decimalDigits() ?: return null
    if (integerDigits.isEmpty() && fractionDigits.isEmpty()) return null

    return "${integerDigits.ifEmpty { "0" }}.$fractionDigits".toBigDecimalOrNull()
}

private fun String.decimalDigits(): String? = buildString(length) {
    for (character in this@decimalDigits) {
        val digit = character.digitToIntOrNull() ?: return null
        append(digit)
    }
}

internal fun formatMoney(amount: DecimalRatio, currency: Currency, locale: Locale): String =
    NumberFormat.getCurrencyInstance(locale).apply {
        this.currency = currency
        minimumFractionDigits = currency.defaultFractionDigits
        maximumFractionDigits = currency.defaultFractionDigits
    }.format(amount.rounded(currency.defaultFractionDigits))

internal fun formatShare(share: DecimalRatio, locale: Locale): String =
    NumberFormat.getPercentInstance(locale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }.format(share.rounded(4))

internal fun formatRate(rate: BigDecimal, locale: Locale): String =
    formatRate(DecimalRatio(rate), locale)

internal fun formatRate(rate: DecimalRatio, locale: Locale): String {
    val shownRate = rate.numerator.divide(rate.denominator, MathContext(6)).stripTrailingZeros()
    return NumberFormat.getNumberInstance(locale).apply {
        maximumFractionDigits = shownRate.scale().coerceAtLeast(0)
    }.format(shownRate)
}
