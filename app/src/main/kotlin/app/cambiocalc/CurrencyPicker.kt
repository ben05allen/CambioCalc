package app.cambiocalc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = buttonLabel },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(selected.currencyCode, fontWeight = FontWeight.SemiBold)
            Text("▾")
        }
    }
}

@Composable
internal fun CurrencySelectionScreen(
    title: String,
    selected: Currency,
    currencies: List<Currency>,
    locale: Locale,
    onDismiss: () -> Unit,
    onSelect: (Currency) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val term = query.trim()
    val options = remember(currencies, locale, term) {
        currencies.filter { currency ->
            currency.currencyCode.contains(term, ignoreCase = true) ||
                currency.getDisplayName(locale).contains(term, ignoreCase = true)
        }
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search_currency)) },
                    singleLine = true,
                )
                if (options.isEmpty()) {
                    Text(stringResource(R.string.no_currencies), Modifier.padding(vertical = 12.dp))
                } else {
                    key(term) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f).selectableGroup(),
                        ) {
                            items(options, key = { it.currencyCode }) { currency ->
                                ListItem(
                                    headlineContent = { Text(currency.currencyCode) },
                                    supportingContent = { Text(currency.getDisplayName(locale)) },
                                    trailingContent = { RadioButton(currency == selected, onClick = null) },
                                    modifier = Modifier.selectable(
                                        selected = currency == selected,
                                        role = Role.RadioButton,
                                        onClick = { onSelect(currency) },
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
