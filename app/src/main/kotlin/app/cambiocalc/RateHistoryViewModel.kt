package app.cambiocalc

import android.util.LruCache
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class HistoryStatus { LOADING, READY, FAILED, SAVE_FAILED }

internal data class HistoryState(
    val key: FxPair,
    val snapshot: HistorySnapshot?,
    val status: HistoryStatus,
)

internal class RateHistoryViewModel(
    private val diskCache: RateHistoryCache,
) : ViewModel() {
    var state by mutableStateOf<HistoryState?>(null)
        private set

    private val clock = Clock.systemUTC()
    private val cache = LruCache<FxPair, HistorySnapshot>(8)
    private var loadJob: Job? = null

    fun load(pair: FxPair, force: Boolean = false) {
        val key = pair.canonical()
        if (state?.key == key && loadJob?.isActive == true) return
        loadJob?.cancel()

        val previous = cache.get(key)
        val now = clock.instant()
        val end = LocalDate.now(clock)
        if (!force && previous != null && previous.isFresh(now, end)) {
            state = HistoryState(key, previous, HistoryStatus.READY)
            return
        }

        state = HistoryState(key, previous, HistoryStatus.LOADING)
        loadJob = viewModelScope.launch {
            val saved = previous ?: withContext(Dispatchers.IO) { diskCache.read(pair) }
            if (saved != null) {
                cache.put(key, saved)
                if (!force && saved.isFresh(clock.instant(), end)) {
                    state = HistoryState(key, saved, HistoryStatus.READY)
                    return@launch
                }
                state = HistoryState(key, saved, HistoryStatus.LOADING)
            }

            val snapshot = try {
                // Include enough earlier dates to calculate a full rolling window
                // at the beginning of even the longest visible period.
                val from = ChartPeriod.YEAR.startDate(end).minusDays(MAX_AVERAGE_DAYS.toLong() - 1)
                withContext(Dispatchers.IO) {
                    val sourcePair = saved?.pair ?: pair
                    val observations = FrankfurterRateSource.fetchHistory(sourcePair, from, end)
                    HistorySnapshot(sourcePair, observations, end, clock.instant())
                }
            } catch (_: IOException) {
                coroutineContext.ensureActive()
                state = HistoryState(key, saved, HistoryStatus.FAILED)
                return@launch
            }
            val status = try {
                withContext(Dispatchers.IO) { diskCache.write(snapshot) }
                HistoryStatus.READY
            } catch (_: IOException) {
                coroutineContext.ensureActive()
                HistoryStatus.SAVE_FAILED
            }
            cache.put(key, snapshot)
            state = HistoryState(key, snapshot, status)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                val directory = File(application.noBackupFilesDir, "${FrankfurterRateSource.id}-history")
                RateHistoryViewModel(RateHistoryCache(directory))
            }
        }
    }
}
