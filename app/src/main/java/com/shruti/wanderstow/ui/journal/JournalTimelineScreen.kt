package com.shruti.wanderstow.ui.journal

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.ui.components.TripPageHeader
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@Composable
internal fun JournalTimelineRoute(
    onBack: () -> Unit,
    @StringRes backLabel: Int,
    viewModel: JournalTimelineViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val composer by viewModel.composer.collectAsStateWithLifecycle()
    val pickPhoto = rememberLauncherForActivityResult(PickVisualMedia(), viewModel::addPhoto)

    Column(modifier = Modifier.fillMaxSize()) {
        TripPageHeader(R.string.journal_timeline_title, onBack, backLabel)
        when (val timeline = state) {
            JournalTimelineUiState.Loading ->
                Text(stringResource(R.string.journal_loading), Modifier.padding(20.dp))

            JournalTimelineUiState.Unavailable ->
                Text(stringResource(R.string.journal_unavailable), Modifier.padding(20.dp))

            is JournalTimelineUiState.Content -> {
                JournalTimeline(timeline, viewModel::openComposer, viewModel::loadPhoto)
                composer?.let { draft ->
                    JournalNoteDialog(
                        draft,
                        onChange = viewModel::changeBody,
                        onLocationChange = viewModel::changeLocationTag,
                        onPickPhoto = { pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                        onRemovePhoto = viewModel::removePhoto,
                        loadPhoto = viewModel::loadPhoto,
                        onDismiss = viewModel::closeComposer,
                        onSave = viewModel::saveNote,
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalTimeline(
    state: JournalTimelineUiState.Content,
    onAddNote: () -> Unit,
    loadPhoto: suspend (UUID, Boolean) -> Bitmap?,
) {
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    val dateTimeFormat = remember(locale, zone) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
            .withZone(zone)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    state.trip.name,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Button(onClick = onAddNote) { Text(stringResource(R.string.journal_add_note)) }
            }
        }
        if (state.notes.isEmpty()) {
            item { Text(stringResource(R.string.journal_empty)) }
        }
        items(state.notes, key = { it.id }) { note ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        dateTimeFormat.format(note.createdAt),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    note.locationTag?.let { tag ->
                        Text(
                            stringResource(R.string.journal_tagged_location, tag),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (note.body.isNotEmpty()) Text(note.body, style = MaterialTheme.typography.bodyLarge)
                    note.photoIds.forEachIndexed { index, id ->
                        key(id) {
                            JournalPhotoPreview(
                                id,
                                draft = false,
                                description = stringResource(R.string.journal_photo_description, index + 1),
                                loadPhoto = loadPhoto,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalNoteDialog(
    draft: JournalComposerUiState,
    onChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: (UUID) -> Unit,
    loadPhoto: suspend (UUID, Boolean) -> Bitmap?,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.journal_add_note)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft.body,
                    onValueChange = onChange,
                    label = { Text(stringResource(R.string.journal_note)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !draft.busy,
                    minLines = 2,
                    maxLines = 5,
                )
                OutlinedTextField(
                    value = draft.locationTag,
                    onValueChange = onLocationChange,
                    label = { Text(stringResource(R.string.journal_location_tag)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !draft.busy,
                    singleLine = true,
                )
                if (draft.photoIds.size < MAX_JOURNAL_PHOTOS) {
                    TextButton(onClick = onPickPhoto, enabled = !draft.busy) {
                        Text(stringResource(R.string.journal_add_photo))
                    }
                }
                val message = when (draft.status) {
                    JournalComposerStatus.Importing -> R.string.journal_photo_importing
                    JournalComposerStatus.ImportFailed -> R.string.journal_photo_import_failed
                    JournalComposerStatus.SaveFailed -> R.string.journal_save_failed
                    else -> null
                }
                if (message != null) {
                    Text(
                        stringResource(message),
                        color = if (draft.busy) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                draft.photoIds.forEachIndexed { index, id ->
                    key(id) {
                        JournalPhotoPreview(
                            id,
                            draft = true,
                            description = stringResource(R.string.journal_photo_description, index + 1),
                            loadPhoto = loadPhoto,
                        )
                        TextButton(onClick = { onRemovePhoto(id) }, enabled = !draft.busy) {
                            Text(stringResource(R.string.journal_remove_photo, index + 1))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onSave, enabled = draft.canSave) {
                Text(stringResource(
                    if (draft.status == JournalComposerStatus.Saving) R.string.journal_saving
                    else R.string.journal_save_note,
                ))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !draft.busy) {
                Text(stringResource(R.string.create_trip_cancel))
            }
        },
    )
}
