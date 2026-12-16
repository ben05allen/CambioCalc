package app.cambiocalc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface RatesState {
    data object Loading : RatesState
    data class Ready(val table: UsdRateTable) : RatesState
    data object Failed : RatesState
}

internal class RatesViewModel : ViewModel() {
    var state by mutableStateOf<RatesState>(RatesState.Loading)
        private set

    init {
        loadRates()
    }

    fun retry() {
        if (state == RatesState.Failed) loadRates()
    }

    private fun loadRates() {
        state = RatesState.Loading
        viewModelScope.launch {
            state = try {
                RatesState.Ready(withContext(Dispatchers.IO) { fetchFrankfurterRates() })
            } catch (_: IOException) {
                RatesState.Failed
            }
        }
    }
}
