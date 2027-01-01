package com.shruti.wanderstow.ui.places.form

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.ui.components.TripFormPage
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import com.shruti.wanderstow.ui.theme.WanderStowTheme

@Composable
internal fun SavedPlaceFormRoute(
    onClose: () -> Unit,
    viewModel: SavedPlaceFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    var pickingPin by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.status) {
        if (state.status == SavedPlaceFormStatus.Saved || state.status == SavedPlaceFormStatus.Deleted) {
            close()
        }
    }
    BackHandler(enabled = state.isBusy || state.isAddingDetails || pickingPin) {
        if (pickingPin) pickingPin = false
        else if (!state.isBusy) viewModel.returnToSearch()
    }

    if (pickingPin) {
        SavedPlacePinPicker(
            onBack = { pickingPin = false },
            onUsePin = { position ->
                viewModel.selectPin(position.latitude, position.longitude)
                pickingPin = false
            },
        )
        return
    }

    SavedPlaceFormScreen(
        state = state,
        onNameChange = viewModel::setName,
        onLatitudeChange = viewModel::setLatitude,
        onLongitudeChange = viewModel::setLongitude,
        onReturnToSearch = viewModel::returnToSearch,
        onDropPin = { pickingPin = true },
        onSearchQueryChange = viewModel::updateSearchQuery,
        onSearch = viewModel::search,
        onSelectResult = viewModel::selectResult,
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
    onReturnToSearch: () -> Unit,
    onDropPin: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelectResult: (PlaceSearchResult) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onRetryLoad: () -> Unit,
    onCancel: () -> Unit,
) {
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    TripFormPage(
        title = if (state.isEditing) R.string.saved_place_edit_title else R.string.saved_place_add_title,
        backLabel = if (state.isAddingDetails) {
            R.string.saved_place_back_to_search
        } else {
            R.string.trip_back_to_saved_places
        },
        onBack = {
            focusManager.clearFocus()
            if (state.isAddingDetails) onReturnToSearch() else onCancel()
        },
        backEnabled = !state.isBusy,
    ) {
        val notice = when (state.status) {
            SavedPlaceFormStatus.Loading -> R.string.saved_place_loading
            SavedPlaceFormStatus.LoadFailed -> R.string.saved_place_load_failed
            SavedPlaceFormStatus.Unavailable -> R.string.saved_place_unavailable
            else -> null
        }
        if (notice != null) {
            Text(stringResource(notice), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            if (state.status == SavedPlaceFormStatus.LoadFailed) {
                PrimaryActionButton(R.string.edit_trip_retry, onClick = onRetryLoad)
            }
        } else if (state.showSearch) {
            SavedPlaceSearchFields(
                state = state,
                onQueryChange = onSearchQueryChange,
                onSearch = onSearch,
                onSelectResult = onSelectResult,
                onDropPin = onDropPin,
            )
        } else {
            state.selectedLocation?.takeUnless { it == state.name }?.let { location ->
                Text(location, style = MaterialTheme.typography.bodyMedium)
            }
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
                    imeAction = if (state.showCoordinateFields) ImeAction.Next else ImeAction.Done,
                ),
            )
            if (state.showCoordinateFields) {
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
            }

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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCancel, enabled = state.canEdit) {
                    Text(stringResource(R.string.create_trip_cancel))
                }
                PrimaryActionButton(
                    label = when {
                        state.status == SavedPlaceFormStatus.Saving -> R.string.saved_place_saving
                        state.isEditing -> R.string.edit_trip_save
                        else -> R.string.saved_place_save
                    },
                    onClick = onSave,
                    enabled = state.canEdit,
                )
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
            onReturnToSearch = {},
            onDropPin = {},
            onSearchQueryChange = {},
            onSearch = {},
            onSelectResult = {},
            onSave = {},
            onDelete = {},
            onRetryLoad = {},
            onCancel = {},
        )
    }
}
