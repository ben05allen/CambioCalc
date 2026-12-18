package app.cambiocalc

import android.util.JsonReader
import java.io.IOException
import java.io.Reader
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Currency
import javax.net.ssl.HttpsURLConnection

private const val RATES_URL = "https://api.frankfurter.dev/v2/rates"

internal object FrankfurterRateSource : FxRateSource {
    override val id = "frankfurter"

    override fun fetchLatest(): UsdRateTable =
        fetch("$RATES_URL?base=USD", ::readFrankfurterRates)

    fun fetchHistory(pair: FxPair, from: LocalDate, to: LocalDate): List<RateObservation> {
        val url = "$RATES_URL?base=${pair.base.currencyCode}&quotes=${pair.quote.currencyCode}&from=$from&to=$to"
        return fetch(url) { reader -> readFrankfurterHistory(reader, pair, from, to) }
    }

    private fun <T> fetch(url: String, read: (Reader) -> T): T {
        val connection = URL(url).openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode != HttpsURLConnection.HTTP_OK) {
                throw IOException("Frankfurter returned HTTP ${connection.responseCode}")
            }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use(read)
        } finally {
            connection.disconnect()
        }
    }
}

internal fun readFrankfurterRates(reader: Reader): UsdRateTable {
    val quotes = mutableMapOf<Currency, UsdQuote>()
    readFrankfurterRows(reader) { row ->
        if (row.base == usdCurrency.currencyCode) {
            parseUsdQuote(row.quote, row.date, row.rate)?.let { (currency, quote) ->
                val existing = quotes[currency]
                if (existing == null || quote.date >= existing.date) quotes[currency] = quote
            }
        }
    }
    if (quotes.isEmpty()) throw IOException("Frankfurter returned no currency rates")
    return UsdRateTable(quotes)
}

internal fun readFrankfurterHistory(
    reader: Reader,
    pair: FxPair,
    from: LocalDate,
    to: LocalDate,
): List<RateObservation> {
    val observations = sortedMapOf<LocalDate, RateObservation>()
    readFrankfurterRows(reader) { row ->
        if (row.base != pair.base.currencyCode || row.quote != pair.quote.currencyCode) return@readFrankfurterRows
        val rate = row.rate.toBigDecimalOrNull()?.takeIf {
            it.signum() > 0 && it.toDouble().isFinite() && it.toDouble() > 0
        } ?: return@readFrankfurterRows
        val date = try {
            LocalDate.parse(row.date)
        } catch (_: DateTimeParseException) {
            return@readFrankfurterRows
        }
        if (date in from..to) observations[date] = RateObservation(date, rate)
    }
    return observations.values.toList()
}

private data class FrankfurterRow(val base: String, val quote: String, val date: String, val rate: String)

private fun readFrankfurterRows(reader: Reader, consume: (FrankfurterRow) -> Unit) {
    try {
        JsonReader(reader).use { json ->
            json.beginArray()
            while (json.hasNext()) {
                json.readRateRow()?.let(consume)
            }
            json.endArray()
        }
    } catch (error: IllegalStateException) {
        throw IOException("Unexpected Frankfurter rates response", error)
    }
}

private fun JsonReader.readRateRow(): FrankfurterRow? {
    var base: String? = null
    var code: String? = null
    var date: String? = null
    var rate: String? = null
    beginObject()
    while (hasNext()) {
        when (nextName()) {
            "base" -> base = nextString()
            "quote" -> code = nextString()
            "date" -> date = nextString()
            // Read the original decimal text without converting it through Double.
            "rate" -> rate = nextString()
            else -> skipValue()
        }
    }
    endObject()

    if (base == null || code == null || date == null || rate == null) return null
    return FrankfurterRow(base, code, date, rate)
}
