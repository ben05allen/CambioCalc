package app.cambiocalc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val earliestTransactionDate = LocalDate.of(1900, 1, 1)

internal fun initialTransactionPickerDate(selectedDate: LocalDate?, today: LocalDate): LocalDate =
    (selectedDate ?: today).coerceIn(earliestTransactionDate, today)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionDatePicker(
    selectedDate: LocalDate?,
    locale: Locale,
    onDateSelected: (LocalDate?) -> Unit,
) {
    var showingCalendar by rememberSaveable { mutableStateOf(false) }
    val dateLabel = selectedDate?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
        ?: stringResource(R.string.rate_latest)
    val changeDateLabel = stringResource(R.string.change_rate_date_accessibility, dateLabel)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.transaction_date),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                onClick = { showingCalendar = true },
                modifier = Modifier.weight(1f).semantics { contentDescription = changeDateLabel },
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_calendar), null, Modifier.size(18.dp))
                    Text(dateLabel, Modifier.weight(1f))
                    Icon(painterResource(R.drawable.ic_down), null, Modifier.size(18.dp))
                }
            }
            if (selectedDate != null) {
                TextButton(onClick = { onDateSelected(null) }) {
                    Text(stringResource(R.string.use_latest_rates))
                }
            }
        }
    }

    if (showingCalendar) {
        val today = LocalDate.now()
        val latestMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val selectableDates = remember(today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= latestMillis
            }
        }
        val initialDate = initialTransactionPickerDate(selectedDate, today)
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            yearRange = earliestTransactionDate.year..today.year,
            selectableDates = selectableDates,
        )
        DatePickerDialog(
            onDismissRequest = { showingCalendar = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = picker.selectedDateMillis ?: return@TextButton
                        val date = Instant.ofEpochMilli(millis).atOffset(ZoneOffset.UTC).toLocalDate()
                        onDateSelected(date)
                        showingCalendar = false
                    },
                    enabled = picker.selectedDateMillis?.let(selectableDates::isSelectableDate) == true,
                ) {
                    Text(stringResource(R.string.apply_rate_date))
                }
            },
            dismissButton = {
                TextButton(onClick = { showingCalendar = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        ) {
            DatePicker(state = picker, modifier = Modifier.verticalScroll(rememberScrollState()))
        }
    }
}
