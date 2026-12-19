package com.shruti.wanderstow.ui.trips.form

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class TripDateField {
    Start,
    End,
}

@Composable
internal fun TripFormRoute(
    onClose: () -> Unit,
    viewModel: TripFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(state.status) {
        if (state.status == TripFormStatus.Saved || state.status == TripFormStatus.Archived) close()
    }
    BackHandler(enabled = state.isBusy) {}

    when (state.status) {
        TripFormStatus.Loading -> EditTripNotice(R.string.edit_trip_loading, onClose)
        TripFormStatus.LoadFailed -> EditTripNotice(R.string.edit_trip_load_failed, onClose, viewModel::retryLoad)
        TripFormStatus.Unavailable -> EditTripNotice(R.string.edit_trip_unavailable, onClose)
        else -> TripFormScreen(
            state = state,
            onNameChange = viewModel::setName,
            onDestinationChange = viewModel::setDestination,
            onStartDateChange = viewModel::setStartDate,
            onEndDateChange = viewModel::setEndDate,
            onSave = viewModel::save,
            onArchive = viewModel::archive,
            onCancel = onClose,
        )
    }
}

@Composable
private fun EditTripNotice(
    @StringRes message: Int,
    onClose: () -> Unit,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.edit_trip_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(message))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onClose) { Text(stringResource(R.string.create_trip_cancel)) }
            if (onRetry != null) {
                Button(onClick = onRetry) { Text(stringResource(R.string.edit_trip_retry)) }
            }
        }
    }
}

@Composable
private fun TripFormScreen(
    state: TripFormUiState,
    onNameChange: (String) -> Unit,
    onDestinationChange: (String) -> Unit,
    onStartDateChange: (LocalDate) -> Unit,
    onEndDateChange: (LocalDate) -> Unit,
    onSave: () -> Unit,
    onArchive: () -> Unit,
    onCancel: () -> Unit,
) {
    var dateField by rememberSaveable { mutableStateOf<TripDateField?>(null) }
    var showArchiveConfirmation by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    val nameMissing = state.showValidation && state.name.isBlank()
    val destinationMissing = state.showValidation && state.destination.isBlank()
    val endDateError = when {
        !state.showValidation -> null
        state.endDate == null -> stringResource(R.string.create_trip_end_required)
        state.datesOutOfOrder -> stringResource(R.string.create_trip_date_order)
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(if (state.isEditing) R.string.edit_trip_title else R.string.create_trip_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        OutlinedTextField(
            value = state.name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.create_trip_name)) },
            enabled = state.canEdit,
            singleLine = true,
            isError = nameMissing,
            supportingText = if (nameMissing) {
                { Text(stringResource(R.string.create_trip_name_required)) }
            } else null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
        )
        OutlinedTextField(
            value = state.destination,
            onValueChange = onDestinationChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.create_trip_destination)) },
            enabled = state.canEdit,
            singleLine = true,
            isError = destinationMissing,
            supportingText = if (destinationMissing) {
                { Text(stringResource(R.string.create_trip_destination_required)) }
            } else null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
        )
        TripDateButton(
            label = stringResource(R.string.create_trip_start),
            displayDate = state.startDate?.format(dateFormat),
            error = if (state.showValidation && state.startDate == null) {
                stringResource(R.string.create_trip_start_required)
            } else null,
            enabled = state.canEdit,
            onClick = { dateField = TripDateField.Start },
        )
        TripDateButton(
            label = stringResource(R.string.create_trip_end),
            displayDate = state.endDate?.format(dateFormat),
            error = endDateError,
            enabled = state.canEdit,
            onClick = { dateField = TripDateField.End },
        )
        val writeFailure = when (state.status) {
            TripFormStatus.SaveFailed -> R.string.create_trip_save_failed
            TripFormStatus.ArchiveFailed -> R.string.archive_trip_failed
            else -> null
        }
        if (writeFailure != null) {
            Text(
                text = stringResource(writeFailure),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onCancel, enabled = state.canEdit) {
                Text(stringResource(R.string.create_trip_cancel))
            }
            Button(onClick = onSave, enabled = state.canEdit) {
                Text(
                    stringResource(
                        when {
                            state.status == TripFormStatus.Saving -> R.string.create_trip_saving
                            state.isEditing -> R.string.edit_trip_save
                            else -> R.string.create_trip_save
                        },
                    ),
                )
            }
        }
        if (state.isEditing) {
            OutlinedButton(
                onClick = { showArchiveConfirmation = true },
                enabled = state.canEdit,
            ) {
                Text(
                    stringResource(
                        if (state.status == TripFormStatus.Archiving) R.string.archive_trip_in_progress
                        else R.string.archive_trip_title,
                    ),
                )
            }
        }
    }

    if (showArchiveConfirmation && state.isEditing && state.canEdit) {
        AlertDialog(
            onDismissRequest = { showArchiveConfirmation = false },
            title = { Text(stringResource(R.string.archive_trip_title)) },
            text = { Text(stringResource(R.string.archive_trip_confirm_description)) },
            confirmButton = {
                TextButton(onClick = {
                    showArchiveConfirmation = false
                    onArchive()
                }) {
                    Text(stringResource(R.string.archive_trip_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveConfirmation = false }) {
                    Text(stringResource(R.string.archive_trip_keep_active))
                }
            },
        )
    }

    dateField?.let { field ->
        val isStart = field == TripDateField.Start
        TripDateDialog(
            selectedDate = if (isStart) state.startDate else state.endDate,
            referenceDate = if (isStart) null else state.startDate,
            onDateSelected = if (isStart) onStartDateChange else onEndDateChange,
            onDismiss = { dateField = null },
        )
    }
}

@Composable
private fun TripDateButton(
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
private fun TripDateDialog(
    selectedDate: LocalDate?,
    referenceDate: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = selectedDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        initialDisplayedMonthMillis = (selectedDate ?: referenceDate)
            ?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = pickerState.selectedDateMillis != null,
                onClick = {
                    pickerState.getSelectedDate()?.let(onDateSelected)
                    onDismiss()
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
