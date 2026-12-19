package app.cambiocalc

import androidx.lifecycle.SavedStateHandle
import java.io.IOException
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Currency
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RatesViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-12-19T03:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.now(clock)
    private val transactionDate = today.minusDays(10)
    private val eur = Currency.getInstance("EUR")
    private val jpy = Currency.getInstance("JPY")
    private val latest = table(today, "160")
    private val gbp = Currency.getInstance("GBP")
    private val historical = UsdRateTable(
        table(transactionDate.minusDays(1), "144").quotes +
            (gbp to UsdQuote(BigDecimal("0.75"), transactionDate)),
    )
    private val saved = mutableMapOf<LocalDate?, RateSnapshot>()
    private val fetches = mutableListOf<LocalDate?>()
    private var offline = false
    private var emptyResponse = false
    private val source = object : FxRateSource {
        override val id = "test"
        override fun fetchLatest(): UsdRateTable {
            fetches += null
            if (offline) throw IOException("Offline")
            return latest
        }

        override fun fetchHistorical(date: LocalDate): UsdRateTable {
            fetches += date
            if (offline) throw IOException("Offline")
            return if (emptyResponse) UsdRateTable(emptyMap()) else historical
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun table(date: LocalDate, yenPerDollar: String) = UsdRateTable(
        mapOf(
            eur to UsdQuote(BigDecimal("0.8"), date),
            jpy to UsdQuote(BigDecimal(yenPerDollar), date),
        ),
    )

    private fun model(
        state: SavedStateHandle = SavedStateHandle(),
        write: suspend (LocalDate?, RateSnapshot) -> Unit = { date, snapshot -> saved[date] = snapshot },
    ) = RatesViewModel(source, saved::get, write, state, clock, dispatcher)

    @Test
    fun dateChangesUseOnlyTheRequestedTableAndKeepLatestCached() = runTest(dispatcher) {
        val model = model()
        model.refreshIfDue()
        advanceUntilIdle()
        assertEquals(latest, (model.state as RatesState.Ready).snapshot.table)

        model.selectDate(transactionDate)
        assertEquals(RatesState.Loading, model.state)
        assertEquals(latest.currencies, model.currencies)
        advanceUntilIdle()
        val ready = model.state as RatesState.Ready
        assertEquals(historical, ready.snapshot.table)
        val historicalCurrencies = model.currencies
        assertEquals((latest.currencies + historical.currencies).distinct().sortedBy { it.currencyCode }, historicalCurrencies)
        assertSame(historicalCurrencies, model.currencies)
        assertTrue(requireNotNull(ready.snapshot.table.referenceRate(eur, jpy)).isEstimatedFor(transactionDate))
        assertEquals(listOf(null, transactionDate), fetches)
        assertEquals(latest, saved[null]?.table)
        assertEquals(historical, saved[transactionDate]?.table)

        model.selectDate(null)
        advanceUntilIdle()
        assertEquals(latest, (model.state as RatesState.Ready).snapshot.table)
        assertEquals(latest.currencies, model.currencies)
        assertEquals(2, fetches.size)
    }

    @Test
    fun savedHistoricalDateRestoresAndWorksOfflineWhileUncachedDateFails() = runTest(dispatcher) {
        val state = SavedStateHandle()
        val first = model(state)
        first.selectDate(transactionDate)
        advanceUntilIdle()
        offline = true
        val restored = model(state)
        assertEquals(transactionDate, restored.selectedDate)
        restored.refreshIfDue()
        advanceUntilIdle()
        assertEquals(RateStatus.CACHED, (restored.state as RatesState.Ready).status)
        assertEquals(historical, (restored.state as RatesState.Ready).snapshot.table)

        restored.refresh()
        advanceUntilIdle()
        assertEquals(RateStatus.REFRESH_FAILED, (restored.state as RatesState.Ready).status)
        restored.selectDate(transactionDate.minusDays(1))
        assertEquals(RatesState.Loading, restored.state)
        advanceUntilIdle()
        assertEquals(RatesState.Failed, restored.state)
    }

    @Test
    fun emptyHistoricalTableIsAnAvailableResponseWithNoPairRate() = runTest(dispatcher) {
        emptyResponse = true
        val model = model()
        model.selectDate(transactionDate)
        advanceUntilIdle()
        val ready = model.state as RatesState.Ready
        assertNull(ready.snapshot.table.referenceRate(eur, jpy))
        assertTrue(saved.getValue(transactionDate).table.quotes.isEmpty())
    }

    @Test
    fun canceledDateLoadCannotReplaceTheNewDateResults() = runTest(dispatcher) {
        val pendingWrite = CompletableDeferred<Unit>()
        val model = model(write = { date, snapshot ->
            if (date == transactionDate) pendingWrite.await()
            saved[date] = snapshot
        })
        model.selectDate(transactionDate)
        runCurrent()
        val otherDate = transactionDate.plusDays(1)
        emptyResponse = true
        model.selectDate(otherDate)
        advanceUntilIdle()
        pendingWrite.complete(Unit)
        advanceUntilIdle()
        assertEquals(otherDate, model.selectedDate)
        assertTrue((model.state as RatesState.Ready).snapshot.table.quotes.isEmpty())
        assertNull(saved[transactionDate])
    }
}
