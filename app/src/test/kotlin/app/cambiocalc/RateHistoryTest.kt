package app.cambiocalc

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RateHistoryTest {
    private val today = LocalDate.of(2024, 2, 29)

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

    private fun observation(date: LocalDate, rate: String) = RateObservation(date, BigDecimal(rate))
}
