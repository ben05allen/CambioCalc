package app.cambiocalc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun SettingsScreen(
    thresholds: CostThresholds,
    themeMode: ThemeMode,
    locale: Locale,
    onDismiss: () -> Unit,
    onSave: (CostThresholds, ThemeMode) -> Unit,
) {
    var selectedTheme by rememberSaveable { mutableStateOf(themeMode) }
    var pleasedText by rememberSaveable {
        mutableStateOf(formatThreshold(thresholds.pleasedBelowPercent, locale))
    }
    var fairText by rememberSaveable {
        mutableStateOf(formatThreshold(thresholds.fairBelowPercent, locale))
    }
    val pleased = parseDecimal(pleasedText, locale)
    val fair = parseDecimal(fairText, locale)
    val validThresholds = CostThresholds.create(pleased, fair)
    val percentSign = DecimalFormatSymbols.getInstance(locale).percent.toString()

    Surface(color = MaterialTheme.colorScheme.background) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
                }
                Text(
                    text = stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        val label = when (mode) {
                            ThemeMode.LIGHT -> R.string.settings_theme_light
                            ThemeMode.DARK -> R.string.settings_theme_dark
                            ThemeMode.DEVICE -> R.string.settings_theme_device
                        }
                        SegmentedButton(
                            selected = selectedTheme == mode,
                            onClick = { selectedTheme = mode },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                            icon = {},
                        ) { Text(stringResource(label)) }
                    }
                }
                Text(
                    text = stringResource(R.string.settings_cost_thresholds),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.settings_threshold_explanation),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pleasedText,
                    onValueChange = { pleasedText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.settings_pleased_below)) },
                    suffix = { Text(percentSign) },
                    singleLine = true,
                    isError = pleased == null || pleased >= BigDecimal("100"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = fairText,
                    onValueChange = { fairText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.settings_fair_below)) },
                    suffix = { Text(percentSign) },
                    singleLine = true,
                    isError = fair == null || fair > BigDecimal("100") || (pleased != null && fair <= pleased),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                )
                if (validThresholds == null) {
                    Text(
                        text = stringResource(R.string.settings_threshold_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Text(
                        text = stringResource(
                            R.string.settings_expensive_from,
                            NumberFormat.getPercentInstance(locale).apply {
                                maximumFractionDigits = 2
                            }.format(validThresholds.fairBelowPercent.movePointLeft(2)),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = { validThresholds?.let { onSave(it, selectedTheme) } },
                    enabled = validThresholds != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.settings_save)) }
                TextButton(
                    onClick = {
                        selectedTheme = ThemeMode.DEVICE
                        pleasedText = formatThreshold(CostThresholds.Default.pleasedBelowPercent, locale)
                        fairText = formatThreshold(CostThresholds.Default.fairBelowPercent, locale)
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text(stringResource(R.string.settings_reset_defaults)) }
            }
        }
    }
}

private fun formatThreshold(percent: BigDecimal, locale: Locale): String =
    NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = false
        maximumFractionDigits = 2
    }.format(percent)
