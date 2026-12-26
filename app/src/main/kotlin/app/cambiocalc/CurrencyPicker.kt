package app.cambiocalc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Currency
import java.util.Locale

@Composable
internal fun CurrencyPickerButton(
    title: String,
    selected: Currency,
    enabled: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonLabel = stringResource(R.string.selected_currency, title, selected.getDisplayName(locale))
    FilledTonalButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier.semantics { contentDescription = buttonLabel },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(selected.currencyCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Icon(painterResource(R.drawable.ic_down), null, Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun CurrencySelectionScreen(
    title: String,
    selected: Currency,
    currencies: List<Currency>,
    recentCurrencyCodes: List<String>,
    locale: Locale,
    onDismiss: () -> Unit,
    onSelect: (Currency) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val term = query.trim()
    val options = remember(currencies, recentCurrencyCodes, locale, term) {
        currencyPickerOptions(currencies, recentCurrencyCodes, locale, term)
    }

    AppPage {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PageHeader(title) {
                TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.search_currency)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
                shape = MaterialTheme.shapes.medium,
                singleLine = true,
            )
            if (options.recent.isEmpty() && options.other.isEmpty()) {
                Text(stringResource(R.string.no_currencies), Modifier.padding(vertical = 12.dp))
            } else {
                key(term) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).clip(MaterialTheme.shapes.large).selectableGroup(),
                    ) {
                        if (options.recent.isNotEmpty()) {
                            item(key = "recent") {
                                CurrencySectionHeading(stringResource(R.string.recent_currencies))
                            }
                            items(options.recent, key = { it.currencyCode }) { currency ->
                                CurrencyOption(currency, currency == selected, locale, onSelect)
                            }
                            if (options.other.isNotEmpty()) {
                                item(key = "other") {
                                    CurrencySectionHeading(stringResource(R.string.other_currencies))
                                }
                            }
                        }
                        items(options.other, key = { it.currencyCode }) { currency ->
                            CurrencyOption(currency, currency == selected, locale, onSelect)
                        }
                    }
                }
            }
        }
    }
}

internal data class CurrencyPickerOptions(val recent: List<Currency>, val other: List<Currency>)

internal fun currencyPickerOptions(
    currencies: List<Currency>,
    recentCurrencyCodes: List<String>,
    locale: Locale,
    term: String,
): CurrencyPickerOptions {
    val matches = currencies.filter { currency ->
        currency.currencyCode.contains(term, ignoreCase = true) ||
            currency.getDisplayName(locale).contains(term, ignoreCase = true)
    }
    val byCode = matches.associateBy { it.currencyCode }
    val recent = recentCurrencyCodes.mapNotNull { byCode[it] }
    return CurrencyPickerOptions(recent, matches - recent.toSet())
}

@Composable
private fun CurrencySectionHeading(title: String) {
    Text(
        title,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CurrencyOption(currency: Currency, selected: Boolean, locale: Locale, onSelect: (Currency) -> Unit) {
    ListItem(
        colors = ListItemDefaults.colors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        headlineContent = { Text(currency.currencyCode, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(currency.getDisplayName(locale)) },
        trailingContent = { RadioButton(selected, onClick = null) },
        modifier = Modifier.selectable(
            selected = selected,
            role = Role.RadioButton,
            onClick = { onSelect(currency) },
        ),
    )
}
