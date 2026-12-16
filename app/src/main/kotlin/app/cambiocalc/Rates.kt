package app.cambiocalc

import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate
import java.util.Currency

internal val usdCurrency: Currency = Currency.getInstance("USD")

internal data class UsdQuote(val unitsPerDollar: BigDecimal, val date: LocalDate)

internal data class ReferenceRate(
    val value: BigDecimal,
    val paidDate: LocalDate?,
    val receivedDate: LocalDate?,
)

internal class UsdRateTable(private val quotes: Map<Currency, UsdQuote>) {
    val currencies = (quotes.keys + usdCurrency).sortedBy { it.currencyCode }

    fun referenceRate(paid: Currency, received: Currency): ReferenceRate? {
        val paidQuote = if (paid == usdCurrency) null else quotes[paid] ?: return null
        val receivedQuote = if (received == usdCurrency) null else quotes[received] ?: return null
        val paidPerDollar = paidQuote?.unitsPerDollar ?: BigDecimal.ONE
        val receivedPerDollar = receivedQuote?.unitsPerDollar ?: BigDecimal.ONE

        if (paid == received) return ReferenceRate(BigDecimal.ONE, null, null)

        return ReferenceRate(
            value = receivedPerDollar.divide(paidPerDollar, MathContext.DECIMAL128),
            paidDate = paidQuote?.date,
            receivedDate = receivedQuote?.date,
        )
    }
}
