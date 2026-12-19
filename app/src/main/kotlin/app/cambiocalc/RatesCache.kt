package app.cambiocalc

import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Currency
import java.util.Properties
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private const val FETCHED_AT = "fetchedAt"
private const val MAX_HISTORICAL_DATES = 365
private val datedRateFileName = Regex("""\d{4}-\d{2}-\d{2}\.properties""")

internal class RatesCache(private val file: File, private val requestedDate: LocalDate? = null) {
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
                if (requestedDate != null && quote.date > requestedDate) return null
                quotes[currency] = quote
            }
            if (quotes.isEmpty() && requestedDate == null) return null
            // Track recent use separately from the fetch timestamp.
            if (requestedDate != null) file.setLastModified(System.currentTimeMillis())
            RateSnapshot(UsdRateTable(quotes), fetchedAt)
        } catch (_: IOException) {
            null
        } catch (_: DateTimeParseException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    suspend fun write(snapshot: RateSnapshot) {
        val context = currentCoroutineContext()
        synchronized(fileLock) {
            context.ensureActive()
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
            if (requestedDate != null) pruneHistoricalRates()
        }
    }

    private fun pruneHistoricalRates() {
        val directory = file.parentFile ?: return
        // Include AtomicFile's recovery files so interrupted writes count toward the limit.
        val entries = directory.listFiles().orEmpty()
            .filter { it.isFile }
            .groupBy { it.name.removeSuffix(".bak").removeSuffix(".new") }
            .filterKeys { it != file.name && datedRateFileName.matches(it) }
            .entries
            .sortedByDescending { entry -> entry.value.maxOf { it.lastModified() } }
        for (entry in entries.drop(MAX_HISTORICAL_DATES - 1)) {
            AtomicFile(File(directory, entry.key)).delete()
        }
    }

    companion object {
        // AtomicFile protects the contents but requires callers to serialize access.
        private val fileLock = Any()
    }
}
