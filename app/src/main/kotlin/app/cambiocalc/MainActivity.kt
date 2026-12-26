package app.cambiocalc

import android.content.pm.ApplicationInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.delay

private const val OWL_ASSESSMENT_DELAY_MILLIS = 600L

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
    surfaceContainerHigh = Color.White,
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
    surfaceContainerHigh = Color(0xFF253129),
    onSurface = Color(0xFFE7EDE4),
    onSurfaceVariant = Color(0xFFBDCBBF),
    outline = Color(0xFF89968B),
    outlineVariant = Color(0xFF445046),
)

class MainActivity : ComponentActivity() {
    private val rates by viewModels<RatesViewModel> { RatesViewModel.Factory }
    private val history by viewModels<RateHistoryViewModel> { RateHistoryViewModel.Factory }
    private val thresholdSettings by lazy { ThresholdSettings(getSharedPreferences("settings", MODE_PRIVATE)) }
    private val themeSettings by lazy { ThemeSettings(getSharedPreferences("settings", MODE_PRIVATE)) }
    private val recentCurrencySettings by lazy { RecentCurrencySettings(getSharedPreferences("settings", MODE_PRIVATE)) }
    private val supporterPreviewSettings by lazy {
        SupporterPreviewSettings(getSharedPreferences("supporter_preview", MODE_PRIVATE))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val supporterPreviewAvailable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        setContent {
            var themeMode by remember { mutableStateOf(themeSettings.read()) }
            var thresholds by remember { mutableStateOf(thresholdSettings.read()) }
            var recentCurrencies by remember { mutableStateOf(recentCurrencySettings.read()) }
            val initialPair = remember { recentCurrencySettings.readPair() }
            var supporterPreviewUnlocked by remember {
                mutableStateOf(if (supporterPreviewAvailable) supporterPreviewSettings.read() else null)
            }
            val darkTheme = themeMode.isDark(isSystemInDarkTheme())
            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        lightScrim = Color.Transparent.toArgb(),
                        darkScrim = Color.Transparent.toArgb(),
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        lightScrim = lightColors.background.toArgb(),
                        darkScrim = darkColors.background.toArgb(),
                    ) { darkTheme },
                )
            }
            MaterialTheme(colorScheme = if (darkTheme) darkColors else lightColors) {
                CalculatorScreen(
                    rates = rates,
                    history = history,
                    thresholds = thresholds,
                    themeMode = themeMode,
                    supporterPreviewUnlocked = supporterPreviewUnlocked,
                    onSupporterPreviewChange = { unlocked ->
                        if (supporterPreviewAvailable) {
                            supporterPreviewSettings.save(unlocked)
                            supporterPreviewUnlocked = unlocked
                        }
                    },
                    onThemeChange = { updatedTheme ->
                        themeSettings.save(updatedTheme)
                        themeMode = updatedTheme
                    },
                    onSaveThresholds = { updatedThresholds ->
                        thresholdSettings.save(updatedThresholds)
                        thresholds = updatedThresholds
                    },
                    recentCurrencyCodes = recentCurrencies,
                    initialPair = initialPair,
                    onPairChange = recentCurrencySettings::savePair,
                    onCurrencySelected = { recentCurrencies = recentCurrencySettings.recordSelection(it) },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        rates.refreshIfDue()
    }
}

private enum class CurrencySide { PAID, RECEIVED }

@Composable
internal fun CalculatorScreen(
    rates: RatesViewModel,
    history: RateHistoryViewModel,
    thresholds: CostThresholds,
    themeMode: ThemeMode,
    supporterPreviewUnlocked: Boolean?,
    onSupporterPreviewChange: (Boolean) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSaveThresholds: (CostThresholds) -> Unit,
    recentCurrencyCodes: List<String>,
    initialPair: FxPair,
    onPairChange: (FxPair) -> Unit,
    onCurrencySelected: (Currency) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val pairSaver = androidx.compose.runtime.saveable.listSaver<FxPair, String>(
        save = { listOf(it.base.currencyCode, it.quote.currencyCode) },
        restore = { FxPair(Currency.getInstance(it[0]), Currency.getInstance(it[1])) },
    )
    var pair by rememberSaveable(stateSaver = pairSaver) { mutableStateOf(initialPair) }
    val paidCurrency = pair.base
    val receivedCurrency = pair.quote
    var checkingCost by rememberSaveable { mutableStateOf(false) }
    var conversionEdited by rememberSaveable { mutableStateOf(false) }
    var conversion by rememberDecimalInput(locale) { "1" }
    var fromBase by rememberSaveable { mutableStateOf(true) }
    var paidInput by rememberDecimalInput(locale)
    var receivedInput by rememberDecimalInput(locale)
    var showCostInPaidCurrency by rememberSaveable { mutableStateOf(true) }
    var editingCurrency by rememberSaveable { mutableStateOf<CurrencySide?>(null) }
    var showingSettings by rememberSaveable { mutableStateOf(false) }
    var showingChart by rememberSaveable { mutableStateOf(false) }
    var amountEditCount by rememberSaveable { mutableIntStateOf(0) }
    var settledAmountEdit by rememberSaveable { mutableIntStateOf(0) }

    val currentAmountEdit = amountEditCount
    LaunchedEffect(currentAmountEdit) {
        if (settledAmountEdit != currentAmountEdit) {
            delay(OWL_ASSESSMENT_DELAY_MILLIS)
            if (amountEditCount == currentAmountEdit) {
                settledAmountEdit = currentAmountEdit
            }
        }
    }

    fun swap() {
        pair = pair.reversed()
        onPairChange(pair)
        fromBase = !fromBase
        val previousPaid = paidInput
        paidInput = receivedInput
        receivedInput = previousPaid
        settledAmountEdit = amountEditCount
    }

    val ratesState = rates.state
    val selectedDate = rates.selectedDate
    if (showingChart && paidCurrency != receivedCurrency) {
        val dismiss = { showingChart = false }
        BackHandler(onBack = dismiss)
        RateHistoryScreen(FxPair(paidCurrency, receivedCurrency), history, locale, dismiss)
        return
    }
    val ready = ratesState as? RatesState.Ready
    val table = ready?.snapshot?.table
    val currencies = if (checkingCost) rates.currencies else {
        (rates.latestState as? RatesState.Ready)?.snapshot?.table?.currencies.orEmpty()
    }
    if (showingSettings) {
        val dismiss = { showingSettings = false }
        BackHandler(onBack = dismiss)
        SettingsScreen(
            thresholds = thresholds,
            themeMode = themeMode,
            supporterPreviewUnlocked = supporterPreviewUnlocked,
            onSupporterPreviewChange = onSupporterPreviewChange,
            locale = locale,
            onDismiss = dismiss,
            onThemeChange = onThemeChange,
            onSaveThresholds = { updatedThresholds ->
                onSaveThresholds(updatedThresholds)
                dismiss()
            },
        )
        return
    }
    val editing = editingCurrency
    if (editing != null && currencies.isNotEmpty()) {
        val isPaid = editing == CurrencySide.PAID
        val dismiss = { editingCurrency = null }
        BackHandler(onBack = dismiss)
        CurrencySelectionScreen(
            title = stringResource(when {
                checkingCost && isPaid -> R.string.picker_paid
                checkingCost -> R.string.picker_received
                isPaid -> R.string.base_currency
                else -> R.string.quote_currency
            }),
            selected = if (isPaid) paidCurrency else receivedCurrency,
            currencies = currencies,
            recentCurrencyCodes = recentCurrencyCodes,
            locale = locale,
            onDismiss = dismiss,
            onSelect = { currency ->
                onCurrencySelected(currency)
                if (isPaid && currency != paidCurrency) {
                    paidInput = DecimalInput("", locale)
                    pair = FxPair(currency, receivedCurrency)
                    onPairChange(pair)
                } else if (!isPaid && currency != receivedCurrency) {
                    receivedInput = DecimalInput("", locale)
                    pair = FxPair(paidCurrency, currency)
                    onPairChange(pair)
                }
                editingCurrency = null
            },
        )
        return
    }

    val openSettings = { showingSettings = true }
    val header: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val showSupporterOwl = supporterPreviewUnlocked == true
            Image(
                painter = painterResource(if (showSupporterOwl) R.drawable.owl_supporter else R.drawable.ic_cambio),
                contentDescription = if (showSupporterOwl) stringResource(R.string.supporter_owl) else null,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = stringResource(if (checkingCost) R.string.check_cost else R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (!checkingCost) {
                TextButton(onClick = openSettings) { Text(stringResource(R.string.settings)) }
            }
        }
    }
    if (!checkingCost) {
        ConverterScreen(
            pair = pair,
            locale = locale,
            state = rates.latestState,
            input = conversion,
            fromBase = fromBase,
            header = header,
            onEdit = { base, text ->
                conversionEdited = true
                fromBase = base
                conversion = DecimalInput(text, locale)
            },
            onChoose = { editingCurrency = if (it) CurrencySide.PAID else CurrencySide.RECEIVED },
            onSwap = ::swap,
            onRefresh = rates::refreshLatest,
            onCost = {
                if (conversionEdited && paidInput.text.isBlank() && receivedInput.text.isBlank()) {
                    if (fromBase) paidInput = conversion else receivedInput = conversion
                }
                checkingCost = true
            },
            onChart = { showingChart = true },
        )
        return
    }
    val back = { checkingCost = false }
    BackHandler(onBack = back)
    val rate = table.referenceRate(paidCurrency, receivedCurrency)
    val estimated = selectedDate != null && rate?.isEstimatedFor(selectedDate) == true
    val paidText = paidInput.displayText(locale, paidCurrency.defaultFractionDigits)
    val paid = paidInput.value(paidCurrency.defaultFractionDigits)?.takeIf { it.signum() > 0 }
    val receivedText = receivedInput.displayText(locale, receivedCurrency.defaultFractionDigits)
    val received = receivedInput.value(receivedCurrency.defaultFractionDigits)
    val paidInvalid = paidText.isNotBlank() && paid == null
    val receivedInvalid = receivedText.isNotBlank() && received == null
    val cost = if (rate != null && paid != null && received != null) {
        conversionCost(paid, received, rate.value)
    } else null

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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = back) {
                        Text(stringResource(R.string.chart_back))
                    }
                    TextButton(onClick = openSettings) {
                        Text(stringResource(R.string.settings))
                    }
                }
                header()
                AmountFields(
                    canChooseCurrency = currencies.isNotEmpty(),
                    paidCurrency = paidCurrency,
                    receivedCurrency = receivedCurrency,
                    onChoosePaidCurrency = { editingCurrency = CurrencySide.PAID },
                    onChooseReceivedCurrency = { editingCurrency = CurrencySide.RECEIVED },
                    locale = locale,
                    paidText = paidText,
                    receivedText = receivedText,
                    onPaidChange = {
                        if (paidText != it) {
                            paidInput = DecimalInput(it, locale)
                            amountEditCount++
                        }
                    },
                    onReceivedChange = {
                        if (receivedText != it) {
                            receivedInput = DecimalInput(it, locale)
                            amountEditCount++
                        }
                    },
                    onAmountEntryDone = { settledAmountEdit = amountEditCount },
                    onSwitch = ::swap,
                    paidInvalid = paidInvalid,
                    receivedInvalid = receivedInvalid,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TransactionDatePicker(
                        selectedDate = selectedDate,
                        locale = locale,
                        onDateSelected = rates::selectDate,
                    )
                    RateSummary(ratesState, rate, paidCurrency, receivedCurrency, selectedDate, locale)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (ratesState != RatesState.Loading) {
                            val refreshing = ready?.status == RateStatus.REFRESHING
                            TextButton(onClick = rates::refresh, enabled = !refreshing) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_refresh),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 6.dp).size(18.dp),
                                )
                                Text(stringResource(if (refreshing) R.string.rates_refreshing else R.string.refresh_rates))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (paidCurrency != receivedCurrency) {
                            TextButton(onClick = { showingChart = true }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_chart),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 6.dp).size(18.dp),
                                )
                                Text(stringResource(R.string.view_chart))
                            }
                        }
                    }
                }
                if (rate != null) {
                    CostResult(
                        cost = cost,
                        paidCurrency = paidCurrency,
                        receivedCurrency = receivedCurrency,
                        referenceText = paid?.let {
                            formatMoney(referenceAmount(it, rate.value), receivedCurrency, locale)
                        },
                        invalidAmount = paidInvalid || receivedInvalid,
                        showInPaidCurrency = showCostInPaidCurrency,
                        onCurrencyChange = { showCostInPaidCurrency = it },
                        locale = locale,
                        thresholds = thresholds,
                        amountsSettled = settledAmountEdit == amountEditCount,
                        estimated = estimated,
                    )
                    if (paid != null) {
                        Text(
                            text = stringResource(R.string.calculation_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AmountFields(
    canChooseCurrency: Boolean,
    paidCurrency: Currency,
    receivedCurrency: Currency,
    onChoosePaidCurrency: () -> Unit,
    onChooseReceivedCurrency: () -> Unit,
    locale: Locale,
    paidText: String,
    receivedText: String,
    onPaidChange: (String) -> Unit,
    onReceivedChange: (String) -> Unit,
    onAmountEntryDone: () -> Unit,
    onSwitch: () -> Unit,
    paidInvalid: Boolean,
    receivedInvalid: Boolean,
) {
    val paidPicker: @Composable (Modifier) -> Unit = { modifier ->
        CurrencyPickerButton(
            title = stringResource(R.string.picker_paid),
            selected = paidCurrency,
            enabled = canChooseCurrency,
            locale = locale,
            onClick = onChoosePaidCurrency,
            modifier = modifier,
        )
    }
    val receivedPicker: @Composable (Modifier) -> Unit = { modifier ->
        CurrencyPickerButton(
            title = stringResource(R.string.picker_received),
            selected = receivedCurrency,
            enabled = canChooseCurrency,
            locale = locale,
            onClick = onChooseReceivedCurrency,
            modifier = modifier,
        )
    }
    val paidField: @Composable (Modifier) -> Unit = { modifier ->
        AmountField(
            value = paidText,
            onValueChange = onPaidChange,
            onDone = onAmountEntryDone,
            label = stringResource(R.string.amount_paid),
            error = if (paidInvalid) {
                val digits = paidCurrency.defaultFractionDigits
                pluralStringResource(R.plurals.invalid_paid, digits, digits)
            } else null,
            keyboardOptions = KeyboardOptions(
                keyboardType = paidCurrency.keyboardType(),
                imeAction = ImeAction.Next,
            ),
            modifier = modifier,
        )
    }
    val receivedField: @Composable (Modifier) -> Unit = { modifier ->
        AmountField(
            value = receivedText,
            onValueChange = onReceivedChange,
            onDone = onAmountEntryDone,
            label = stringResource(R.string.amount_received),
            error = if (receivedInvalid) {
                val digits = receivedCurrency.defaultFractionDigits
                pluralStringResource(R.plurals.invalid_received, digits, digits)
            } else null,
            keyboardOptions = KeyboardOptions(
                keyboardType = receivedCurrency.keyboardType(),
                imeAction = ImeAction.Done,
            ),
            modifier = modifier,
        )
    }
    BoxWithConstraints {
        val stackFields = maxWidth < 300.dp || LocalDensity.current.fontScale >= 1.3f
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                paidPicker(Modifier.weight(1f))
                CurrencySwapButton(onSwitch)
                receivedPicker(Modifier.weight(1f))
            }
            if (stackFields) {
                paidField(Modifier.fillMaxWidth())
                receivedField(Modifier.fillMaxWidth())
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    paidField(Modifier.weight(1f))
                    receivedField(Modifier.weight(1f))
                }
            }
        }
    }
}

internal fun Currency.keyboardType(): KeyboardType =
    if (defaultFractionDigits == 0) KeyboardType.Number else KeyboardType.Decimal

@Composable
internal fun RateSummary(
    state: RatesState,
    rate: ReferenceRate?,
    paidCurrency: Currency,
    receivedCurrency: Currency,
    selectedDate: LocalDate?,
    locale: Locale,
    prominent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (prominent) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (rate != null) {
            Text(
                stringResource(
                    R.string.reference_rate,
                    paidCurrency.currencyCode,
                    formatRate(rate.value, locale),
                    receivedCurrency.currencyCode,
                ),
                style = if (prominent) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
            )
        }
        if (paidCurrency == receivedCurrency) {
            Text(
                text = stringResource(R.string.same_currency),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        val ready = state as? RatesState.Ready
        if (rate != null && ready != null) {
            RateDateLabel(rate, paidCurrency, receivedCurrency, selectedDate, locale, ready.snapshot.fetchedAt)
            if (selectedDate != null && rate.isEstimatedFor(selectedDate)) {
                Text(
                    text = stringResource(R.string.historical_rate_estimated),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val message = when {
                state == RatesState.Loading -> R.string.rates_loading
                state == RatesState.Failed && selectedDate != null -> R.string.historical_rates_failed
                state == RatesState.Failed -> R.string.rates_failed
                selectedDate != null -> R.string.historical_rate_unavailable
                else -> R.string.rate_unavailable
            }
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val cacheMessage = when (ready?.status) {
            RateStatus.CACHED -> R.string.rates_cached
            RateStatus.REFRESH_FAILED -> R.string.rates_refresh_failed
            RateStatus.SAVE_FAILED -> R.string.rates_save_failed
            else -> null
        }
        if (cacheMessage != null) {
            Text(
                text = stringResource(cacheMessage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RateDateLabel(
    rate: ReferenceRate,
    paidCurrency: Currency,
    receivedCurrency: Currency,
    selectedDate: LocalDate?,
    locale: Locale,
    fetchedAt: Instant,
) {
    var showExplanation by rememberSaveable { mutableStateOf(false) }
    val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    val dates = listOfNotNull(rate.paidDate, rate.receivedDate).distinct().map { it.format(formatter) }
    val label = if (dates.size == 2) {
        stringResource(
            R.string.mixed_rate_dates,
            paidCurrency.currencyCode,
            dates[0],
            receivedCurrency.currencyCode,
            dates[1],
        )
    } else {
        stringResource(R.string.rate_date, dates.single())
    }
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        ),
    )
    Text(
        text = buildAnnotatedString {
            append(label)
            for (date in dates) {
                val start = label.indexOf(date)
                if (start >= 0) {
                    addLink(
                        clickable = LinkAnnotation.Clickable(tag = date, styles = linkStyles) {
                            showExplanation = true
                        },
                        start = start,
                        end = start + date.length,
                    )
                }
            }
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (showExplanation) {
        val localFetchTime = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
            .withZone(ZoneId.systemDefault())
            .format(fetchedAt)
        AlertDialog(
            onDismissRequest = { showExplanation = false },
            title = { Text(stringResource(R.string.rate_date_explanation_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(
                        if (selectedDate == null) R.string.rate_date_explanation
                        else R.string.historical_rate_date_explanation,
                    ))
                    Text(stringResource(R.string.rates_last_fetched, localFetchTime))
                }
            },
            confirmButton = {
                TextButton(onClick = { showExplanation = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }
}

@Composable
internal fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    label: String,
    error: String?,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val fieldColor = MaterialTheme.colorScheme.surfaceContainerHigh
    OutlinedTextField(
        value = value,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = fieldColor,
            unfocusedContainerColor = fieldColor,
            errorContainerColor = fieldColor,
        ),
        onValueChange = onValueChange,
        modifier = modifier,
        textStyle = textStyle,
        label = { Text(label) },
        supportingText = if (error != null) ({ Text(error) }) else null,
        isError = error != null,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = KeyboardActions(onDone = {
            onDone()
            defaultKeyboardAction(ImeAction.Done)
        }),
        shape = RoundedCornerShape(16.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReferenceResult(value: String) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.reference_amount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
        )
        Text(
            text = value,
            modifier = Modifier.testTag("reference_amount_value"),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CostResult(
    cost: ConversionCost?,
    paidCurrency: Currency,
    receivedCurrency: Currency,
    referenceText: String?,
    invalidAmount: Boolean,
    showInPaidCurrency: Boolean,
    onCurrencyChange: (Boolean) -> Unit,
    locale: Locale,
    thresholds: CostThresholds,
    amountsSettled: Boolean,
    estimated: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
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
                text = stringResource(if (estimated && cost != null) R.string.estimated_cost_label else R.string.cost_label),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (cost == null) {
                val message = when {
                    invalidAmount -> R.string.cost_waiting_for_valid_amounts
                    referenceText == null -> R.string.cost_waiting_for_paid
                    else -> R.string.cost_waiting_for_received
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(painterResource(R.drawable.owl_neutral), null, Modifier.size(56.dp))
                    Text(stringResource(message), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                val costText = if (showInPaidCurrency) {
                    formatMoney(cost.inPaidCurrency, paidCurrency, locale)
                } else {
                    formatMoney(cost.inReceivedCurrency, receivedCurrency, locale)
                }
                Text(
                    text = costText,
                    modifier = Modifier.testTag("cost_amount_value"),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.cost_share, formatShare(cost.shareOfAmountPaid, locale)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                val assessment = if (amountsSettled) thresholds.assess(cost.shareOfAmountPaid) else null
                OwlAssessment(assessment)
                if (paidCurrency != receivedCurrency) {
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
            if (referenceText != null) {
                ReferenceResult(referenceText)
            }
        }
    }
}

@Composable
private fun OwlAssessment(assessment: CostAssessment?) {
    val (image, label) = when (assessment) {
        CostAssessment.PLEASED -> R.drawable.owl_pleased to R.string.assessment_competitive
        CostAssessment.FAIR -> R.drawable.owl_fair to R.string.assessment_fair
        CostAssessment.EXPENSIVE -> R.drawable.owl_expensive to R.string.assessment_expensive
        null -> R.drawable.owl_neutral to R.string.assessment_entering_amounts
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Image(painterResource(image), null, Modifier.size(56.dp))
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}
