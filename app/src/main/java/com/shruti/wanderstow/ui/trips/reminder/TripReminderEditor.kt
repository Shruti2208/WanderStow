package com.shruti.wanderstow.ui.trips.reminder

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.isInputValid
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.reminder.resolveReminderTime
import com.shruti.wanderstow.ui.components.CalendarDateButton
import com.shruti.wanderstow.ui.components.CalendarDateDialog
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TripReminderEditor(
    tripStart: LocalDate,
    scheduledAt: Instant?,
    onSave: (Instant) -> Unit,
    onDismiss: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val now = ZonedDateTime.now(zone)
    val today = now.toLocalDate()
    val default = maxOf(tripStart.minusDays(1).atTime(9, 0), now.toLocalDateTime().plusMinutes(2).truncatedTo(ChronoUnit.MINUTES))
        .coerceAtMost(tripStart.atTime(23, 59))
    val existing = scheduledAt?.atZone(zone)?.toLocalDateTime()?.takeIf { it.toLocalDate() in today..tripStart }
    val initial = existing ?: default
    var dateEpochDay by rememberSaveable { mutableLongStateOf(initial.toLocalDate().toEpochDay()) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    var showInvalidTime by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(dateEpochDay)
    val time = rememberTimePickerState(initial.hour, initial.minute, DateFormat.is24HourFormat(LocalContext.current))
    val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(LocalConfiguration.current.locales[0])

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.trip_reminder_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CalendarDateButton(
                    label = stringResource(R.string.trip_reminder_date),
                    displayDate = date.format(dateFormat),
                    error = null,
                    enabled = !tripStart.isBefore(today),
                    onClick = { showCalendar = true },
                )
                TimeInput(time)
                Text(stringResource(R.string.trip_reminder_delivery), style = MaterialTheme.typography.bodySmall)
                if (showInvalidTime) {
                    Text(stringResource(R.string.trip_reminder_invalid_time), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            PrimaryActionButton(
                R.string.trip_reminder_save,
                enabled = time.isInputValid,
                onClick = {
                    val selected = date.atTime(LocalTime.of(time.hour, time.minute))
                    val at = resolveReminderTime(selected, tripStart, ZonedDateTime.now(zone))
                    if (at == null) showInvalidTime = true else onSave(at)
                },
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.create_trip_cancel)) }
        },
    )

    if (showCalendar && !tripStart.isBefore(today)) {
        CalendarDateDialog(
            selectedDate = date,
            referenceDate = today,
            allowedDates = today..tripStart,
            onDateSelected = {
                dateEpochDay = it.toEpochDay()
                showInvalidTime = false
            },
            onDismiss = { showCalendar = false },
        )
    }
}
