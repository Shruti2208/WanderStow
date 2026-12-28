package com.shruti.wanderstow.ui.field

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.journey.data.MAX_JOURNEY_NAME_LENGTH
import com.shruti.wanderstow.journey.data.normalizedJourneyName
import com.shruti.wanderstow.journey.export.gpxShareChooser
import com.shruti.wanderstow.journey.gpx.GPX_MIME_TYPE
import com.shruti.wanderstow.ui.components.PageHeader
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun SavedJourneyRoute(
    onBack: () -> Unit,
    viewModel: SavedJourneyViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exportStatus by viewModel.exportStatus.collectAsStateWithLifecycle()
    val shareStatus by viewModel.shareStatus.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(shareStatus) {
        if (shareStatus is JourneyShareStatus.Ready) {
            viewModel.takeShareAttachment()?.let { attachment ->
                try {
                    context.startActivity(attachment.gpxShareChooser())
                } catch (_: ActivityNotFoundException) {
                    viewModel.onShareSheetUnavailable()
                }
            }
        }
    }
    val deleteStatus by viewModel.deleteStatus.collectAsStateWithLifecycle()
    val renameStatus by viewModel.renameStatus.collectAsStateWithLifecycle()
    var renameDraft by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(renameStatus) {
        if (renameStatus == JourneyRenameStatus.Saved) renameDraft = null
    }
    LaunchedEffect(deleteStatus) {
        if (deleteStatus == JourneyDeleteStatus.Deleted) onBack()
    }
    BackHandler(enabled = deleteStatus.busy) {}

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(GPX_MIME_TYPE)) {
        viewModel.exportTo(it)
    }
    Column(Modifier.fillMaxSize()) {
        val journey = state as? SavedJourneyUiState.Content
        PageHeader(
            title = journey?.name ?: stringResource(
                if (journey?.imported == true) R.string.field_imported_track else R.string.field_saved_journey,
            ),
            onBack = onBack,
            backLabel = R.string.field_back_to_field,
            backEnabled = !deleteStatus.busy,
        )
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val journey = state) {
                SavedJourneyUiState.Loading -> Text(stringResource(R.string.field_loading))
                SavedJourneyUiState.Unavailable -> {
                    if (!deleteStatus.busy) Text(stringResource(R.string.field_unavailable))
                }
                is SavedJourneyUiState.Content -> {
                    Text(journeyStartLabel(journey.startedAtMillis), style = MaterialTheme.typography.titleLarge)
                    Text(journeyElapsedLabel(journey.elapsedMillis))
                    Text(journeyDistanceLabel(journey.distanceMeters))
                    Text(pluralStringResource(R.plurals.field_points, journey.pointCount, journey.pointCount))
                    SavedJourneyActions(
                        canExport = journey.pointCount > 0,
                        enabled = !exportStatus.busy && !shareStatus.busy && !deleteStatus.busy &&
                            renameStatus != JourneyRenameStatus.Saving,
                        onShare = viewModel::prepareShare,
                        onRename = {
                            viewModel.beginRename()
                            renameDraft = journey.name.orEmpty()
                        },
                        onExport = {
                            viewModel.beginExport()?.let { filename ->
                                try {
                                    export.launch(filename)
                                } catch (_: ActivityNotFoundException) {
                                    viewModel.onExportPickerUnavailable()
                                }
                            }
                        },
                        onDelete = viewModel::deleteJourney,
                    )
                    JourneyExportMessage(exportStatus)
                    JourneyShareMessage(shareStatus)
                    JourneyDeleteMessage(deleteStatus)
                    if (journey.route.isNotEmpty()) {
                        FieldRoutePreview(journey.route)
                    } else {
                        Text(stringResource(R.string.field_route_empty))
                    }
                }
            }
        }
    }
    renameDraft?.let { draft ->
        RenameJourneyDialog(
            draft = draft,
            status = renameStatus,
            onChange = { renameDraft = it },
            onDismiss = { renameDraft = null },
            onSave = { viewModel.renameJourney(draft) },
        )
    }
}

@Composable
private fun SavedJourneyActions(
    canExport: Boolean,
    enabled: Boolean,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteConfirmation by rememberSaveable { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onRename, enabled = enabled, shape = MaterialTheme.shapes.small) {
            Text(stringResource(R.string.field_rename_journey))
        }
        if (canExport) {
            OutlinedButton(onClick = onExport, enabled = enabled, shape = MaterialTheme.shapes.small) {
                Text(stringResource(R.string.field_export_gpx))
            }
            OutlinedButton(onClick = onShare, enabled = enabled, shape = MaterialTheme.shapes.small) {
                Text(stringResource(R.string.field_share_gpx))
            }
        }
        TextButton(
            onClick = { showDeleteConfirmation = true },
            enabled = enabled,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            Text(stringResource(R.string.field_delete_journey))
        }
    }
    if (showDeleteConfirmation && enabled) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(stringResource(R.string.field_delete_journey_question)) },
            text = { Text(stringResource(R.string.field_delete_journey_description)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.field_delete_journey_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun RenameJourneyDialog(
    draft: String,
    status: JourneyRenameStatus,
    onChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val saving = status == JourneyRenameStatus.Saving
    val valid = normalizedJourneyName(draft) != null
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.field_rename_journey_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onChange,
                    label = { Text(stringResource(R.string.field_journey_name)) },
                    supportingText = if (!valid) {
                        { Text(stringResource(R.string.field_journey_name_hint, MAX_JOURNEY_NAME_LENGTH)) }
                    } else null,
                    singleLine = true,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (status == JourneyRenameStatus.Failed) {
                    Text(
                        stringResource(R.string.field_rename_journey_failed),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = valid && !saving) {
                Text(stringResource(if (saving) R.string.field_rename_journey_saving else R.string.field_rename_journey_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun JourneyDeleteMessage(status: JourneyDeleteStatus) {
    val message = when (status) {
        JourneyDeleteStatus.Deleting -> R.string.field_delete_journey_working
        JourneyDeleteStatus.Failed -> R.string.field_delete_journey_failed
        else -> return
    }
    Text(
        text = stringResource(message),
        color = if (status == JourneyDeleteStatus.Failed) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun JourneyExportMessage(status: JourneyExportStatus) {
    val message = when (status) {
        JourneyExportStatus.Writing -> R.string.field_export_gpx_writing
        JourneyExportStatus.Saved -> R.string.field_export_gpx_saved
        JourneyExportStatus.Failed -> R.string.field_export_gpx_failed
        else -> return
    }
    Text(
        text = stringResource(message),
        color = if (status == JourneyExportStatus.Failed) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun JourneyShareMessage(status: JourneyShareStatus) {
    val message = when (status) {
        JourneyShareStatus.Preparing -> R.string.field_share_gpx_working
        JourneyShareStatus.Failed -> R.string.field_share_gpx_failed
        else -> return
    }
    Text(
        text = stringResource(message),
        color = if (status == JourneyShareStatus.Failed) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
internal fun SavedJourneyRow(journey: SavedJourneyListItem, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val title = journey.summary.name
                    ?: if (journey.summary.imported) stringResource(R.string.field_imported_track) else null
                title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                Text(
                    journeyStartLabel(journey.summary.startedAtMillis),
                    style = if (title != null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                )
                Text(journeyElapsedLabel(journey.summary.elapsedMillis), style = MaterialTheme.typography.bodyMedium)
                Text(journeyDistanceLabel(journey.distanceMeters), style = MaterialTheme.typography.bodyMedium)
            }
            Icon(painterResource(R.drawable.ic_trip_open), contentDescription = null)
        }
    }
}

@Composable
internal fun journeyElapsedLabel(elapsedMillis: Long): String =
    stringResource(R.string.field_elapsed, journeyElapsedTime(elapsedMillis))

@Composable
internal fun journeyElapsedTime(elapsedMillis: Long): String {
    val seconds = elapsedMillis / 1_000
    return stringResource(R.string.field_elapsed_time, seconds / 3_600, seconds / 60 % 60, seconds % 60)
}

@Composable
internal fun journeyDistanceLabel(meters: Double): String =
    stringResource(R.string.field_distance, journeyDistanceValue(meters))

@Composable
internal fun journeyDistanceValue(meters: Double): String = if (meters < 1_000) {
    stringResource(R.string.field_distance_meters, meters)
} else {
    stringResource(R.string.field_distance_kilometers, meters / 1_000)
}

@Composable
private fun journeyStartLabel(startedAtMillis: Long): String =
    rememberJourneyDateFormatter().format(Instant.ofEpochMilli(startedAtMillis))

@Composable
internal fun rememberJourneyDateFormatter(): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    return remember(locale, zone) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.MEDIUM)
            .withLocale(locale)
            .withZone(zone)
    }
}
