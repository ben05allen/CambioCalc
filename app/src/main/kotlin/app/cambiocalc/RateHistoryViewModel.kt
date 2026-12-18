package app.cambiocalc

import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class HistorySnapshot(
    val observations: List<RateObservation>,
    val endDate: LocalDate,
    val fetchedAt: Instant,
)

internal enum class HistoryStatus { LOADING, READY, FAILED }

internal data class HistoryState(
    val pair: FxPair,
    val snapshot: HistorySnapshot?,
    val status: HistoryStatus,
)

internal class RateHistoryViewModel : ViewModel() {
    var state by mutableStateOf<HistoryState?>(null)
        private set

    private val clock = Clock.systemUTC()
    private val cache = LruCache<FxPair, HistorySnapshot>(8)
    private var loadJob: Job? = null

    fun load(pair: FxPair, force: Boolean = false) {
        if (state?.pair == pair && loadJob?.isActive == true) return
        loadJob?.cancel()

        val previous = cache.get(pair)
        val now = clock.instant()
        val end = LocalDate.now(clock)
        if (!force && previous != null && previous.endDate == end &&
            now >= previous.fetchedAt && Duration.between(previous.fetchedAt, now) < Duration.ofHours(1)
        ) {
            state = HistoryState(pair, previous, HistoryStatus.READY)
            return
        }

        state = HistoryState(pair, previous, HistoryStatus.LOADING)
        loadJob = viewModelScope.launch {
            try {
                // Include enough earlier dates to calculate a full rolling window
                // at the beginning of even the longest visible period.
                val from = ChartPeriod.YEAR.startDate(end).minusDays(MAX_AVERAGE_DAYS.toLong() - 1)
                val snapshot = withContext(Dispatchers.IO) {
                    val observations = FrankfurterRateSource.fetchHistory(pair, from, end)
                    HistorySnapshot(observations, end, clock.instant())
                }
                cache.put(pair, snapshot)
                state = HistoryState(pair, snapshot, HistoryStatus.READY)
            } catch (_: IOException) {
                coroutineContext.ensureActive()
                state = HistoryState(pair, previous, HistoryStatus.FAILED)
            }
        }
    }
}
