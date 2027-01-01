package com.shruti.wanderstow.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
internal fun CalendarDateButton(
    label: String,
    displayDate: String?,
    error: String?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), enabled = enabled) {
            Text(
                if (displayDate == null) label
                else stringResource(R.string.create_trip_date_value, label, displayDate),
            )
        }
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarDateDialog(
    selectedDate: LocalDate?,
    referenceDate: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    allowedDates: ClosedRange<LocalDate>? = null,
) {
    val selectableDates = remember(allowedDates) {
        if (allowedDates == null) DatePickerDefaults.AllDates
        else object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                Instant.ofEpochMilli(utcTimeMillis).atOffset(ZoneOffset.UTC).toLocalDate() in allowedDates
        }
    }
    val initialDate = selectedDate?.takeIf { allowedDates == null || it in allowedDates }
    val displayDate = initialDate ?: if (allowedDates == null) referenceDate
    else (referenceDate ?: LocalDate.now()).coerceIn(allowedDates)
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        initialDisplayedMonthMillis = displayDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        yearRange = allowedDates?.let { it.start.year..it.endInclusive.year } ?: DatePickerDefaults.YearRange,
        selectableDates = selectableDates,
    )
    val confirmedDate = pickerState.getSelectedDate()?.takeIf { allowedDates == null || it in allowedDates }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = confirmedDate != null,
                onClick = {
                    confirmedDate?.let {
                        onDateSelected(it)
                        onDismiss()
                    }
                },
            ) {
                Text(stringResource(R.string.create_trip_use_date))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.create_trip_cancel)) }
        },
    ) {
        DatePicker(state = pickerState)
    }
}
