package app.cambiocalc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import java.util.Currency
import java.util.Locale

@Composable
internal fun AmountPanel(onSwap: () -> Unit, spacious: Boolean = false, amount: @Composable (Boolean) -> Unit) {
    Panel(verticalPadding = if (spacious) 28.dp else 18.dp, spacing = if (spacious) 22.dp else 12.dp) {
        amount(true)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HorizontalDivider(Modifier.weight(1f))
            CurrencySwapButton(onSwap)
            HorizontalDivider(Modifier.weight(1f))
        }
        amount(false)
    }
}

@Composable
internal fun CurrencyAmount(
    currency: Currency,
    locale: Locale,
    title: String,
    enabled: Boolean,
    onChoose: () -> Unit,
    value: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    label: String,
    error: String?,
    caption: String = label,
    imeAction: ImeAction = ImeAction.Done,
) {
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val accent = when {
        error != null -> colors.error
        focused -> colors.primary
        else -> colors.onSurfaceVariant
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val scale = LocalDensity.current.fontScale
        val stacked = maxWidth < 250.dp || scale >= 1.3f
        val field: @Composable (Modifier) -> Unit = { modifier ->
            BoxWithConstraints(modifier) {
                val type = MaterialTheme.typography
                val measurer = rememberTextMeasurer()
                val style = listOf(type.displaySmall, type.headlineMedium, type.headlineSmall).firstOrNull {
                    measurer.measure(value, style = it, maxLines = 1).size.width < constraints.maxWidth
                } ?: type.titleMedium
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.semantics {
                        text = AnnotatedString(label)
                        if (error != null) error(error)
                    },
                    textStyle = style.copy(
                        color = if (focused || error != null) accent else colors.onSurface,
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = currency.keyboardType(), imeAction = imeAction),
                    keyboardActions = KeyboardActions(onDone = {
                        onDone()
                        defaultKeyboardAction(ImeAction.Done)
                    }),
                    decorationBox = { input ->
                        Column {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(caption, Modifier.weight(1f, fill = false), style = type.labelLarge, color = accent)
                                Icon(painterResource(R.drawable.ic_edit), null, Modifier.size(14.dp), tint = accent)
                            }
                            Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                                if (value.isEmpty()) {
                                    Text("—", style = type.headlineMedium, color = colors.outline)
                                }
                                input()
                            }
                        }
                    },
                )
            }
        }
        val picker: @Composable () -> Unit = {
            CurrencyPickerButton(title, currency, enabled, locale, onChoose)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (stacked) {
                picker()
                field(Modifier.fillMaxWidth())
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    field(Modifier.weight(1f))
                    picker()
                }
            }
            if (error != null) Text(error, color = colors.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
