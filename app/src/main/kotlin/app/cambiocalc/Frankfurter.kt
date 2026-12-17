package app.cambiocalc

import android.util.JsonReader
import java.io.IOException
import java.io.Reader
import java.net.URL
import java.util.Currency
import javax.net.ssl.HttpsURLConnection

private const val USD_RATES_URL = "https://api.frankfurter.dev/v2/rates?base=USD"

internal object FrankfurterRateSource : FxRateSource {
    override val id = "frankfurter"

    override fun fetchLatest(): UsdRateTable {
        val connection = URL(USD_RATES_URL).openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode != HttpsURLConnection.HTTP_OK) {
                throw IOException("Frankfurter returned HTTP ${connection.responseCode}")
            }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use(::readFrankfurterRates)
        } finally {
            connection.disconnect()
        }
    }
}

internal fun readFrankfurterRates(reader: Reader): UsdRateTable {
    val quotes = mutableMapOf<Currency, UsdQuote>()
    try {
        JsonReader(reader).use { json ->
            json.beginArray()
            while (json.hasNext()) {
                json.readUsdQuote()?.let { (currency, quote) ->
                    val existing = quotes[currency]
                    if (existing == null || quote.date >= existing.date) quotes[currency] = quote
                }
            }
            json.endArray()
        }
    } catch (error: IllegalStateException) {
        throw IOException("Unexpected Frankfurter rates response", error)
    }
    if (quotes.isEmpty()) throw IOException("Frankfurter returned no currency rates")
    return UsdRateTable(quotes)
}

private fun JsonReader.readUsdQuote(): Pair<Currency, UsdQuote>? {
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

    if (base != usdCurrency.currencyCode || code == null || date == null || rate == null) return null
    return parseUsdQuote(code, date, rate)
}
