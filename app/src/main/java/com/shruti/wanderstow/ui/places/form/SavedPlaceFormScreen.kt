package com.shruti.wanderstow.ui.places.form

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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.ui.theme.WanderStowTheme

@Composable
internal fun SavedPlaceFormRoute(
    onClose: () -> Unit,
    viewModel: SavedPlaceFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(state.status) {
        if (state.status == SavedPlaceFormStatus.Saved || state.status == SavedPlaceFormStatus.Deleted) {
            close()
        }
    }
    BackHandler(enabled = state.isBusy) {}

    SavedPlaceFormScreen(
        state = state,
        onNameChange = viewModel::setName,
        onLatitudeChange = viewModel::setLatitude,
        onLongitudeChange = viewModel::setLongitude,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onRetryLoad = viewModel::retryLoad,
        onCancel = onClose,
    )
}

@Composable
private fun SavedPlaceFormScreen(
    state: SavedPlaceFormUiState,
    onNameChange: (String) -> Unit,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onRetryLoad: () -> Unit,
    onCancel: () -> Unit,
) {
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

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
                if (state.isEditing) R.string.saved_place_edit_title else R.string.saved_place_add_title,
            ),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        val notice = when (state.status) {
            SavedPlaceFormStatus.Loading -> R.string.saved_place_loading
            SavedPlaceFormStatus.LoadFailed -> R.string.saved_place_load_failed
            SavedPlaceFormStatus.Unavailable -> R.string.saved_place_unavailable
            else -> null
        }
        if (notice != null) {
            Text(stringResource(notice), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCancel) { Text(stringResource(R.string.create_trip_cancel)) }
                if (state.status == SavedPlaceFormStatus.LoadFailed) {
                    Button(onClick = onRetryLoad) { Text(stringResource(R.string.edit_trip_retry)) }
                }
            }
        } else {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.saved_place_name)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canEdit,
                singleLine = true,
                isError = state.nameMissing,
                supportingText = if (state.nameMissing) {
                    { Text(stringResource(R.string.saved_place_name_required)) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
            )
            CoordinateField(
                value = state.latitudeInput,
                onValueChange = onLatitudeChange,
                label = R.string.saved_place_latitude_label,
                error = R.string.saved_place_latitude_invalid,
                isInvalid = state.latitudeInvalid,
                enabled = state.canEdit,
                imeAction = ImeAction.Next,
            )
            CoordinateField(
                value = state.longitudeInput,
                onValueChange = onLongitudeChange,
                label = R.string.saved_place_longitude_label,
                error = R.string.saved_place_longitude_invalid,
                isInvalid = state.longitudeInvalid,
                enabled = state.canEdit,
                imeAction = ImeAction.Done,
            )

            val writeFailure = when (state.status) {
                SavedPlaceFormStatus.SaveFailed -> R.string.saved_place_save_failed
                SavedPlaceFormStatus.DeleteFailed -> R.string.saved_place_delete_failed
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
                                state.status == SavedPlaceFormStatus.Saving -> R.string.saved_place_saving
                                state.isEditing -> R.string.edit_trip_save
                                else -> R.string.saved_place_save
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
                            if (state.status == SavedPlaceFormStatus.Deleting) R.string.saved_place_deleting
                            else R.string.saved_place_delete,
                        ),
                    )
                }
            }
        }
    }

    if (showDeleteConfirmation && state.isEditing && state.canEdit) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(R.string.saved_place_delete_question)) },
            text = { Text(stringResource(R.string.saved_place_delete_description)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    onDelete()
                }) {
                    Text(stringResource(R.string.saved_place_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(R.string.saved_place_keep))
                }
            },
        )
    }
}

@Composable
private fun CoordinateField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes error: Int,
    isInvalid: Boolean,
    enabled: Boolean,
    imeAction: ImeAction,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        isError = isInvalid,
        supportingText = if (isInvalid) { { Text(stringResource(error)) } } else null,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = imeAction),
    )
}

@Preview(name = "Add saved place", widthDp = 360, heightDp = 720)
@Preview(name = "Add saved place · Large text", widthDp = 320, heightDp = 720, fontScale = 1.5f)
@Composable
private fun SavedPlaceFormPreview() {
    WanderStowTheme {
        SavedPlaceFormScreen(
            state = SavedPlaceFormUiState(),
            onNameChange = {},
            onLatitudeChange = {},
            onLongitudeChange = {},
            onSave = {},
            onDelete = {},
            onRetryLoad = {},
            onCancel = {},
        )
    }
}
