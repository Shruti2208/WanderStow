package com.shruti.wanderstow.ui.field

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.journey.hasPreciseLocation
import com.shruti.wanderstow.ui.components.PageHeader
import com.shruti.wanderstow.ui.field.route.FieldRoutePreview
import com.shruti.wanderstow.ui.field.saved.JourneyImportStatus
import com.shruti.wanderstow.ui.field.saved.SavedJourneyRow
import com.shruti.wanderstow.ui.field.saved.SavedJourneysControls
import com.shruti.wanderstow.ui.field.saved.SavedJourneysUiState
import com.shruti.wanderstow.ui.theme.ForestPine
import com.shruti.wanderstow.ui.theme.Parchment
import java.time.Instant

@Composable
internal fun FieldRoute(
    onOpenJourney: (Long) -> Unit,
    openRecordingControls: Boolean,
    onRecordingControlsOpened: () -> Unit,
    viewModel: FieldViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedJourneys by viewModel.savedJourneys.collectAsStateWithLifecycle()
    val importStatus by viewModel.importStatus.collectAsStateWithLifecycle()
    val openGpx = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), viewModel::importGpx)
    val listState = rememberLazyListState()
    LaunchedEffect(openRecordingControls) {
        if (openRecordingControls) {
            listState.scrollToItem(0)
            onRecordingControlsOpened()
        }
    }
    var locationDenied by rememberSaveable { mutableStateOf(false) }
    var notificationAsked by rememberSaveable { mutableStateOf(false) }
    var notificationDenied by rememberSaveable { mutableStateOf(false) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationDenied = !granted
        viewModel.startOrResume()
    }
    val start = {
        locationDenied = false
        if (Build.VERSION.SDK_INT >= 33 && !notificationAsked &&
            !NotificationManagerCompat.from(context).areNotificationsEnabled()
        ) {
            notificationAsked = true
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.startOrResume()
        }
    }
    val location = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (context.hasPreciseLocation()) start() else locationDenied = true
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        PageHeader(R.string.field_title)
        FieldScreen(
            state = state,
            savedJourneys = savedJourneys,
            importStatus = importStatus,
            onImportGpx = {
                if (viewModel.beginImport()) {
                    try {
                        openGpx.launch(arrayOf("*/*"))
                    } catch (_: ActivityNotFoundException) {
                        viewModel.onImportPickerUnavailable()
                    }
                }
            },
            listState = listState,
            onOpenJourney = onOpenJourney,
            locationDenied = locationDenied && !context.hasPreciseLocation(),
            notificationDenied = notificationDenied && !NotificationManagerCompat.from(context).areNotificationsEnabled(),
            onStartOrResume = {
                if (context.hasPreciseLocation()) {
                    start()
                } else {
                    location.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                }
            },
            onPause = viewModel::pause,
            onStop = viewModel::stop,
            onAppSettings = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
            },
            onLocationSettings = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
        )
    }
}

@Composable
internal fun FieldScreen(
    state: FieldUiState,
    savedJourneys: SavedJourneysUiState,
    importStatus: JourneyImportStatus,
    onImportGpx: () -> Unit,
    listState: LazyListState,
    onOpenJourney: (Long) -> Unit,
    locationDenied: Boolean,
    notificationDenied: Boolean,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onAppSettings: () -> Unit,
    onLocationSettings: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(SavedJourneySort.Newest) }
    val journeys = (savedJourneys as? SavedJourneysUiState.Content)?.journeys.orEmpty()
    val dateFormatter = rememberJourneyDateFormatter()
    val importedLabel = stringResource(R.string.field_imported_track)
    val visibleJourneys = remember(journeys, query, sort, dateFormatter, importedLabel) {
        journeys.visibleJourneys(query, sort) { summary ->
            val name = summary.name ?: if (summary.imported) importedLabel else ""
            "$name ${dateFormatter.format(Instant.ofEpochMilli(summary.startedAtMillis))}"
        }
    }

    val recording = state.status.hasRecordingActions
    val contentInsets = Modifier.padding(horizontal = 20.dp)
    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            var summaryHeightPx by remember { mutableIntStateOf(0) }
            val summaryHeight = with(LocalDensity.current) { summaryHeightPx.toDp() }
            val previewHeight = (maxHeight - summaryHeight).coerceAtLeast(220.dp)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = if (recording) 0.dp else 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "recording-controls") {
                    Column {
                        FieldRecordingSummary(
                            state, locationDenied, notificationDenied, onStartOrResume, onAppSettings, onLocationSettings,
                            modifier = if (recording) Modifier.onSizeChanged { summaryHeightPx = it.height } else contentInsets,
                        )
                        if (recording && state.route.isNotEmpty()) {
                            Surface(color = ForestPine, contentColor = Parchment) {
                                FieldRoutePreview(
                                    state.route,
                                    modifier = Modifier.fillMaxWidth().height(previewHeight),
                                    inRecordingPanel = true,
                                )
                            }
                        }
                    }
                }
                if (!recording && state.route.isNotEmpty()) {
                    item(key = "current-route-${state.journeyId}") { FieldRoutePreview(state.route, contentInsets) }
                }
                item(key = "saved-journeys-heading") {
                    Column(contentInsets) {
                        Text(
                            stringResource(R.string.field_saved_journeys),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() },
                        )
                        OutlinedButton(
                            onClick = onImportGpx,
                            enabled = importStatus != JourneyImportStatus.ChoosingFile &&
                                importStatus != JourneyImportStatus.Importing,
                            shape = MaterialTheme.shapes.small,
                        ) { Text(stringResource(R.string.field_import_gpx)) }
                        JourneyImportMessage(importStatus)
                    }
                }
                when (savedJourneys) {
                    SavedJourneysUiState.Loading -> item {
                        Text(stringResource(R.string.field_saved_journeys_loading), contentInsets)
                    }
                    SavedJourneysUiState.Unavailable -> item {
                        Text(stringResource(R.string.field_saved_journeys_unavailable), contentInsets)
                    }
                    is SavedJourneysUiState.Content -> {
                        if (journeys.isEmpty()) {
                            item { Text(stringResource(R.string.field_saved_journeys_empty), contentInsets) }
                        } else {
                            item(key = "saved-journeys-controls") {
                                Column(contentInsets) {
                                    SavedJourneysControls(
                                        query = query,
                                        sort = sort,
                                        onQueryChange = { query = it },
                                        onSortChange = { sort = it },
                                    )
                                }
                            }
                            if (visibleJourneys.isEmpty()) {
                                item { Text(stringResource(R.string.field_journeys_no_matches), contentInsets) }
                            }
                            items(visibleJourneys, key = { it.summary.id }) { journey ->
                                Column(contentInsets) {
                                    SavedJourneyRow(journey, onOpen = { onOpenJourney(journey.summary.id) })
                                }
                            }
                        }
                    }
                }
            }
        }
        if (recording) {
            FieldRecordingActionBar(state, onStartOrResume, onPause, onStop)
        }
    }
}

@Composable
private fun JourneyImportMessage(status: JourneyImportStatus) {
    val message = when (status) {
        JourneyImportStatus.Importing -> stringResource(R.string.field_import_gpx_working)
        is JourneyImportStatus.Imported -> pluralStringResource(R.plurals.field_import_gpx_success, status.count, status.count)
        JourneyImportStatus.Failed -> stringResource(R.string.field_import_gpx_failed)
        else -> return
    }
    Text(
        message,
        color = if (status == JourneyImportStatus.Failed) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
