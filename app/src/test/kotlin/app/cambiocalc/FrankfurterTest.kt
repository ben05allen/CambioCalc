package app.cambiocalc

import java.io.IOException
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Currency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class FrankfurterTest {
    private val date = LocalDate.of(2026, 12, 19)
    private val eur = Currency.getInstance("EUR")
    private val jpy = Currency.getInstance("JPY")

    @Test
    fun genuinelyEmptyHistoricalResponseIsValidButEmptyLatestResponseFails() {
        assertTrue(readFrankfurterRates("[]".reader(), date).quotes.isEmpty())
        assertThrows(IOException::class.java) { readFrankfurterRates("[]".reader()) }
    }

    @Test
    fun responseWithOnlyUnusableRowsFails() {
        val responses = listOf(
            "[{}]",
            """[{"base":"EUR","quote":"JPY","date":"$date","rate":160}]""",
            """[{"base":"USD","quote":"JPY","date":"${date.plusDays(1)}","rate":160}]""",
            """[{"base":"USD","quote":"JPY","date":"$date","rate":0}]""",
            """[{"base":"USD","quote":"JPY","date":"invalid","rate":160}]""",
            "[] {}",
        )
        for (response in responses) {
            assertThrows(response, IOException::class.java) {
                readFrankfurterRates(response.reader(), date)
            }
        }
    }

    @Test
    fun historicalResponseKeepsValidRowsAndTheirActualDates() {
        val earlierDate = date.minusDays(1)
        val response = """
            [
                {"base":"USD","quote":"EUR","date":"$date","rate":0.8},
                {"base":"USD","quote":"JPY","date":"$earlierDate","rate":144},
                {"base":"USD","quote":"JPY","date":"${date.plusDays(1)}","rate":160},
                {"base":"USD","quote":"EUR","date":"$earlierDate","rate":0.9},
                {}
            ]
        """.trimIndent()
        val table = readFrankfurterRates(response.reader(), date)
        assertEquals(UsdQuote(BigDecimal("0.8"), date), table.quotes[eur])
        assertEquals(UsdQuote(BigDecimal("144"), earlierDate), table.quotes[jpy])
        assertTrue(requireNotNull(table.referenceRate(eur, jpy)).isEstimatedFor(date))
    }
}
