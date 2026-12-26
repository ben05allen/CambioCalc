package app.cambiocalc

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotSelected
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Shared UI scenarios using deterministic cached rates on a dedicated test installation. */
abstract class CalculatorUiChecks {
    @get:Rule
    val compose = createEmptyComposeRule()

    protected val instrumentation = InstrumentationRegistry.getInstrumentation()
    protected val context: Context = instrumentation.targetContext
    protected lateinit var scenario: ActivityScenario<MainActivity>
    protected lateinit var today: LocalDate
    private lateinit var chartEnd: LocalDate
    protected val eur = Currency.getInstance("EUR")
    private val jpy = Currency.getInstance("JPY")
    protected val locale: Locale get() = context.resources.configuration.locales[0]
    protected val decimal: Char get() = DecimalFormatSymbols.getInstance(locale).decimalSeparator

    @Before
    open fun setUp() {
        today = LocalDate.now()
        chartEnd = LocalDate.now(ZoneOffset.UTC)
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("supporter_preview", Context.MODE_PRIVATE).edit().clear().commit()
        seedCachedRates()
        launchCalculator()
    }

    @After
    open fun tearDown() {
        if (::scenario.isInitialized) scenario.close()
    }

    @Test
    fun converterEditsBothSidesAndValidatesCurrencyPrecision() {
        fun amount(code: String) = compose.onNode(hasText(string(R.string.convert_amount, code)) and hasSetTextAction())
            .performScrollTo()

        amount("JPY").performTextReplacement("155")
        amount("EUR").assert(SemanticsMatcher.expectValue(
            SemanticsProperties.EditableText, AnnotatedString("1${decimal}55"),
        ))
        chooseCurrency(R.string.quote_currency, "JPY", "KWD")
        amount("KWD").assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("155")))
        amount("KWD").performTextReplacement("1${decimal}234")
        chooseCurrency(R.string.quote_currency, "KWD", "JPY")
        amount("JPY").assert(SemanticsMatcher.expectValue(
            SemanticsProperties.EditableText, AnnotatedString("1${decimal}234"),
        ))
        amount("EUR").assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
    }

    @Test
    fun costUsesOnlyTheLastEditedSideWhenEmpty() {
        openCost()
        assertAmount(R.string.amount_paid, "")
        assertAmount(R.string.amount_received, "")
        clickText(R.string.chart_back)
        fun enter(code: String, value: String) {
            compose.onNode(hasText(string(R.string.convert_amount, code)) and hasSetTextAction())
                .performScrollTo().performTextReplacement(value)
        }
        enter("EUR", "25")
        openCost()
        assertAmount(R.string.amount_paid, "25")
        assertAmount(R.string.amount_received, "")
        editAmount(R.string.amount_paid, "")
        clickText(R.string.chart_back)
        enter("JPY", "123")
        openCost()
        assertAmount(R.string.amount_paid, "")
        assertAmount(R.string.amount_received, "123")
        clickText(R.string.chart_back)
        enter("EUR", "40")
        openCost()
        assertAmount(R.string.amount_paid, "")
        assertAmount(R.string.amount_received, "123")
    }

    @Test
    fun converterKeepsTheEditedAmountAcrossSwapAndCost() {
        val euro = string(R.string.convert_amount, "EUR")
        val yen = string(R.string.convert_amount, "JPY")
        compose.onNode(hasText(euro) and hasSetTextAction()).performScrollTo().performTextReplacement("12")
        compose.onNode(hasText(yen) and hasSetTextAction()).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("1200")))
        clickDescription(R.string.switch_amounts)
        currencyButton(R.string.base_currency, "JPY").assertIsDisplayed()
        currencyButton(R.string.quote_currency, "EUR").assertIsDisplayed()
        openCost()
        assertAmount(R.string.amount_paid, "")
        assertAmount(R.string.amount_received, "12")
        selectToday()
        clickText(R.string.chart_back)
        compose.onNode(hasText(yen) and hasSetTextAction()).performScrollTo().assert(
            SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("1200")))
    }

    @Test
    fun costBoundariesAndDecimalAmounts() {
        openCost()
        chooseCurrency(R.string.picker_received, "JPY", "EUR")
        editAmount(R.string.amount_paid, "100")
        for ((received, cost, percent, assessment) in listOf(
            ExpectedCost("100", "0", "0", R.string.assessment_competitive),
            ExpectedCost("98", "2", "2", R.string.assessment_fair),
            ExpectedCost("96", "4", "4", R.string.assessment_expensive),
            ExpectedCost("0", "100", "100", R.string.assessment_expensive),
            ExpectedCost("101", "-1", "-1", R.string.assessment_competitive),
        )) {
            editAmount(R.string.amount_received, received)
            assertReference("100", eur)
            assertCost(cost, eur, percent, assessment)
        }

        // The same check works with both decimal-point and decimal-comma locales.
        editAmount(R.string.amount_paid, "125${decimal}50")
        editAmount(R.string.amount_received, "100${decimal}40")
        assertReference("125.50", eur)
        assertCost("25.10", eur, "20", R.string.assessment_expensive)
    }

    @Test
    fun crossCurrencySwitchingAndInvalidAmounts() {
        openCost()
        editAmount(R.string.amount_paid, "100")
        assertReference("10000", jpy)
        showText(R.string.cost_waiting_for_received)
        editAmount(R.string.amount_received, "9000")
        assertCost("10", eur, "10", R.string.assessment_expensive)
        compose.onNode(hasText("JPY") and isNotSelected() and hasClickAction())
            .performScrollTo().performClick()
        assertCost("1000", jpy, "10", R.string.assessment_expensive)
        compose.onNode(hasText("EUR") and isNotSelected() and hasClickAction())
            .performScrollTo().performClick()
        assertCost("10", eur, "10", R.string.assessment_expensive)

        clickDescription(R.string.switch_amounts)
        assertAmount(R.string.amount_paid, "9000")
        assertAmount(R.string.amount_received, "100")
        assertCost("-1000", jpy, "-11.11", R.string.assessment_competitive)
        clickDescription(R.string.switch_amounts)
        assertAmount(R.string.amount_paid, "100")
        assertAmount(R.string.amount_received, "9000")

        editAmount(R.string.amount_paid, "0")
        showText(R.string.cost_waiting_for_valid_amounts)
        compose.onNodeWithTag("cost_amount_value").assertDoesNotExist()
        editAmount(R.string.amount_paid, "100")
        editAmount(R.string.amount_received, "9000${decimal}5")
        showText(R.string.cost_waiting_for_valid_amounts)
        compose.onNodeWithTag("cost_amount_value").assertDoesNotExist()
        editAmount(R.string.amount_received, "")
        showText(R.string.cost_waiting_for_received)
        editAmount(R.string.amount_received, "9000")
        assertCost("10", eur, "10", R.string.assessment_expensive)
    }

    @Test
    fun selectedPairSwapsAndRecentCurrenciesSurviveRelaunch() {
        openCost()
        editAmount(R.string.amount_paid, "100")
        editAmount(R.string.amount_received, "9000")
        chooseCurrency(R.string.picker_paid, "EUR", "USD")
        assertAmount(R.string.amount_paid, "")
        assertAmount(R.string.amount_received, "9000")
        chooseCurrency(R.string.picker_received, "JPY", "EUR", eur.getDisplayName(locale))
        assertAmount(R.string.amount_received, "")
        chooseCurrency(R.string.picker_paid, "USD", "GBP")
        chooseCurrency(R.string.picker_paid, "GBP", "CAD")
        chooseCurrency(R.string.picker_paid, "CAD", "CHF")
        chooseCurrency(R.string.picker_paid, "CHF", "AUD")
        restartCalculator()
        openCost()
        assertPair("AUD", "EUR")
        clickDescription(R.string.switch_amounts)
        restartCalculator()
        openCost()
        assertPair("EUR", "AUD")
        chooseCurrency(R.string.picker_received, "AUD", "EUR")
        restartCalculator()
        openCost()
        assertPair("EUR", "EUR")
        openPicker(R.string.picker_received, "EUR")
        compose.onNodeWithText(string(R.string.recent_currencies)).assertIsDisplayed()
        // The complete order/cap is also covered by RecentCurrenciesTest.
        compose.onNodeWithText("EUR").assertIsDisplayed()
        compose.onNode(hasSetTextAction() and hasText(string(R.string.search_currency)))
            .performTextReplacement("USD")
        compose.onNodeWithText(string(R.string.recent_currencies)).assertDoesNotExist()
        compose.onNode(hasText("USD") and !hasSetTextAction()).assertIsDisplayed()
    }

    @Test
    fun historicalDatesKeepAmountsAndUseSavedRates() {
        openCost()
        editAmount(R.string.amount_paid, "100")
        editAmount(R.string.amount_received, "9000")
        selectToday()
        showText(R.string.rates_cached)
        assertReference("12500", jpy)
        assertCost("28", eur, "28", R.string.assessment_expensive)

        val unavailable = today.minusDays(1)
        openDatePicker(dateLabel(today))
        if (unavailable.month != today.month) {
            compose.onNodeWithContentDescription(
                context.getString(androidx.compose.material3.R.string.m3c_date_picker_switch_to_previous_month),
            ).performClick()
        }
        val pattern = DateFormat.getBestDateTimePattern(locale, "yMMMMEEEEd")
        val description = unavailable.format(DateTimeFormatter.ofPattern(pattern, locale)
            .withDecimalStyle(DecimalStyle.of(locale)))
        compose.onNode(hasText(description, substring = true) and hasClickAction())
            .performScrollTo().performClick()
        compose.onNodeWithText(string(R.string.apply_rate_date)).performClick()
        waitForText(R.string.historical_rate_unavailable)
        assertAmount(R.string.amount_paid, "100")
        assertAmount(R.string.amount_received, "9000")
        compose.onNodeWithTag("cost_amount_value").assertDoesNotExist()
        clickText(R.string.use_latest_rates)
        assertCost("10", eur, "10", R.string.assessment_expensive)
    }

    @Test
    fun chartNavigationReversalAndAverageUseSavedHistory() {
        openCost()
        editAmount(R.string.amount_paid, "100")
        editAmount(R.string.amount_received, "9000")
        clickText(R.string.chart_back)
        compose.onNodeWithText(string(R.string.view_chart)).performClick()
        assertChartObservation("EUR", "JPY", "200", chartEnd)
        compose.onNodeWithText(string(R.string.chart_next_date)).assertIsNotEnabled()
        clickText(R.string.chart_previous_date)
        assertChartObservation("EUR", "JPY", "125", chartEnd.minusDays(1))
        clickDescription(R.string.chart_switch_pair)
        assertChartObservation("JPY", "EUR", "0.008", chartEnd.minusDays(1))
        clickText(R.string.chart_next_date)
        assertChartObservation("JPY", "EUR", "0.005", chartEnd)
        clickText(R.string.chart_rolling_average)
        compose.onNodeWithContentDescription(string(R.string.chart_average_line, 14))
            .performScrollTo().assertIsDisplayed()
        clickText(R.string.chart_back)
        openCost()
        assertAmount(R.string.amount_paid, "100")
        assertAmount(R.string.amount_received, "9000")
        assertCost("10", eur, "10", R.string.assessment_expensive)
    }

    @Test
    fun settingsValidationAndPersistence() {
        openCost()
        chooseCurrency(R.string.picker_received, "JPY", "EUR")
        editAmount(R.string.amount_paid, "100")
        editAmount(R.string.amount_received, "97")
        assertCost("3", eur, "3", R.string.assessment_fair)
        clickText(R.string.settings)
        editAmount(R.string.settings_pleased_below, "4")
        compose.onNodeWithText(string(R.string.settings_save_thresholds))
            .performScrollTo().assertIsNotEnabled()
        editAmount(R.string.settings_fair_below, "6")
        clickText(R.string.settings_save_thresholds)
        assertCost("3", eur, "3", R.string.assessment_competitive)
        clickText(R.string.settings)
        clickText(R.string.settings_theme_dark)
        compose.onNodeWithText(string(R.string.settings_theme_dark)).assertIsSelected()
        clickText(R.string.settings_close)
        compose.onNodeWithText(string(R.string.view_chart)).assertDoesNotExist()
        restartCalculator()
        clickText(R.string.settings)
        assertAmount(R.string.settings_pleased_below, "4")
        assertAmount(R.string.settings_fair_below, "6")
        compose.onNodeWithText(string(R.string.settings_theme_dark)).assertIsSelected()
        clickText(R.string.settings_theme_light)
        compose.onNodeWithText(string(R.string.settings_theme_light)).assertIsSelected()
        clickText(R.string.settings_theme_device)
        compose.onNodeWithText(string(R.string.settings_theme_device)).assertIsSelected()
    }

    @Test
    fun supporterPreviewUnlockAndResetSurviveRelaunch() {
        clickText(R.string.settings)
        val purchase = string(R.string.supporter_preview_purchase, string(R.string.supporter_preview_price))
        compose.onNodeWithText(purchase).performScrollTo().performClick()
        showText(R.string.supporter_thanks)
        clickText(R.string.settings_close)
        compose.onNodeWithContentDescription(string(R.string.supporter_owl))
            .performScrollTo().assertIsDisplayed()
        restartCalculator()
        compose.onNodeWithContentDescription(string(R.string.supporter_owl)).assertIsDisplayed()
        clickText(R.string.settings)
        clickText(R.string.supporter_preview_reset)
        clickText(R.string.settings_close)
        compose.onNodeWithContentDescription(string(R.string.supporter_owl)).assertDoesNotExist()
    }

    @Test
    fun aboutInformationAndCalculationDisclaimerAreAccessible() {
        openCost()
        editAmount(R.string.amount_paid, "100")
        editAmount(R.string.amount_received, "9000")
        showText(R.string.calculation_disclaimer)

        clickText(R.string.settings)
        showText(R.string.about_heading)
        @Suppress("DEPRECATION")
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        check(!version.isNullOrBlank())
        compose.onNodeWithText(string(R.string.about_version, version)).performScrollTo().assertIsDisplayed()

        for ((title, opening) in listOf(
            R.string.about_privacy_policy to "This policy explains how CambioCalc",
            R.string.about_terms_of_service to "These terms apply to CambioCalc",
        )) {
            clickText(title)
            compose.onNodeWithText(opening, substring = true)
                .assertIsDisplayed()
            compose.onNodeWithText(string(R.string.about_support_email), substring = true)
                .performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(string(R.string.about_view_online)).assertIsDisplayed()
            if (title == R.string.about_privacy_policy) {
                scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            } else {
                compose.onNodeWithText(string(R.string.settings_close)).performClick()
            }
        }

        clickText(R.string.about_contact_support)
        compose.onNode(hasText(string(R.string.about_support_email)) and hasAnyAncestor(isDialog()))
            .assertIsDisplayed()
        compose.onNode(hasText(string(R.string.about_email_support)) and hasAnyAncestor(isDialog()))
            .assertIsDisplayed()
        compose.onNode(hasText(string(R.string.settings_close)) and hasAnyAncestor(isDialog()))
            .performClick()
    }

    private fun seedCachedRates() = runBlocking {
        val directory = context.noBackupFilesDir
        val provider = FrankfurterRateSource.id
        val fetchedAt = Instant.now()
        fun table(date: LocalDate, yen: String) = UsdRateTable(
            mapOf("KWD" to "1", "EUR" to "1", "JPY" to yen, "GBP" to "0.8", "CAD" to "1.4", "CHF" to "0.9", "AUD" to "1.5")
                .map { (code, value) -> Currency.getInstance(code) to UsdQuote(value.toBigDecimal(), date) }
                .toMap(),
        )
        RatesCache(File(directory, "$provider-latest-rates.properties"))
            .write(RateSnapshot(table(chartEnd, "100"), fetchedAt))
        val dated = File(directory, "$provider-dated-rates").apply { mkdirs() }
        RatesCache(File(dated, "$today.properties"), today)
            .write(RateSnapshot(table(today, "125"), fetchedAt))
        val unavailable = today.minusDays(1)
        RatesCache(File(dated, "$unavailable.properties"), unavailable)
            .write(RateSnapshot(UsdRateTable(emptyMap()), fetchedAt))
        val history = File(directory, "$provider-history").apply { mkdirs() }
        RateHistoryCache(history).write(
            HistorySnapshot(
                FxPair(eur, jpy),
                listOf(
                    RateObservation(chartEnd.minusDays(2), BigDecimal("100")),
                    RateObservation(chartEnd.minusDays(1), BigDecimal("125")),
                    RateObservation(chartEnd, BigDecimal("200")),
                ),
                chartEnd,
                fetchedAt,
            ),
        )
    }

    private fun launchCalculator() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForText(R.string.refresh_rates)
    }

    protected fun openCost() {
        compose.onNodeWithText(string(R.string.check_cost)).performClick()
        waitForText(R.string.refresh_rates)
    }

    protected fun restartCalculator() {
        scenario.close()
        launchCalculator()
    }

    private fun currencyButton(side: Int, current: String): SemanticsNodeInteraction {
        val label = string(R.string.selected_currency, string(side), Currency.getInstance(current).getDisplayName(locale))
        return compose.onNodeWithContentDescription(label).performScrollTo()
    }

    private fun assertPair(paid: String, received: String) {
        currencyButton(R.string.picker_paid, paid).assertIsDisplayed()
        currencyButton(R.string.picker_received, received).assertIsDisplayed()
    }

    private fun openPicker(side: Int, current: String) {
        currencyButton(side, current).performClick()
    }

    protected fun chooseCurrency(side: Int, current: String, code: String, query: String = code) {
        openPicker(side, current)
        compose.onNode(hasSetTextAction() and hasText(string(R.string.search_currency))).performTextReplacement(query)
        compose.onNode(hasText(code) and hasClickAction() and !hasSetTextAction()).performClick()
    }

    private fun field(label: Int): SemanticsNodeInteraction =
        compose.onNode(hasText(string(label)) and hasSetTextAction())

    protected fun editAmount(label: Int, value: String) {
        field(label).performScrollTo().performTextReplacement(value)
    }

    protected fun assertAmount(label: Int, value: String) {
        field(label).performScrollTo().assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(value)))
    }

    protected fun assertReference(amount: String, currency: Currency) {
        compose.onNodeWithTag("reference_amount_value").performScrollTo().assertIsDisplayed()
            .assertTextEquals(money(amount, currency))
    }

    protected fun assertCost(amount: String, currency: Currency, percent: String, assessment: Int) {
        compose.onNodeWithTag("cost_amount_value").performScrollTo().assertIsDisplayed()
            .assertTextEquals(money(amount, currency))
        val percentage = NumberFormat.getPercentInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(percent.toBigDecimal().movePointLeft(2))
        compose.onNodeWithText(string(R.string.cost_share, percentage)).performScrollTo().assertIsDisplayed()
        compose.mainClock.advanceTimeBy(750)
        showText(assessment)
    }

    private data class ExpectedCost(val received: String, val cost: String, val percent: String, val assessment: Int)

    private fun money(amount: String, currency: Currency): String = NumberFormat.getCurrencyInstance(locale).apply {
        this.currency = currency
        minimumFractionDigits = currency.defaultFractionDigits
        maximumFractionDigits = currency.defaultFractionDigits
    }.format(amount.toBigDecimal())

    protected fun dateLabel(date: LocalDate): String =
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))

    private fun openDatePicker(label: String) {
        compose.onNodeWithContentDescription(string(R.string.change_rate_date_accessibility, label))
            .performScrollTo().performClick()
    }

    protected fun selectToday() {
        openDatePicker(string(R.string.rate_latest))
        compose.onNodeWithText(string(R.string.apply_rate_date)).performClick()
        waitForText(R.string.rates_cached)
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText(dateLabel(today)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertChartObservation(base: String, quote: String, rate: String, date: LocalDate) {
        val formattedRate = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 6 }
            .format(rate.toBigDecimal())
        val rateText = string(R.string.reference_rate, base, formattedRate, quote)
        val dateText = string(R.string.rate_date, dateLabel(date))
        val matcher = hasText(rateText) and hasText(dateText)
        compose.waitUntil(20_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(matcher).performScrollTo().assertIsDisplayed()
    }

    private fun clickText(label: Int) {
        compose.onNode(hasText(string(label)) and hasClickAction()).performScrollTo().performClick()
    }

    private fun clickDescription(label: Int) =
        compose.onNodeWithContentDescription(string(label)).performScrollTo().performClick()

    private fun showText(label: Int) {
        waitForText(label)
        compose.onNodeWithText(string(label)).performScrollTo().assertIsDisplayed()
    }

    private fun waitForText(label: Int) {
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText(string(label)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    protected fun string(label: Int, vararg args: Any): String = context.getString(label, *args)
}
