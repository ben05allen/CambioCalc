package app.cambiocalc

import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Currency

internal val usdCurrency: Currency = Currency.getInstance("USD")
private val rateCacheLifetime = Duration.ofHours(1)

internal interface FxRateSource {
    val id: String
    fun fetchLatest(): UsdRateTable
    fun fetchHistorical(date: LocalDate): UsdRateTable
}

internal data class RateSnapshot(val table: UsdRateTable, val fetchedAt: Instant) {
    fun isFresh(now: Instant): Boolean =
        now >= fetchedAt && Duration.between(fetchedAt, now) < rateCacheLifetime
}

internal data class UsdQuote(val unitsPerDollar: BigDecimal, val date: LocalDate)

internal data class ReferenceRate(
    val value: DecimalRatio,
    val paidDate: LocalDate?,
    val receivedDate: LocalDate?,
) {
    fun isEstimatedFor(date: LocalDate): Boolean =
        listOfNotNull(paidDate, receivedDate).any { it < date }
}

internal class UsdRateTable(val quotes: Map<Currency, UsdQuote>) {
    val currencies = (quotes.keys + usdCurrency).sortedBy { it.currencyCode }
}

internal fun UsdRateTable?.referenceRate(paid: Currency, received: Currency): ReferenceRate? {
    if (paid == received) return ReferenceRate(DecimalRatio(BigDecimal.ONE), null, null)

    if (this == null) return null

    val paidQuote = if (paid == usdCurrency) null else quotes[paid] ?: return null
    val receivedQuote = if (received == usdCurrency) null else quotes[received] ?: return null
    val paidPerDollar = paidQuote?.unitsPerDollar ?: BigDecimal.ONE
    val receivedPerDollar = receivedQuote?.unitsPerDollar ?: BigDecimal.ONE

    return ReferenceRate(
        value = DecimalRatio(receivedPerDollar, paidPerDollar),
        paidDate = paidQuote?.date,
        receivedDate = receivedQuote?.date,
    )
}

internal fun parseUsdQuote(code: String, date: String, rate: String): Pair<Currency, UsdQuote>? {
    val currency = try {
        Currency.getInstance(code)
    } catch (_: IllegalArgumentException) {
        return null
    }
    if (currency == usdCurrency || currency.defaultFractionDigits < 0) return null
    val value = rate.toBigDecimalOrNull()?.takeIf { it.signum() > 0 } ?: return null
    val observationDate = try {
        LocalDate.parse(date)
    } catch (_: DateTimeParseException) {
        return null
    }
    return currency to UsdQuote(value, observationDate)
}
