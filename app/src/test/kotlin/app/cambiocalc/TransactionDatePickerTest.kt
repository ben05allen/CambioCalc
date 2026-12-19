package app.cambiocalc

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionDatePickerTest {
    private val today = LocalDate.of(2026, 12, 31)

    @Test
    fun savedDateInNextYearStartsPickerAtToday() {
        assertEquals(today, initialTransactionPickerDate(today.plusDays(1), today))
    }

    @Test
    fun pickerRetainsValidDatesAndDefaultsToToday() {
        assertEquals(today, initialTransactionPickerDate(null, today))
        assertEquals(today.minusYears(30), initialTransactionPickerDate(today.minusYears(30), today))
        assertEquals(LocalDate.of(1900, 1, 1), initialTransactionPickerDate(LocalDate.of(1899, 12, 31), today))
    }
}
