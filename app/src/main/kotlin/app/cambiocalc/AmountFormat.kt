package app.cambiocalc

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

internal fun parseAmount(text: String, currency: Currency, locale: Locale): BigDecimal? {
    val symbols = DecimalFormatSymbols.getInstance(locale)
    val parts = text.trim().split(symbols.decimalSeparator, limit = 2)
    val fraction = parts.getOrElse(1) { "" }
    if (fraction.length > currency.defaultFractionDigits ||
        (parts.size == 2 && currency.defaultFractionDigits == 0)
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

internal fun formatMoney(amount: BigDecimal, currency: Currency, locale: Locale): String =
    NumberFormat.getCurrencyInstance(locale).apply {
        this.currency = currency
        minimumFractionDigits = currency.defaultFractionDigits
        maximumFractionDigits = currency.defaultFractionDigits
    }.format(amount.setScale(currency.defaultFractionDigits, RoundingMode.HALF_UP))

internal fun formatShare(share: BigDecimal, locale: Locale): String =
    NumberFormat.getPercentInstance(locale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }.format(share.setScale(4, RoundingMode.HALF_UP))
