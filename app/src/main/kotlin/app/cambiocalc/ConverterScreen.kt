package app.cambiocalc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun CurrencySwapButton(
    onClick: () -> Unit,
    contentDescription: String = stringResource(R.string.switch_amounts),
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 8.dp).size(56.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_switch),
            contentDescription = contentDescription,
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
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.weight(1f).widthIn(max = 520.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                header()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CurrencyPickerButton(stringResource(R.string.base_currency), pair.base, table != null,
                        locale, { onChoose(true) }, Modifier.weight(1f))
                    CurrencySwapButton(onSwap)
                    CurrencyPickerButton(stringResource(R.string.quote_currency), pair.quote, table != null,
                        locale, { onChoose(false) }, Modifier.weight(1f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RateSummary(state, rate, pair.base, pair.quote, null, locale, prominent = true)
                    if (state != RatesState.Loading) {
                        val refreshing = (state as? RatesState.Ready)?.status == RateStatus.REFRESHING
                        TextButton(onClick = onRefresh, enabled = !refreshing) {
                            Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(if (refreshing) R.string.rates_refreshing else R.string.refresh_rates))
                        }
                    }
                }
                for (base in listOf(true, false)) {
                    val currency = if (base) pair.base else pair.quote
                    val editing = base == fromBase
                    val value = if (editing) input.displayText(locale, digits) else result
                    AmountField(
                        value = value,
                        textStyle = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                        ),
                        onValueChange = { if (it != value) onEdit(base, it) },
                        onDone = { focus.clearFocus() },
                        label = stringResource(R.string.convert_amount, currency.currencyCode),
                        error = if (editing && entered == null && value.isNotBlank()) {
                            pluralStringResource(R.plurals.invalid_received, digits, digits)
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = currency.keyboardType(), imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Row(
                Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onCost,
                    shape = MaterialTheme.shapes.large,
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 0.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(painterResource(R.drawable.ic_calculator), null)
                        Text(stringResource(R.string.check_cost))
                    }
                }
                FilledTonalButton(
                    onClick = onChart,
                    enabled = pair.base != pair.quote,
                    shape = MaterialTheme.shapes.large,
                    elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 2.dp, pressedElevation = 0.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(painterResource(R.drawable.ic_chart), null)
                        Text(stringResource(R.string.view_chart))
                    }
                }
            }
        }
    }
}
