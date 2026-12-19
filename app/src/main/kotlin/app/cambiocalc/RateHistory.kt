package app.cambiocalc

import java.math.BigDecimal
import java.math.MathContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.Currency
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

internal const val MIN_AVERAGE_DAYS = 2
internal const val MAX_AVERAGE_DAYS = 60

internal data class FxPair(val base: Currency, val quote: Currency) {
    fun reversed() = FxPair(quote, base)

    fun canonical(): FxPair = if (base.currencyCode <= quote.currencyCode) this else reversed()
}

internal data class RateObservation(val date: LocalDate, val value: BigDecimal)

internal data class HistorySnapshot(
    val pair: FxPair,
    val observations: List<RateObservation>,
    val endDate: LocalDate,
    val fetchedAt: Instant,
) {
    fun isFresh(now: Instant, end: LocalDate): Boolean =
        endDate == end && now >= fetchedAt && Duration.between(fetchedAt, now) < Duration.ofHours(1)

    fun observationsFor(requested: FxPair): List<RateObservation> {
        require(requested.canonical() == pair.canonical())
        if (requested == pair) return observations
        return observations.map { observation ->
            observation.copy(value = BigDecimal.ONE.divide(observation.value, MathContext.DECIMAL128))
        }
    }
}

internal fun parseHistoryRate(rate: String): BigDecimal? = rate.toBigDecimalOrNull()?.takeIf {
    it.signum() > 0 && it.toDouble().isFinite() && it.toDouble() > 0
}

internal enum class ChartPeriod(val label: String) {
    WEEK("1W"), MONTH("1M"), THREE_MONTHS("3M"), YEAR_TO_DATE("YTD"), YEAR("1Y");

    fun startDate(end: LocalDate): LocalDate = when (this) {
        WEEK -> end.minusWeeks(1)
        MONTH -> end.minusMonths(1)
        THREE_MONTHS -> end.minusMonths(3)
        YEAR_TO_DATE -> end.withDayOfYear(1)
        YEAR -> end.minusYears(1)
    }
}

internal fun List<RateObservation>.within(start: LocalDate, end: LocalDate): List<RateObservation> =
    filter { it.date >= start && it.date <= end }

// Observations arrive in date order. Average the available rates in the trailing
// calendar window, including the current observation and omitting missing dates.
internal fun List<RateObservation>.rollingAverage(days: Int): List<RateObservation> {
    require(days >= MIN_AVERAGE_DAYS)
    var first = 0
    var sum = BigDecimal.ZERO
    return mapIndexed { index, observation ->
        sum += observation.value
        val start = observation.date.minusDays(days.toLong() - 1)
        while (this[first].date < start) {
            sum -= this[first].value
            first++
        }
        RateObservation(
            observation.date,
            sum.divide(BigDecimal.valueOf((index - first + 1).toLong()), MathContext.DECIMAL128),
        )
    }
}

internal data class RateAxis(val ticks: List<Double>, val fractionDigits: Int) {
    val minimum = ticks.first()
    val maximum = ticks.last()
}

internal fun rateAxis(values: List<RateObservation>): RateAxis {
    val min = values.minOf { it.value.toDouble() }
    val max = values.maxOf { it.value.toDouble() }
    // Keep flat or nearly flat pairs on a readable, nonzero scale.
    val padding = maxOf((max - min) * 0.08, max * 0.0005)
    val lower = (min - padding).coerceAtLeast(0.0)
    val upper = max + padding
    val roughStep = (upper - lower) / 4
    val magnitude = 10.0.pow(floor(log10(roughStep)))
    val step = listOf(1.0, 2.0, 5.0, 10.0).first { it * magnitude >= roughStep } * magnitude
    val firstTick = floor(lower / step)
    val lastTick = ceil(upper / step)
    val ticks = (0..(lastTick - firstTick).toInt()).map { (firstTick + it) * step }
    return RateAxis(ticks, ceil(-log10(step)).toInt().coerceAtLeast(0))
}
