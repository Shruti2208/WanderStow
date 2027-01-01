package com.shruti.wanderstow.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapState
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.maps.TripMapKey
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.ui.components.PageHeader
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import com.shruti.wanderstow.ui.explore.map.ExploreMapContent
import com.shruti.wanderstow.ui.explore.map.ExploreMapPlacesUiState
import com.shruti.wanderstow.ui.explore.nearby.NearbyAmenitiesScreen
import java.util.UUID

private enum class ExploreMode(val label: Int) {
    Map(R.string.explore_map),
    Search(R.string.explore_by_name),
    Nearby(R.string.amenity_nearby),
}

@Composable
internal fun ExploreRoute(viewModel: ExploreViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableStateOf(ExploreMode.Map) }
    Column(Modifier.fillMaxSize()) {
        PageHeader(R.string.nav_explore)
        FlowRow(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ExploreMode.entries.forEach { option ->
                FilterChip(
                    selected = mode == option,
                    onClick = { mode = option },
                    label = { Text(stringResource(option.label)) },
                )
            }
        }
        when (mode) {
            ExploreMode.Map -> {
                val mapPlaces by viewModel.mapPlaces.collectAsStateWithLifecycle(ExploreMapPlacesUiState())
                val mapFilter by viewModel.mapFilter.collectAsStateWithLifecycle()
                val offlineMap by viewModel.offlineMap.collectAsStateWithLifecycle(OfflineMapState())
                val trip = state.activeTrips?.firstOrNull { it.id == mapPlaces.tripId }
                val selectedMap = offlineMap.takeIf { trip != null && it.key == TripMapKey(trip) }
                ExploreMapContent(
                    state = state,
                    mapPlaces = mapPlaces,
                    onSelectTrip = viewModel::selectMapTrip,
                    filter = mapFilter,
                    onSelectFilter = viewModel::selectMapFilter,
                    offlineMapStatus = selectedMap?.status ?: OfflineMapStatus.Checking,
                    mapRegion = selectedMap?.region,
                    onDownloadMap = viewModel::downloadOfflineMap,
                    onPauseDownload = viewModel::pauseOfflineMap,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
            ExploreMode.Nearby -> NearbyAmenitiesScreen(
                state, viewModel::selectNearbyTrip, viewModel::findAmenities, viewModel::saveAmenity,
            )
            ExploreMode.Search -> ExploreScreen(
                state = state,
                onQueryChange = viewModel::updateQuery,
                onSearch = viewModel::search,
                onSelectPlace = viewModel::selectPlace,
                onDismissTripPicker = viewModel::dismissTripPicker,
                onSaveToTrip = viewModel::saveToTrip,
            )
        }
    }
}

@Composable
private fun ExploreScreen(
    state: ExploreUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelectPlace: (PlaceSearchResult) -> Unit,
    onDismissTripPicker: () -> Unit,
    onSaveToTrip: (UUID) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val submitSearch: () -> Unit = {
        if (state.canSearch) {
            focusManager.clearFocus()
            onSearch()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.explore_search_label)) },
                    placeholder = { Text(stringResource(R.string.explore_search_example)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submitSearch() }),
                )
                PrimaryActionButton(R.string.explore_search_action, onClick = submitSearch, enabled = state.canSearch)
            }
        }

        val message = when (state.searchStatus) {
            ExploreSearchStatus.Idle -> null
            ExploreSearchStatus.Searching -> R.string.explore_search_loading
            ExploreSearchStatus.Results -> R.string.explore_search_empty.takeIf { state.results.isEmpty() }
            ExploreSearchStatus.Unavailable -> R.string.explore_search_unavailable
            ExploreSearchStatus.Failed -> R.string.explore_search_failed
        }
        if (message != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.searchStatus == ExploreSearchStatus.Searching) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    ExploreNotice(stringResource(message))
                }
            }
        }
        state.savedToTrip?.let { tripName ->
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ExploreNotice(
                        stringResource(R.string.explore_saved_to_trip, tripName),
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
        items(state.results) { place ->
            PlaceResultCard(place.name, place.address, onAddToTrip = { onSelectPlace(place) })
        }
    }

    state.selectedPlace?.let { place ->
        TripPickerDialog(place, state, onDismissTripPicker, onSaveToTrip)
    }
}

@Composable
internal fun PlaceResultCard(
    name: String,
    detail: String?,
    enabled: Boolean = true,
    onAddToTrip: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            detail?.let { address ->
                Text(
                    address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val actionLabel = stringResource(R.string.explore_add_named_place, name)
            OutlinedButton(
                onClick = onAddToTrip,
                enabled = enabled,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.semantics { contentDescription = actionLabel },
            ) {
                Text(stringResource(R.string.explore_add_to_trip))
            }
        }
    }
}

@Composable
private fun TripPickerDialog(
    place: PlaceSearchResult,
    state: ExploreUiState,
    onDismiss: () -> Unit,
    onSaveToTrip: (UUID) -> Unit,
) {
    val saving = state.saveStatus == ExploreSaveStatus.Saving
    val activeTrips = state.activeTrips
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.explore_add_to_trip)) },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item { Text(place.address ?: place.name) }
                when {
                    state.tripsUnavailable -> item { ExploreNotice(stringResource(R.string.explore_trips_unavailable)) }
                    activeTrips == null -> item { ExploreNotice(stringResource(R.string.explore_trips_loading)) }
                    activeTrips.isEmpty() -> item { ExploreNotice(stringResource(R.string.explore_no_active_trips)) }
                    else -> items(activeTrips, key = { it.id.toString() }) { trip ->
                        OutlinedButton(
                            onClick = { onSaveToTrip(trip.id) },
                            enabled = !saving,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(trip.name)
                        }
                    }
                }
                if (saving || state.saveStatus == ExploreSaveStatus.Failed) {
                    item {
                        val message = if (saving) R.string.explore_saving else R.string.explore_save_failed
                        ExploreNotice(stringResource(message))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
internal fun ExploreNotice(message: String, modifier: Modifier = Modifier) {
    Text(
        message,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
    )
}
