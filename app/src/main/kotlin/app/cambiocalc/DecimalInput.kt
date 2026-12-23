package app.cambiocalc

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Keep the entry locale with the text so restoring a draft cannot change its value. */
internal data class DecimalInput(val text: String, val locale: Locale) {
    fun value(fractionDigits: Int) = parseDecimal(text, locale, fractionDigits)

    fun displayText(currentLocale: Locale, fractionDigits: Int): String {
        if (currentLocale == locale) return text
        val number = value(fractionDigits) ?: return text
        val separator = DecimalFormatSymbols.getInstance(currentLocale).decimalSeparator
        val formatted = number.toPlainString().replace('.', separator)
        val oldSeparator = DecimalFormatSymbols.getInstance(locale).decimalSeparator
        return if (text.trimEnd().endsWith(oldSeparator)) formatted + separator else formatted
    }

    companion object {
        val Saver = listSaver<DecimalInput, String>(
            save = { listOf(it.text, it.locale.toLanguageTag()) },
            restore = { DecimalInput(it[0], Locale.forLanguageTag(it[1])) },
        )
    }
}

@Composable
internal fun rememberDecimalInput(locale: Locale, initialText: () -> String = { "" }) =
    rememberSaveable(stateSaver = DecimalInput.Saver) {
        mutableStateOf(DecimalInput(initialText(), locale))
    }
