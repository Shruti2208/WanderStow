package com.shruti.wanderstow.ui.packing.form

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.ui.theme.WanderStowTheme

@Composable
internal fun PackingItemFormRoute(
    onClose: () -> Unit,
    viewModel: PackingItemFormViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(state.status) {
        if (state.status == PackingItemFormStatus.Saved || state.status == PackingItemFormStatus.Deleted) {
            close()
        }
    }
    BackHandler(enabled = state.isBusy) {}

    PackingItemFormScreen(
        state = state,
        onNameChange = viewModel::setName,
        onQuantityChange = viewModel::setQuantity,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onCancel = onClose,
        onRetryLoad = viewModel::retryLoad,
    )
}

@Composable
private fun PackingItemFormScreen(
    state: PackingItemFormUiState,
    onNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    onRetryLoad: () -> Unit,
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
                if (state.isEditing) R.string.packing_item_edit_title else R.string.packing_item_add_title,
            ),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )

        val notice = when (state.status) {
            PackingItemFormStatus.Loading -> R.string.packing_item_loading
            PackingItemFormStatus.LoadFailed -> R.string.packing_item_load_failed
            PackingItemFormStatus.Unavailable -> R.string.packing_item_unavailable
            else -> null
        }
        if (notice != null) {
            Text(stringResource(notice), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCancel) { Text(stringResource(R.string.create_trip_cancel)) }
                if (state.status == PackingItemFormStatus.LoadFailed) {
                    Button(onClick = onRetryLoad) { Text(stringResource(R.string.edit_trip_retry)) }
                }
            }
        } else {
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.packing_item_name)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canEdit,
                singleLine = true,
                isError = state.nameMissing,
                supportingText = if (state.nameMissing) {
                    { Text(stringResource(R.string.packing_item_name_required)) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
            )
            OutlinedTextField(
                value = state.quantityInput,
                onValueChange = onQuantityChange,
                label = { Text(stringResource(R.string.packing_item_quantity_label)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canEdit,
                singleLine = true,
                isError = state.quantityInvalid,
                supportingText = if (state.quantityInvalid) {
                    { Text(stringResource(R.string.packing_item_quantity_invalid)) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            )
            val writeFailure = when (state.status) {
                PackingItemFormStatus.SaveFailed -> R.string.packing_item_save_failed
                PackingItemFormStatus.DeleteFailed -> R.string.packing_item_delete_failed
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
                                state.status == PackingItemFormStatus.Saving -> R.string.packing_item_saving
                                state.isEditing -> R.string.edit_trip_save
                                else -> R.string.packing_item_save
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
                            if (state.status == PackingItemFormStatus.Deleting) R.string.packing_item_deleting
                            else R.string.packing_item_delete,
                        ),
                    )
                }
            }
        }
    }

    if (showDeleteConfirmation && state.isEditing && state.canEdit) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(R.string.packing_item_delete_question)) },
            text = { Text(stringResource(R.string.packing_item_delete_description)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    onDelete()
                }) {
                    Text(stringResource(R.string.packing_item_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(R.string.packing_item_keep))
                }
            },
        )
    }
}

@Preview(name = "Add packing item", widthDp = 360, heightDp = 720)
@Preview(name = "Add packing item · Large text", widthDp = 320, heightDp = 720, fontScale = 1.5f)
@Composable
private fun PackingItemFormPreview() {
    WanderStowTheme {
        PackingItemFormScreen(PackingItemFormUiState(), {}, {}, {}, {}, {}, {})
    }
}
