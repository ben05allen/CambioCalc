package app.cambiocalc

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RateHistoryTest {
    private val today = LocalDate.of(2024, 2, 29)
    private val pair = FxPair(Currency.getInstance("EUR"), Currency.getInstance("JPY"))
    private val fetchedAt = Instant.parse("2024-02-29T23:30:00Z")

    @Test
    fun periodsFollowCalendarDates() {
        assertEquals(today.minusDays(7), ChartPeriod.WEEK.startDate(today))
        assertEquals(LocalDate.of(2024, 1, 29), ChartPeriod.MONTH.startDate(today))
        assertEquals(LocalDate.of(2023, 11, 29), ChartPeriod.THREE_MONTHS.startDate(today))
        assertEquals(LocalDate.of(2024, 1, 1), ChartPeriod.YEAR_TO_DATE.startDate(today))
        assertEquals(LocalDate.of(2023, 2, 28), ChartPeriod.YEAR.startDate(today))
    }

    @Test
    fun averageIncludesEarlierHistoryAndSkipsMissingCalendarDates() {
        val points = listOf(
            observation(today.minusDays(4), "4"),
            observation(today.minusDays(2), "6"),
            observation(today.minusDays(1), "8"),
            observation(today, "10"),
        )
        val average = points.rollingAverage(3).within(today.minusDays(1), today)

        assertEquals(
            listOf(observation(today.minusDays(1), "7"), observation(today, "8")),
            average,
        )
        assertEquals(listOf(points.last()), points.within(today, today))
    }

    @Test
    fun chartAxisCoversBothSmallAndLargeRatesIncludingFlatPairs() {
        for (values in listOf(listOf("0.000013"), listOf("0.000013", "0.000017"), listOf("16000", "18000"))) {
            val points = values.map { observation(today, it) }
            val axis = rateAxis(points)
            assertTrue(axis.minimum >= 0.0)
            assertTrue(axis.minimum < points.minOf { it.value.toDouble() })
            assertTrue(axis.maximum > points.maxOf { it.value.toDouble() })
            assertTrue(axis.ticks.zipWithNext().all { (first, second) -> first < second })
        }
    }

    @Test
    fun reversePairSharesHistoryAndAveragesReciprocalObservations() {
        val snapshot = HistorySnapshot(
            pair,
            listOf(observation(today.minusDays(1), "2"), observation(today, "4")),
            today,
            fetchedAt,
        )
        val reverse = pair.reversed()
        assertEquals(pair.canonical(), reverse.canonical())
        assertEquals(pair, reverse.reversed())
        val inverted = snapshot.observationsFor(reverse)
        assertEquals(listOf(observation(today.minusDays(1), "0.5"), observation(today, "0.25")), inverted)
        assertEquals(observation(today, "0.375"), inverted.rollingAverage(2).last())
        assertEquals(snapshot.observations, snapshot.observationsFor(pair))
    }

    @Test
    fun savedHistoryRetainsItsOriginalDirectionAndDates() {
        val snapshot = HistorySnapshot(
            pair.reversed(),
            listOf(observation(today.minusDays(2), "0.00625"), observation(today, "0.005")),
            today,
            fetchedAt,
        )
        val stored = encodeHistorySnapshot(snapshot)
        val restored = requireNotNull(decodeHistorySnapshot(stored, pair))
        assertEquals(snapshot, restored)
        assertEquals(listOf(observation(today.minusDays(2), "1.6E+2"), observation(today, "2E+2")), restored.observationsFor(pair))
        assertNull(decodeHistorySnapshot(stored, FxPair(pair.base, Currency.getInstance("USD"))))
        stored.setProperty(today.toString(), "0")
        assertNull(decodeHistorySnapshot(stored, pair))
    }

    @Test
    fun historyIsFreshForOneHourOnTheSameUtcDate() {
        val snapshot = HistorySnapshot(pair, emptyList(), today, fetchedAt)
        assertTrue(snapshot.isFresh(fetchedAt.plusSeconds(1799), today))
        assertFalse(snapshot.isFresh(fetchedAt.plusSeconds(1800), today.plusDays(1)))
        assertFalse(snapshot.isFresh(fetchedAt.plusSeconds(3600), today))
        assertFalse(snapshot.isFresh(fetchedAt.minusSeconds(1), today))
    }

    @Test
    fun previouslySavedEmptyHistoryIsIgnored() {
        val empty = HistorySnapshot(pair, emptyList(), today, fetchedAt)
        assertNull(decodeHistorySnapshot(encodeHistorySnapshot(empty), pair))
    }

    private fun observation(date: LocalDate, rate: String) = RateObservation(date, BigDecimal(rate))
}
