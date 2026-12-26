package app.cambiocalc

import android.content.Intent
import androidx.activity.compose.setContent
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import java.io.IOException
import java.time.LocalDate
import java.util.Currency
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalculatorUiHostTest : CalculatorUiChecks() {
    @Test
    fun legalDocumentLinksOpenTheirDestinations() {
        compose.onNodeWithText(string(R.string.settings)).performClick()
        for ((title, links) in listOf(
            R.string.about_privacy_policy to listOf(
                "Frankfurter's privacy information" to "https://frankfurter.dev/#faq",
                "GitHub's privacy statement" to
                    "https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement",
                "Google's privacy policy" to "https://policies.google.com/privacy",
                "bnln@tb.pro" to "mailto:bnln@tb.pro",
            ),
            R.string.about_terms_of_service to listOf("bnln@tb.pro" to "mailto:bnln@tb.pro"),
        )) {
            compose.onNodeWithText(string(title)).performScrollTo().performClick()
            for ((label, url) in links) {
                compose.onNode(
                    hasClickAction() and hasAnyAncestor(hasText(label, substring = true)),
                    useUnmergedTree = true,
                ).performScrollTo().performClick()
                scenario.onActivity { activity ->
                    val intent = shadowOf(activity).nextStartedActivity
                    assertEquals(Intent.ACTION_VIEW, intent?.action)
                    assertEquals(url, intent?.dataString)
                }
            }
            compose.onNodeWithText(string(R.string.settings_close)).performClick()
        }
    }

    @Test
    fun localeChangePreservesBothAmountsAndFurtherEdits() {
        openCost()
        chooseCurrency(R.string.picker_paid, "EUR", "KWD")
        chooseCurrency(R.string.picker_received, "JPY", "USD")
        editAmount(R.string.amount_paid, "1.234")
        editAmount(R.string.amount_received, "1.20")
        RuntimeEnvironment.setQualifiers("de-rDE-w360dp-h640dp")
        scenario.recreate()
        assertAmount(R.string.amount_paid, "1,234")
        assertAmount(R.string.amount_received, "1,20")
        assertReference("1.23", usdCurrency)
        editAmount(R.string.amount_received, "1,10")
        RuntimeEnvironment.setQualifiers("en-rUS-w360dp-h640dp")
        scenario.recreate()
        assertAmount(R.string.amount_paid, "1.234")
        assertAmount(R.string.amount_received, "1.10")
        assertCost("0.134", Currency.getInstance("KWD"), "10.86", R.string.assessment_expensive)
    }

    @Test
    fun localeChangePreservesUnsavedThresholds() {
        openCost()
        chooseCurrency(R.string.picker_received, "JPY", "EUR")
        editAmount(R.string.amount_paid, "100")
        editAmount(R.string.amount_received, "97.25")
        compose.onNodeWithText(string(R.string.settings)).performScrollTo().performClick()
        editAmount(R.string.settings_pleased_below, "2.75")
        editAmount(R.string.settings_fair_below, "4.25")
        RuntimeEnvironment.setQualifiers("de-rDE-w360dp-h640dp")
        scenario.recreate()
        assertAmount(R.string.settings_pleased_below, "2,75")
        assertAmount(R.string.settings_fair_below, "4,25")
        editAmount(R.string.settings_pleased_below, "3,00")
        compose.onNodeWithText(string(R.string.settings_save_thresholds)).performScrollTo().performClick()
        assertCost("2.75", eur, "2.75", R.string.assessment_competitive)
    }

    @Test
    fun sameCurrencyCostSurvivesFailedHistoricalLookup() {
        val offlineSource = object : FxRateSource {
            override val id = "offline"
            override fun fetchLatest(): UsdRateTable = throw IOException("Offline")
            override fun fetchHistorical(date: LocalDate): UsdRateTable = throw IOException("Offline")
        }
        lateinit var model: RatesViewModel
        scenario.onActivity { activity ->
            val liveRates = ViewModelProvider(activity)[RatesViewModel::class.java]
            val latest = (liveRates.state as RatesState.Ready).snapshot
            model = RatesViewModel(
                offlineSource, readRates = { date -> if (date == null) latest else null },
                writeRates = { _, _ -> },
                savedState = SavedStateHandle(),
                ioDispatcher = Dispatchers.Main.immediate,
            )
            model.refreshIfDue()
            activity.setContent {
                CalculatorScreen(
                    rates = model, history = ViewModelProvider(activity)[RateHistoryViewModel::class.java],
                    thresholds = CostThresholds.Default, themeMode = ThemeMode.DEVICE,
                    supporterPreviewUnlocked = null, onSupporterPreviewChange = {}, onThemeChange = {},
                    onSaveThresholds = {}, recentCurrencyCodes = emptyList(), onCurrencySelected = {},
                    initialPair = FxPair(eur, Currency.getInstance("JPY")), onPairChange = {},
                )
            }
        }
        compose.runOnIdle { check(model.state is RatesState.Ready) }
        openCost()
        chooseCurrency(R.string.picker_received, "JPY", "EUR")
        editAmount(R.string.amount_paid, "100")
        editAmount(R.string.amount_received, "97")
        scenario.onActivity { model.selectDate(today) }
        compose.runOnIdle { check(model.state == RatesState.Failed) }
        assertCost("3", eur, "3", R.string.assessment_fair)
        compose.onNodeWithText(string(R.string.historical_rates_failed)).assertDoesNotExist()
        chooseCurrency(R.string.picker_received, "EUR", "JPY")
        compose.onNodeWithText(string(R.string.historical_rates_failed)).assertExists()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "de-rDE-w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GermanLargeTextUiHostTest : CalculatorUiChecks() {
    @Before
    override fun setUp() {
        RuntimeEnvironment.setFontScale(1.5f)
        super.setUp()
    }

    @After
    override fun tearDown() {
        try {
            super.tearDown()
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w800dp-h1280dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabletUiHostTest : CalculatorUiChecks()
