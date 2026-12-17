package app.cambiocalc

import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Currency
import java.util.Properties

private const val FETCHED_AT = "fetchedAt"

internal class RatesCache(file: File) {
    private val storage = AtomicFile(file)

    fun read(): RateSnapshot? = synchronized(fileLock) {
        try {
            val stored = Properties()
            storage.openRead().use { stored.load(it) }
            val fetchedAt = Instant.parse(stored.getProperty(FETCHED_AT) ?: return null)
            val quotes = mutableMapOf<Currency, UsdQuote>()
            for (code in stored.stringPropertyNames() - FETCHED_AT) {
                val fields = stored.getProperty(code).split(' ', limit = 2)
                if (fields.size != 2) return null
                val (currency, quote) = parseUsdQuote(code, fields[0], fields[1]) ?: return null
                quotes[currency] = quote
            }
            if (quotes.isEmpty()) return null
            RateSnapshot(UsdRateTable(quotes), fetchedAt)
        } catch (_: IOException) {
            null
        } catch (_: DateTimeParseException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun write(snapshot: RateSnapshot) = synchronized(fileLock) {
        val stored = Properties()
        stored.setProperty(FETCHED_AT, snapshot.fetchedAt.toString())
        for ((currency, quote) in snapshot.table.quotes) {
            stored.setProperty(currency.currencyCode, "${quote.date} ${quote.unitsPerDollar}")
        }

        val stream = storage.startWrite()
        try {
            stored.store(stream, null)
            storage.finishWrite(stream)
        } catch (error: IOException) {
            storage.failWrite(stream)
            throw error
        }
    }

    companion object {
        // AtomicFile protects the contents but requires callers to serialize access.
        private val fileLock = Any()
    }
}
