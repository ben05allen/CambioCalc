package app.cambiocalc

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    private val cache: RatesCache,
    private val clock: Clock = Clock.systemUTC(),
) : ViewModel() {
    var state by mutableStateOf<RatesState>(RatesState.Loading)
        private set

    private var loadJob: Job? = null

    fun refreshIfDue() = loadRates(force = false)

    fun refresh() = loadRates(force = true)

    private fun loadRates(force: Boolean) {
        if (loadJob?.isActive == true) return

        loadJob = viewModelScope.launch {
            val previous = state as? RatesState.Ready ?: withContext(Dispatchers.IO) { cache.read() }
                ?.let { RatesState.Ready(it, RateStatus.CACHED) }
            if (previous != null && !force && previous.snapshot.isFresh(clock.instant())) {
                state = previous
                return@launch
            }
            state = previous?.copy(status = RateStatus.REFRESHING) ?: RatesState.Loading

            val snapshot = try {
                withContext(Dispatchers.IO) {
                    RateSnapshot(source.fetchLatest(), clock.instant())
                }
            } catch (_: IOException) {
                state = previous?.copy(status = RateStatus.REFRESH_FAILED) ?: RatesState.Failed
                return@launch
            }

            val status = try {
                withContext(Dispatchers.IO) { cache.write(snapshot) }
                RateStatus.FETCHED
            } catch (_: IOException) {
                RateStatus.SAVE_FAILED
            }
            state = RatesState.Ready(snapshot, status)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(this[APPLICATION_KEY])
                val source = FrankfurterRateSource
                val file = File(application.noBackupFilesDir, "${source.id}-latest-rates.properties")
                RatesViewModel(source, RatesCache(file))
            }
        }
    }
}
