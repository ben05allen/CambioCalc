package app.cambiocalc

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun SettingsScreen(
    thresholds: CostThresholds,
    themeMode: ThemeMode,
    supporterPreviewUnlocked: Boolean?,
    onSupporterPreviewChange: (Boolean) -> Unit,
    locale: Locale,
    onDismiss: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSaveThresholds: (CostThresholds) -> Unit,
) {
    var pleasedInput by rememberDecimalInput(locale) {
        formatThreshold(thresholds.pleasedBelowPercent, locale)
    }
    var fairInput by rememberDecimalInput(locale) {
        formatThreshold(thresholds.fairBelowPercent, locale)
    }
    val pleased = pleasedInput.value(2)
    val fair = fairInput.value(2)
    val validThresholds = CostThresholds.create(pleased, fair)
    val percentSign = DecimalFormatSymbols.getInstance(locale).percent.toString()
    val settingsScroll = rememberScrollState()
    var selectedDocument by rememberSaveable { mutableStateOf<LegalDocument?>(null) }
    selectedDocument?.let { document ->
        BackHandler { selectedDocument = null }
        LegalDocumentScreen(document, onDismiss = { selectedDocument = null })
        return
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
                .verticalScroll(settingsScroll).padding(24.dp),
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
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) }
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
                            selected = themeMode == mode,
                            onClick = { onThemeChange(mode) },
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
                    value = pleasedInput.displayText(locale, 2),
                    onValueChange = { pleasedInput = DecimalInput(it, locale) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.settings_pleased_below)) },
                    suffix = { Text(percentSign) },
                    singleLine = true,
                    isError = pleased == null || pleased >= BigDecimal("100"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = fairInput.displayText(locale, 2),
                    onValueChange = { fairInput = DecimalInput(it, locale) },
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
                    onClick = { validThresholds?.let(onSaveThresholds) },
                    enabled = validThresholds != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.settings_save_thresholds)) }
                TextButton(
                    onClick = {
                        pleasedInput = DecimalInput(formatThreshold(CostThresholds.Default.pleasedBelowPercent, locale), locale)
                        fairInput = DecimalInput(formatThreshold(CostThresholds.Default.fairBelowPercent, locale), locale)
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text(stringResource(R.string.settings_reset_thresholds)) }
                if (supporterPreviewUnlocked != null) {
                    SupporterOwlPreview(
                        unlocked = supporterPreviewUnlocked,
                        onPreviewChange = onSupporterPreviewChange,
                    )
                }
                AboutSection(onOpenDocument = { selectedDocument = it })
            }
        }
    }
}

@Composable
private fun SupporterOwlPreview(
    unlocked: Boolean,
    onPreviewChange: (Boolean) -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.supporter_heading),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            Image(
                painter = painterResource(R.drawable.owl_supporter),
                contentDescription = stringResource(R.string.supporter_owl),
                modifier = Modifier.size(112.dp),
            )
            if (unlocked) {
                Text(
                    text = stringResource(R.string.supporter_thanks),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.supporter_unlocked_description),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { onPreviewChange(false) }) {
                    Text(stringResource(R.string.supporter_preview_reset))
                }
            } else {
                Text(
                    text = stringResource(R.string.supporter_description),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { onPreviewChange(true) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(
                            R.string.supporter_preview_purchase,
                            stringResource(R.string.supporter_preview_price),
                        ),
                    )
                }
            }
            Text(
                text = stringResource(R.string.supporter_preview_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun formatThreshold(percent: BigDecimal, locale: Locale): String =
    NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = false
        maximumFractionDigits = 2
    }.format(percent)
