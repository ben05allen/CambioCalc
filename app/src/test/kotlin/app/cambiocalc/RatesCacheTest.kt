package app.cambiocalc

import java.io.File
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.Currency
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class RatesCacheTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val date = LocalDate.of(2026, 12, 19)
    private val eur = Currency.getInstance("EUR")
    private val jpy = Currency.getInstance("JPY")
    private val snapshot = RateSnapshot(
        UsdRateTable(
            mapOf(
                eur to UsdQuote(BigDecimal("0.8"), date),
                jpy to UsdQuote(BigDecimal("144"), date.minusDays(1)),
            ),
        ),
        Instant.parse("2026-12-20T00:00:00Z"),
    )

    @Test
    fun historicalTableRoundTripsWithObservationAndFetchDates() = runBlocking {
        val file = File(folder.root, "dated/$date.properties")
        RatesCache(file, date).write(snapshot)

        val restored = requireNotNull(RatesCache(file, date).read())
        assertEquals(snapshot.table.quotes, restored.table.quotes)
        assertEquals(snapshot.fetchedAt, restored.fetchedAt)
        assertTrue(requireNotNull(restored.table.referenceRate(eur, jpy)).isEstimatedFor(date))
        assertNull(RatesCache(file, date.minusDays(1)).read())
    }

    @Test
    fun genuinelyEmptyHistoricalTableCanBeRestored() = runBlocking {
        val file = File(folder.root, "dated/$date.properties")
        RatesCache(file, date).write(RateSnapshot(UsdRateTable(emptyMap()), snapshot.fetchedAt))
        val restored = requireNotNull(RatesCache(file, date).read())
        assertTrue(restored.table.quotes.isEmpty())
        assertEquals(snapshot.fetchedAt, restored.fetchedAt)
        assertNull(RatesCache(file).read())
    }

    @Test
    fun retainingRecentHistoricalDatesPreservesRecentlyReadTablesAndLatestRates() = runBlocking {
        val directory = folder.newFolder("dated")
        fun fileFor(day: LocalDate) = File(directory, "$day.properties")
        val oldestFile = fileFor(date)
        RatesCache(oldestFile, date).write(snapshot)
        assertTrue(oldestFile.setLastModified(1_000))
        for (offset in 1L until 365L) {
            val file = fileFor(date.plusDays(offset))
            oldestFile.copyTo(file)
            assertTrue(file.setLastModified((offset + 1) * 1_000))
        }
        val evictedFile = fileFor(date.plusDays(1))
        val backup = File(directory, "${evictedFile.name}.bak")
        evictedFile.copyTo(backup)
        assertTrue(backup.setLastModified(evictedFile.lastModified()))
        val unrelated = File(directory, "unrelated.properties").apply { writeText("keep") }
        val latest = File(folder.root, "latest.properties")
        RatesCache(latest).write(snapshot)

        // A successful read makes the oldest table recently used without changing its fetch time.
        assertEquals(snapshot.fetchedAt, RatesCache(oldestFile, date).read()?.fetchedAt)
        val newDate = date.plusDays(365)
        val newFile = fileFor(newDate)
        RatesCache(newFile, newDate).write(snapshot)

        assertNotNull(RatesCache(oldestFile, date).read())
        assertNotNull(RatesCache(newFile, newDate).read())
        assertFalse(evictedFile.exists())
        assertFalse(backup.exists())
        assertEquals(365, directory.listFiles().orEmpty().count { it != unrelated && it.extension == "properties" })
        assertTrue(unrelated.exists())
        assertNotNull(RatesCache(latest).read())
    }
}
