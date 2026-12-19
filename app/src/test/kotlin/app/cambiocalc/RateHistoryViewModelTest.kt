package app.cambiocalc

import java.io.IOException
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Currency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RateHistoryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val clock = Clock.fixed(Instant.parse("2026-12-19T03:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.now(clock)
    private val pair = FxPair(Currency.getInstance("EUR"), Currency.getInstance("JPY"))
    private val observations = listOf(RateObservation(today.minusDays(1), BigDecimal("160")))
    private val saved = HistorySnapshot(pair, observations, today, clock.instant().minusSeconds(7200))

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun emptyRefreshRetainsSavedHistoryInBothDirections() = runTest(dispatcher) {
        var persisted = saved
        var writes = 0
        var response = emptyList<RateObservation>()
        val model = RateHistoryViewModel(
            readHistory = { persisted },
            writeHistory = {
                persisted = it
                writes++
            },
            fetchHistory = { _, _, _ -> response },
            clock = clock,
            ioDispatcher = dispatcher,
        )

        for (direction in listOf(pair, pair.reversed())) {
            model.load(direction)
            advanceUntilIdle()

            assertEquals(HistoryStatus.FAILED, model.state?.status)
            assertEquals(saved, model.state?.snapshot)
            assertEquals(saved.observationsFor(direction), model.state?.snapshot?.observationsFor(direction))
            assertEquals(saved, persisted)
            assertEquals(0, writes)
        }

        response = listOf(RateObservation(today, BigDecimal("161")))
        model.load(pair.reversed(), force = true)
        advanceUntilIdle()

        assertEquals(HistoryStatus.READY, model.state?.status)
        assertEquals(1, writes)
        assertEquals(response, persisted.observations)
        assertEquals(pair, persisted.pair)
    }

    @Test
    fun emptyFirstLoadCanBeRetriedWithoutCachingAnEmptySnapshot() = runTest(dispatcher) {
        var persisted: HistorySnapshot? = null
        var response = emptyList<RateObservation>()
        val model = RateHistoryViewModel(
            readHistory = { persisted },
            writeHistory = { persisted = it },
            fetchHistory = { _, _, _ -> response },
            clock = clock,
            ioDispatcher = dispatcher,
        )

        model.load(pair)
        advanceUntilIdle()
        assertEquals(HistoryStatus.FAILED, model.state?.status)
        assertNull(model.state?.snapshot)
        assertNull(persisted)

        response = observations
        model.load(pair)
        advanceUntilIdle()
        assertEquals(HistoryStatus.READY, model.state?.status)
        assertEquals(observations, persisted?.observations)
    }

    @Test
    fun saveFailureSurvivesCacheReuseAndFailedRefreshUntilASuccessfulSave() = runTest(dispatcher) {
        val otherPair = FxPair(usdCurrency, pair.quote)
        var failWrite = true
        var failFetch = false
        var fetches = 0
        val model = RateHistoryViewModel(
            readHistory = { null },
            writeHistory = { if (failWrite) throw IOException("Disk full") },
            fetchHistory = { _, _, _ ->
                fetches++
                if (failFetch) throw IOException("Offline")
                observations
            },
            clock = clock,
            ioDispatcher = dispatcher,
        )
        model.load(pair)
        advanceUntilIdle()
        assertTrue(requireNotNull(model.state).saveFailed)
        assertEquals(HistoryStatus.READY, model.state?.status)
        assertEquals(1, fetches)

        model.load(pair.reversed())
        advanceUntilIdle()
        assertTrue(requireNotNull(model.state).saveFailed)
        assertEquals(1, fetches)

        failWrite = false
        model.load(otherPair)
        advanceUntilIdle()
        assertFalse(requireNotNull(model.state).saveFailed)

        model.load(pair)
        advanceUntilIdle()
        assertTrue(requireNotNull(model.state).saveFailed)
        assertEquals(2, fetches)

        failFetch = true
        model.load(pair.reversed(), force = true)
        advanceUntilIdle()
        assertTrue(requireNotNull(model.state).saveFailed)
        assertEquals(HistoryStatus.FAILED, model.state?.status)
        assertEquals(observations, model.state?.snapshot?.observations)

        failFetch = false
        model.load(pair, force = true)
        advanceUntilIdle()
        assertFalse(requireNotNull(model.state).saveFailed)
        assertEquals(HistoryStatus.READY, model.state?.status)
    }
}
