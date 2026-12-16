package app.cambiocalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

private val paidCurrency = Currency.getInstance("EUR")
private val receivedCurrency = Currency.getInstance("JPY")
private val sampleRate = BigDecimal("160")

private val lightColors = lightColorScheme(
    primary = Color(0xFF125840),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4EEDC),
    onPrimaryContainer = Color(0xFF143D30),
    secondaryContainer = Color(0xFFCDE6D2),
    onSecondaryContainer = Color(0xFF103628),
    background = Color(0xFFF7F7EF),
    onBackground = Color(0xFF1D241E),
    surface = Color(0xFFFFFEF8),
    onSurface = Color(0xFF1D241E),
    onSurfaceVariant = Color(0xFF46524A),
    outline = Color(0xFF6F7B72),
    outlineVariant = Color(0xFFD6DED1),
)

private val darkColors = darkColorScheme(
    primary = Color(0xFFADDCBE),
    onPrimary = Color(0xFF0A3728),
    primaryContainer = Color(0xFF214638),
    onPrimaryContainer = Color(0xFFDFF4E5),
    secondaryContainer = Color(0xFF355446),
    onSecondaryContainer = Color(0xFFD8F0E0),
    background = Color(0xFF141B16),
    onBackground = Color(0xFFE7EDE4),
    surface = Color(0xFF1B231D),
    onSurface = Color(0xFFE7EDE4),
    onSurfaceVariant = Color(0xFFBDCBBF),
    outline = Color(0xFF89968B),
    outlineVariant = Color(0xFF445046),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColors else lightColors) {
                CalculatorScreen()
            }
        }
    }
}

@Composable
private fun CalculatorScreen() {
    var paidText by rememberSaveable { mutableStateOf("") }
    var receivedText by rememberSaveable { mutableStateOf("") }
    var showCostInPaidCurrency by rememberSaveable { mutableStateOf(true) }

    val locale = LocalConfiguration.current.locales[0]
    val paid = parseAmount(paidText, paidCurrency, locale)?.takeIf { it.signum() > 0 }
    val received = parseAmount(receivedText, receivedCurrency, locale)
    val paidInvalid = paidText.isNotBlank() && paid == null
    val receivedInvalid = receivedText.isNotBlank() && received == null
    val cost = if (paid != null && received != null) conversionCost(paid, received, sampleRate) else null

    Surface(color = MaterialTheme.colorScheme.background) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(painterResource(R.drawable.ic_cambio), null, Modifier.size(36.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.currency_pair),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(
                            R.string.sample_rate,
                            NumberFormat.getIntegerInstance(locale).format(sampleRate),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AmountFields(
                    paidText = paidText,
                    receivedText = receivedText,
                    onPaidChange = { paidText = it },
                    onReceivedChange = { receivedText = it },
                    paidInvalid = paidInvalid,
                    receivedInvalid = receivedInvalid,
                )
                if (paid != null) {
                    ReferenceResult(formatMoney(referenceAmount(paid, sampleRate), receivedCurrency, locale))
                }
                CostResult(
                    cost = cost,
                    paidMissing = paid == null,
                    invalidAmount = paidInvalid || receivedInvalid,
                    showInPaidCurrency = showCostInPaidCurrency,
                    onCurrencyChange = { showCostInPaidCurrency = it },
                    locale = locale,
                )
            }
        }
    }
}

@Composable
private fun AmountFields(
    paidText: String,
    receivedText: String,
    onPaidChange: (String) -> Unit,
    onReceivedChange: (String) -> Unit,
    paidInvalid: Boolean,
    receivedInvalid: Boolean,
) {
    val paidField: @Composable (Modifier) -> Unit = { modifier ->
        AmountField(
            value = paidText,
            onValueChange = onPaidChange,
            label = stringResource(R.string.paid_currency, paidCurrency.currencyCode),
            error = if (paidInvalid) stringResource(R.string.invalid_paid) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = modifier,
        )
    }
    val receivedField: @Composable (Modifier) -> Unit = { modifier ->
        AmountField(
            value = receivedText,
            onValueChange = onReceivedChange,
            label = stringResource(R.string.received_currency, receivedCurrency.currencyCode),
            error = if (receivedInvalid) stringResource(R.string.invalid_received) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = modifier,
        )
    }

    BoxWithConstraints {
        val stackFields = maxWidth < 300.dp || LocalDensity.current.fontScale >= 1.3f
        if (stackFields) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                paidField(Modifier.fillMaxWidth())
                receivedField(Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                paidField(Modifier.weight(1f))
                receivedField(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        supportingText = if (error != null) ({ Text(error) }) else null,
        isError = error != null,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(16.dp),
    )
}

@Composable
private fun ReferenceResult(value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.reference_amount),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CostResult(
    cost: ConversionCost?,
    paidMissing: Boolean,
    invalidAmount: Boolean,
    showInPaidCurrency: Boolean,
    onCurrencyChange: (Boolean) -> Unit,
    locale: Locale,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.cost_label),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (cost == null) {
                val message = when {
                    invalidAmount -> R.string.cost_waiting_for_valid_amounts
                    paidMissing -> R.string.cost_waiting_for_paid
                    else -> R.string.cost_waiting_for_received
                }
                Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
            } else {
                val costText = if (showInPaidCurrency) {
                    formatMoney(cost.inPaidCurrency, paidCurrency, locale)
                } else {
                    formatMoney(cost.inReceivedCurrency, receivedCurrency, locale)
                }
                Text(
                    text = costText,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.cost_share, formatShare(cost.shareOfAmountPaid, locale)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.padding(top = 4.dp)) {
                    SegmentedButton(
                        selected = showInPaidCurrency,
                        onClick = { onCurrencyChange(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) { Text(paidCurrency.currencyCode) }
                    SegmentedButton(
                        selected = !showInPaidCurrency,
                        onClick = { onCurrencyChange(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) { Text(receivedCurrency.currencyCode) }
                }
            }
        }
    }
}
