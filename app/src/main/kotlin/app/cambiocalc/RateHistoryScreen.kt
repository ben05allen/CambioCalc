package app.cambiocalc

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RateHistoryScreen(
    initialPair: FxPair,
    viewModel: RateHistoryViewModel,
    locale: Locale,
    onDismiss: () -> Unit,
) {
    var reversed by rememberSaveable(initialPair.base.currencyCode, initialPair.quote.currencyCode) {
        mutableStateOf(false)
    }
    val pair = if (reversed) initialPair.reversed() else initialPair
    var period by rememberSaveable { mutableStateOf(ChartPeriod.MONTH) }
    var showAverage by rememberSaveable { mutableStateOf(false) }
    var averageDays by rememberSaveable { mutableIntStateOf(14) }
    var selectedDay by rememberSaveable(initialPair.base.currencyCode, initialPair.quote.currencyCode, period) {
        mutableStateOf<Long?>(null)
    }
    LaunchedEffect(initialPair) { viewModel.load(initialPair) }

    val state = viewModel.state?.takeIf { it.key == initialPair.canonical() }
    val snapshot = state?.snapshot
    val loading = state == null || state.status == HistoryStatus.LOADING
    val failed = state?.status == HistoryStatus.FAILED
    val primary = MaterialTheme.colorScheme.primary
    val averageColor = MaterialTheme.colorScheme.tertiary

    Surface(color = MaterialTheme.colorScheme.background) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val elevation = ButtonDefaults.filledTonalButtonElevation(
                        defaultElevation = 2.dp,
                        pressedElevation = 0.dp,
                    )
                    FilledTonalButton(onClick = onDismiss, elevation = elevation) {
                        Text(stringResource(R.string.chart_back))
                    }
                    FilledTonalButton(
                        onClick = { viewModel.load(initialPair, force = true) },
                        enabled = !loading,
                        elevation = elevation,
                    ) {
                        Text(stringResource(if (failed) R.string.chart_retry else R.string.chart_refresh))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.chart_pair, pair.base.currencyCode, pair.quote.currencyCode),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    CurrencySwapButton(
                        onClick = { reversed = !reversed },
                        contentDescription = stringResource(R.string.chart_switch_pair),
                    )
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ChartPeriod.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = period == option,
                            onClick = { period = option },
                            shape = SegmentedButtonDefaults.itemShape(index, ChartPeriod.entries.size),
                            icon = {},
                        ) { Text(option.label) }
                    }
                }
                if (snapshot == null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = CardDefaults.outlinedCardBorder(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (loading) CircularProgressIndicator()
                            Text(stringResource(if (failed) R.string.chart_failed else R.string.chart_loading))
                        }
                    }
                } else {
                    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (failed) {
                        Text(stringResource(R.string.chart_refresh_failed), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (state.saveFailed) {
                        Text(stringResource(R.string.rates_save_failed), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val end = snapshot.endDate
                    val start = period.startDate(end)
                    val observations = remember(snapshot, pair) { snapshot.observationsFor(pair) }
                    val points = remember(observations, start, end) { observations.within(start, end) }
                    val average = remember(observations, start, end, showAverage, averageDays) {
                        if (showAverage) observations.rollingAverage(averageDays).within(start, end)
                        else emptyList()
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = CardDefaults.outlinedCardBorder(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (points.isEmpty()) {
                                Text(stringResource(R.string.chart_no_data))
                            } else {
                                val selectedIndex = points.indexOfFirst { it.date.toEpochDay() == selectedDay }
                                    .takeIf { it >= 0 } ?: points.lastIndex
                                val selected = points[selectedIndex]
                                val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
                                Column(
                                    modifier = Modifier.semantics(mergeDescendants = true) {
                                        liveRegion = LiveRegionMode.Polite
                                    },
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        stringResource(
                                            R.string.reference_rate, pair.base.currencyCode,
                                            formatRate(selected.value, locale), pair.quote.currencyCode,
                                        ),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        stringResource(R.string.rate_date, selected.date.format(dateFormatter)),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    TextButton(
                                        enabled = selectedIndex > 0,
                                        onClick = { selectedDay = points[selectedIndex - 1].date.toEpochDay() },
                                    ) { Text(stringResource(R.string.chart_previous_date)) }
                                    TextButton(
                                        enabled = selectedIndex < points.lastIndex,
                                        onClick = { selectedDay = points[selectedIndex + 1].date.toEpochDay() },
                                    ) { Text(stringResource(R.string.chart_next_date)) }
                                }
                                ExchangeRateChart(
                                    points, average, start, end, selected, locale, primary, averageColor,
                                    onSelect = { selectedDay = it.date.toEpochDay() },
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    ChartLegend(stringResource(R.string.chart_rate_line), primary)
                                    if (showAverage) {
                                        ChartLegend(stringResource(R.string.chart_average_line, averageDays), averageColor, dashed = true)
                                    }
                                }
                                Text(
                                    stringResource(R.string.chart_tap_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().toggleable(
                                value = showAverage, role = Role.Switch, onValueChange = { showAverage = it },
                            ).padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                stringResource(R.string.chart_rolling_average), Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Switch(checked = showAverage, onCheckedChange = null)
                        }
                        if (showAverage) {
                            val averageLabel = stringResource(R.string.chart_average_line, averageDays)
                            Text(averageLabel, style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                modifier = Modifier.semantics { contentDescription = averageLabel },
                                value = averageDays.toFloat(),
                                onValueChange = { averageDays = it.roundToInt() },
                                valueRange = MIN_AVERAGE_DAYS.toFloat()..MAX_AVERAGE_DAYS.toFloat(),
                                steps = MAX_AVERAGE_DAYS - MIN_AVERAGE_DAYS - 1,
                            )
                            Text(
                                stringResource(R.string.chart_average_explanation),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegend(label: String, color: Color, dashed: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(width = 20.dp, height = 12.dp)) {
            drawLine(
                color, Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 2.dp.toPx(),
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null,
            )
        }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ExchangeRateChart(
    points: List<RateObservation>,
    average: List<RateObservation>,
    start: LocalDate,
    end: LocalDate,
    selected: RateObservation,
    locale: Locale,
    rateColor: Color,
    averageColor: Color,
    onSelect: (RateObservation) -> Unit,
) {
    val axis = remember(points, average) { rateAxis(points + average) }
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelStyle = TextStyle(color = labelColor, fontSize = 11.sp)
    val measurer = rememberTextMeasurer()
    val numberFormat = remember(axis.fractionDigits, locale) {
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = axis.fractionDigits
            maximumFractionDigits = axis.fractionDigits
        }
    }
    val yLabels = axis.ticks.map { measurer.measure(numberFormat.format(it), style = labelStyle, maxLines = 1) }
    val days = ChronoUnit.DAYS.between(start, end)
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("MMM d", locale) }
    val description = stringResource(
        R.string.chart_description,
        formatRate(points.minOf { it.value }, locale),
        formatRate(points.maxOf { it.value }, locale),
    )
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = with(density) { 8.dp.toPx() }
        val left = yLabels.maxOf { it.size.width } + gap
        val right = (constraints.maxWidth - gap).coerceAtLeast(left + 1)
        val width = right - left
        val tickCount = when {
            maxWidth < 230.dp || density.fontScale >= 1.5f -> 2
            maxWidth < 300.dp || density.fontScale >= 1.3f -> 3
            else -> 4
        }
        val dates = (0 until tickCount).map { start.plusDays(days * it / (tickCount - 1)) }.distinct()
        val xLabels = dates.map { measurer.measure(it.format(dateFormat), style = labelStyle, maxLines = 1) }
        val top = yLabels.maxOf { it.size.height } / 2f + gap / 2

        fun xFor(date: LocalDate): Float = if (days == 0L) left + width / 2 else
            left + width * (ChronoUnit.DAYS.between(start, date).toFloat() / days)

        Canvas(
            Modifier.fillMaxWidth().height(260.dp).semantics { contentDescription = description }
                .pointerInput(points, start, days, left, width) {
                    detectTapGestures { position ->
                        val day = ((position.x - left) / width).coerceIn(0f, 1f) * days
                        onSelect(points.minBy { abs(ChronoUnit.DAYS.between(start, it.date) - day) })
                    }
                },
        ) {
            val bottom = size.height - xLabels.maxOf { it.size.height } - gap
            fun yFor(value: Double): Float = bottom - (bottom - top) *
                ((value - axis.minimum) / (axis.maximum - axis.minimum)).toFloat()

            axis.ticks.forEachIndexed { index, value ->
                val y = yFor(value)
                drawLine(gridColor, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
                val label = yLabels[index]
                drawText(label, topLeft = Offset(left - gap - label.size.width, y - label.size.height / 2f))
            }
            dates.forEachIndexed { index, date ->
                val x = xFor(date)
                drawLine(gridColor, Offset(x, top), Offset(x, bottom), strokeWidth = 1.dp.toPx())
                val label = xLabels[index]
                val labelX = (x - label.size.width / 2f).coerceIn(0f, (size.width - label.size.width).coerceAtLeast(0f))
                drawText(label, topLeft = Offset(labelX, bottom + gap / 2))
            }

            val selectedPoint = Offset(xFor(selected.date), yFor(selected.value.toDouble()))
            drawLine(labelColor.copy(alpha = 0.5f), Offset(selectedPoint.x, top), Offset(selectedPoint.x, bottom))
            drawRateLine(points.map { Offset(xFor(it.date), yFor(it.value.toDouble())) }, rateColor)
            drawRateLine(average.map { Offset(xFor(it.date), yFor(it.value.toDouble())) }, averageColor, dashed = true)
            drawCircle(rateColor, radius = 4.dp.toPx(), center = selectedPoint)
        }
    }
}

private fun DrawScope.drawRateLine(points: List<Offset>, color: Color, dashed: Boolean = false) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(color, radius = 3.dp.toPx(), center = points.first())
        return
    }
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (point in points.drop(1)) lineTo(point.x, point.y)
    }
    drawPath(
        path, color,
        style = Stroke(
            width = 2.dp.toPx(),
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) else null,
        ),
    )
}
