package app.cambiocalc

import androidx.collection.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class HistoryStatus { LOADING, READY, FAILED }

internal data class HistoryState(
    val key: FxPair,
    val snapshot: HistorySnapshot?,
    val status: HistoryStatus,
    val saveFailed: Boolean = false,
)

internal class RateHistoryViewModel(
    private val readHistory: (FxPair) -> HistorySnapshot?,
    private val writeHistory: suspend (HistorySnapshot) -> Unit,
    private val fetchHistory: (FxPair, LocalDate, LocalDate) -> List<RateObservation>,
    private val clock: Clock = Clock.systemUTC(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    var state by mutableStateOf<HistoryState?>(null)
        private set

    private val cache = LruCache<FxPair, HistoryState>(8)
    private var loadJob: Job? = null

    fun load(pair: FxPair, force: Boolean = false) {
        val key = pair.canonical()
        if (state?.key == key && loadJob?.isActive == true) return
        loadJob?.cancel()

        val previous = cache.get(key)
        val now = clock.instant()
        val end = LocalDate.now(clock)
        if (!force && previous?.snapshot?.isFresh(now, end) == true) {
            state = previous
            return
        }

        state = previous?.copy(status = HistoryStatus.LOADING) ?: HistoryState(key, null, HistoryStatus.LOADING)
        loadJob = viewModelScope.launch {
            val saved = previous ?: withContext(ioDispatcher) { readHistory(pair) }
                ?.let { HistoryState(key, it, HistoryStatus.READY) }
            if (saved != null) {
                cache.put(key, saved)
                if (!force && saved.snapshot?.isFresh(clock.instant(), end) == true) {
                    state = saved
                    return@launch
                }
                state = saved.copy(status = HistoryStatus.LOADING)
            }

            val snapshot = try {
                // Include enough earlier dates to calculate a full rolling window
                // at the beginning of even the longest visible period.
                val from = ChartPeriod.YEAR.startDate(end).minusDays(MAX_AVERAGE_DAYS.toLong() - 1)
                withContext(ioDispatcher) {
                    val sourcePair = saved?.snapshot?.pair ?: pair
                    val observations = fetchHistory(sourcePair, from, end)
                    if (observations.isEmpty()) throw IOException("No usable rate history returned")
                    HistorySnapshot(sourcePair, observations, end, clock.instant())
                }
            } catch (_: IOException) {
                coroutineContext.ensureActive()
                val failed = saved?.copy(status = HistoryStatus.FAILED)
                    ?: HistoryState(key, null, HistoryStatus.FAILED)
                if (failed.snapshot != null) cache.put(key, failed)
                state = failed
                return@launch
            }
            val saveFailed = try {
                withContext(ioDispatcher) { writeHistory(snapshot) }
                false
            } catch (_: IOException) {
                coroutineContext.ensureActive()
                true
            }
            val ready = HistoryState(key, snapshot, HistoryStatus.READY, saveFailed)
            cache.put(key, ready)
            state = ready
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                val directory = File(application.noBackupFilesDir, "${FrankfurterRateSource.id}-history")
                val diskCache = RateHistoryCache(directory)
                RateHistoryViewModel(diskCache::read, diskCache::write, FrankfurterRateSource::fetchHistory)
            }
        }
    }
}
