package app.cambiocalc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun CurrencySwapButton(
    onClick: () -> Unit,
    contentDescription: String = stringResource(R.string.switch_amounts),
    vertical: Boolean = true,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = Lime, contentColor = Pine,
        ),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_switch),
            contentDescription = contentDescription,
            modifier = Modifier.rotate(if (vertical) 90f else 0f),
        )
    }
}

@Composable
internal fun ConverterScreen(
    pair: FxPair,
    locale: Locale,
    state: RatesState,
    input: DecimalInput,
    fromBase: Boolean,
    header: @Composable () -> Unit,
    onEdit: (Boolean, String) -> Unit,
    onChoose: (Boolean) -> Unit,
    onSwap: () -> Unit,
    onRefresh: () -> Unit,
    onCost: () -> Unit,
    onChart: () -> Unit,
) {
    val table = (state as? RatesState.Ready)?.snapshot?.table
    val rate = table.referenceRate(pair.base, pair.quote)
    val direction = if (fromBase) pair else pair.reversed()
    val digits = direction.base.defaultFractionDigits
    val entered = input.value(digits)?.takeIf { it.signum() >= 0 }
    val result = if (entered != null && rate != null) {
        val factor = rate.value
        val multiplier = if (fromBase) factor else DecimalRatio(factor.denominator, factor.numerator)
        val precision = direction.quote.defaultFractionDigits
        NumberFormat.getNumberInstance(locale).apply {
            isGroupingUsed = false
            maximumFractionDigits = precision
            minimumFractionDigits = precision
        }.format(referenceAmount(entered, multiplier).rounded(precision))
    } else ""
    val focus = LocalFocusManager.current
    val pageColors = MaterialTheme.colorScheme
    AppPage {
        Column(
            Modifier.weight(1f, fill = false).padding(bottom = 16.dp)
                .verticalScroll(rememberScrollState()).padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            header()
            FeaturePanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.rate_heading), Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge, color = Lime,
                    )
                    if (state != RatesState.Loading) {
                        RefreshButton(state, onRefresh)
                    }
                }
                RateSummary(
                    state, rate, pair.base, pair.quote, null, locale,
                    prominent = true, dialogColors = pageColors,
                )
            }
            val spacious = LocalConfiguration.current.screenHeightDp >= 740 && LocalDensity.current.fontScale < 1.3f
            AmountPanel(onSwap, spacious) { base ->
                val currency = if (base) pair.base else pair.quote
                val editing = base == fromBase
                val value = if (editing) input.displayText(locale, digits) else result
                CurrencyAmount(
                    currency = currency,
                    locale = locale,
                    title = stringResource(if (base) R.string.base_currency else R.string.quote_currency),
                    enabled = table != null,
                    onChoose = { onChoose(base) },
                    value = value,
                    onValueChange = { if (it != value) onEdit(base, it) },
                    onDone = { focus.clearFocus() },
                    label = stringResource(R.string.convert_amount, currency.currencyCode),
                    caption = currency.getDisplayName(locale),
                    error = if (editing && entered == null && value.isNotBlank()) {
                        pluralStringResource(R.plurals.invalid_received, digits, digits)
                    } else null,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ConverterAction(R.string.check_cost, R.drawable.ic_calculator, onCost, primary = true)
            ConverterAction(R.string.view_chart, R.drawable.ic_chart, onChart, enabled = pair.base != pair.quote)
        }
    }
}

@Composable
private fun RowScope.ConverterAction(
    label: Int,
    icon: Int,
    onClick: () -> Unit,
    primary: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.weight(1f),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) colors.primary else colors.primaryContainer,
            contentColor = if (primary) colors.onPrimary else colors.onPrimaryContainer,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(painterResource(icon), null)
                Icon(painterResource(R.drawable.ic_arrow), null, Modifier.size(20.dp))
            }
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
internal fun RefreshButton(state: RatesState, onRefresh: () -> Unit) {
    val refreshing = (state as? RatesState.Ready)?.status == RateStatus.REFRESHING
    TextButton(
        onClick = onRefresh, enabled = !refreshing,
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(if (refreshing) R.string.rates_refreshing else R.string.refresh_rates))
    }
}
