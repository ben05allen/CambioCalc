package app.cambiocalc

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.util.Currency
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface RatesState {
    data object Loading : RatesState
    data class Ready(val snapshot: RateSnapshot, val status: RateStatus) : RatesState
    data object Failed : RatesState
}

internal enum class RateStatus { FETCHED, CACHED, REFRESHING, REFRESH_FAILED, SAVE_FAILED }

internal class RatesViewModel(
    private val source: FxRateSource,
    private val readRates: (LocalDate?) -> RateSnapshot?,
    private val writeRates: suspend (LocalDate?, RateSnapshot) -> Unit,
    private val savedState: SavedStateHandle,
    private val clock: Clock = Clock.systemUTC(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    var selectedDate by mutableStateOf(savedState.get<String>("rateDate")?.let(LocalDate::parse))
        private set

    var latestState by mutableStateOf<RatesState>(RatesState.Loading)
        private set
    private var historicalState by mutableStateOf<RatesState>(RatesState.Loading)
    private var latestJob: Job? = null
    private var historicalJob: Job? = null

    val state: RatesState
        get() = if (selectedDate == null) latestState else historicalState

    val currencies: List<Currency> by derivedStateOf {
        val latest = (latestState as? RatesState.Ready)?.snapshot?.table?.currencies.orEmpty()
        if (selectedDate == null) {
            latest
        } else {
            val historical = (historicalState as? RatesState.Ready)?.snapshot?.table?.currencies.orEmpty()
            (latest + historical).distinct().sortedBy { it.currencyCode }
        }
    }

    fun selectDate(date: LocalDate?) {
        if (selectedDate == date) return
        historicalJob?.cancel()
        historicalJob = null
        historicalState = RatesState.Loading
        selectedDate = date
        savedState["rateDate"] = date?.toString()
        loadRates(date, force = false)
    }

    fun refreshIfDue() {
        loadRates(null, force = false)
        selectedDate?.let { loadRates(it, force = false) }
    }

    fun refreshLatest() = loadRates(null, force = true)

    fun refresh() = loadRates(selectedDate, force = true)

    private fun loadRates(date: LocalDate?, force: Boolean) {
        val currentJob = if (date == null) latestJob else historicalJob
        if (currentJob?.isActive == true) return
        val currentState = if (date == null) latestState else historicalState
        val job = viewModelScope.launch {
            fun update(state: RatesState) {
                if (date == null) latestState = state else historicalState = state
            }

            val previous = currentState as? RatesState.Ready ?: withContext(ioDispatcher) { readRates(date) }
                ?.let { RatesState.Ready(it, RateStatus.CACHED) }
            if (previous != null && !force && previous.snapshot.isFresh(clock.instant())) {
                update(previous)
                return@launch
            }
            update(previous?.copy(status = RateStatus.REFRESHING) ?: RatesState.Loading)

            val snapshot = try {
                withContext(ioDispatcher) {
                    val table = if (date == null) source.fetchLatest() else source.fetchHistorical(date)
                    RateSnapshot(table, clock.instant())
                }
            } catch (_: IOException) {
                coroutineContext.ensureActive()
                update(previous?.copy(status = RateStatus.REFRESH_FAILED) ?: RatesState.Failed)
                return@launch
            }

            val status = try {
                withContext(ioDispatcher) { writeRates(date, snapshot) }
                RateStatus.FETCHED
            } catch (_: IOException) {
                coroutineContext.ensureActive()
                RateStatus.SAVE_FAILED
            }
            update(RatesState.Ready(snapshot, status))
        }
        if (date == null) latestJob = job else historicalJob = job
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                val source = FrankfurterRateSource
                val directory = application.noBackupFilesDir
                fun cache(date: LocalDate?): RatesCache {
                    val file = if (date == null) {
                        File(directory, "${source.id}-latest-rates.properties")
                    } else {
                        File(directory, "${source.id}-dated-rates/$date.properties")
                    }
                    return RatesCache(file, date)
                }
                RatesViewModel(
                    source = source,
                    readRates = { cache(it).read() },
                    writeRates = { date, snapshot -> cache(date).write(snapshot) },
                    savedState = createSavedStateHandle(),
                )
            }
        }
    }
}
