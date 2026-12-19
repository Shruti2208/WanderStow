package com.shruti.wanderstow.ui.itinerary.form

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.ui.components.CalendarDateButton
import com.shruti.wanderstow.ui.components.CalendarDateDialog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ItineraryItemFormRoute(
    onClose: () -> Unit,
    viewModel: ItineraryItemFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(state.status) {
        if (state.status == ItineraryItemFormStatus.Saved || state.status == ItineraryItemFormStatus.Deleted) {
            close()
        }
    }
    BackHandler(enabled = state.isBusy) {}

    ItineraryItemFormScreen(
        state = state,
        onTitleChange = viewModel::setTitle,
        onDateChange = viewModel::setDate,
        onNotesChange = viewModel::setNotes,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onCancel = onClose,
        onRetryLoad = viewModel::retryLoad,
    )
}

@Composable
private fun ItineraryItemFormScreen(
    state: ItineraryItemFormUiState,
    onTitleChange: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onNotesChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    onRetryLoad: () -> Unit,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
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
            text = stringResource(
                if (state.isEditing) R.string.itinerary_item_edit_title else R.string.itinerary_item_add_title,
            ),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        val notice = when (state.status) {
            ItineraryItemFormStatus.Loading -> R.string.itinerary_item_loading
            ItineraryItemFormStatus.LoadFailed -> R.string.itinerary_item_load_failed
            ItineraryItemFormStatus.Unavailable -> R.string.itinerary_item_unavailable
            else -> null
        }
        if (notice != null) {
            Text(stringResource(notice), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCancel) { Text(stringResource(R.string.create_trip_cancel)) }
                if (state.status == ItineraryItemFormStatus.LoadFailed) {
                    Button(onClick = onRetryLoad) { Text(stringResource(R.string.edit_trip_retry)) }
                }
            }
        } else {
            OutlinedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.itinerary_item_title)) },
                enabled = state.canEdit,
                singleLine = true,
                isError = state.titleMissing,
                supportingText = if (state.titleMissing) {
                    { Text(stringResource(R.string.itinerary_item_title_required)) }
                } else null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            CalendarDateButton(
                label = stringResource(R.string.itinerary_item_date),
                displayDate = state.date?.format(dateFormat),
                error = when {
                    state.dateMissing -> stringResource(R.string.itinerary_item_date_required)
                    state.dateOutsideTrip -> stringResource(R.string.itinerary_item_date_outside_trip)
                    else -> null
                },
                enabled = state.canEdit,
                onClick = {
                    focusManager.clearFocus()
                    showDatePicker = true
                },
            )
            OutlinedTextField(
                value = state.notes,
                onValueChange = onNotesChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.itinerary_item_notes)) },
                enabled = state.canEdit,
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            val writeFailure = when (state.status) {
                ItineraryItemFormStatus.SaveFailed -> R.string.itinerary_item_save_failed
                ItineraryItemFormStatus.DeleteFailed -> R.string.itinerary_item_delete_failed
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
                                state.status == ItineraryItemFormStatus.Saving -> R.string.itinerary_item_saving
                                state.isEditing -> R.string.edit_trip_save
                                else -> R.string.itinerary_item_save
                            },
                        ),
                    )
                }
            }
            if (state.isEditing) {
                OutlinedButton(
                    enabled = state.canEdit,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        focusManager.clearFocus()
                        showDeleteConfirmation = true
                    },
                ) {
                    Text(
                        stringResource(
                            if (state.status == ItineraryItemFormStatus.Deleting) R.string.itinerary_item_deleting
                            else R.string.itinerary_item_delete,
                        ),
                    )
                }
            }
        }
    }

    if (showDeleteConfirmation && state.isEditing && state.canEdit) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(R.string.itinerary_item_delete_question)) },
            text = { Text(stringResource(R.string.itinerary_item_delete_description)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    onDelete()
                }) {
                    Text(stringResource(R.string.itinerary_item_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(R.string.itinerary_item_keep))
                }
            },
        )
    }

    if (showDatePicker) {
        CalendarDateDialog(
            selectedDate = state.date,
            referenceDate = null,
            onDateSelected = onDateChange,
            onDismiss = { showDatePicker = false },
            allowedDates = state.tripDates,
        )
    }
}
