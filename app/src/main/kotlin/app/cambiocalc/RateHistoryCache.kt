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

private const val BASE = "base"
private const val QUOTE = "quote"
private const val END_DATE = "endDate"
private const val FETCHED_AT = "fetchedAt"
private val historyMetadata = setOf(BASE, QUOTE, END_DATE, FETCHED_AT)

internal class RateHistoryCache(private val directory: File) {
    private fun storage(pair: FxPair): AtomicFile {
        val key = pair.canonical()
        return AtomicFile(File(directory, "${key.base.currencyCode}-${key.quote.currencyCode}.properties"))
    }

    fun read(pair: FxPair): HistorySnapshot? = synchronized(fileLock) {
        try {
            val stored = Properties()
            storage(pair).openRead().use { stored.load(it) }
            decodeHistorySnapshot(stored, pair)
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    suspend fun write(snapshot: HistorySnapshot) {
        val context = currentCoroutineContext()
        synchronized(fileLock) {
            // A canceled load must not overwrite a more recent history.
            context.ensureActive()
            val storage = storage(snapshot.pair)
            val stream = storage.startWrite()
            try {
                encodeHistorySnapshot(snapshot).store(stream, null)
                storage.finishWrite(stream)
            } catch (error: IOException) {
                storage.failWrite(stream)
                throw error
            }
        }
    }

    companion object {
        private val fileLock = Any()
    }
}

internal fun encodeHistorySnapshot(snapshot: HistorySnapshot): Properties = Properties().apply {
    setProperty(BASE, snapshot.pair.base.currencyCode)
    setProperty(QUOTE, snapshot.pair.quote.currencyCode)
    setProperty(END_DATE, snapshot.endDate.toString())
    setProperty(FETCHED_AT, snapshot.fetchedAt.toString())
    for (observation in snapshot.observations) {
        setProperty(observation.date.toString(), observation.value.toString())
    }
}

internal fun decodeHistorySnapshot(stored: Properties, requested: FxPair): HistorySnapshot? {
    return try {
        val pair = FxPair(
            Currency.getInstance(stored.getProperty(BASE) ?: return null),
            Currency.getInstance(stored.getProperty(QUOTE) ?: return null),
        )
        if (pair.canonical() != requested.canonical()) return null
        val endDate = LocalDate.parse(stored.getProperty(END_DATE) ?: return null)
        val fetchedAt = Instant.parse(stored.getProperty(FETCHED_AT) ?: return null)
        val observations = (stored.stringPropertyNames() - historyMetadata).map { date ->
            val observationDate = LocalDate.parse(date)
            if (observationDate > endDate) return null
            val value = parseHistoryRate(stored.getProperty(date)) ?: return null
            RateObservation(observationDate, value)
        }.sortedBy { it.date }
        if (observations.isEmpty()) return null
        HistorySnapshot(pair, observations, endDate, fetchedAt)
    } catch (_: DateTimeParseException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
