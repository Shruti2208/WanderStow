package com.shruti.wanderstow.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.GrasmereRegion
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.ui.places.label
import java.util.UUID
import org.maplibre.android.geometry.LatLng

@Composable
internal fun ExploreMapContent(
    state: ExploreUiState,
    mapPlaces: ExploreMapPlacesUiState,
    onSelectTrip: (UUID) -> Unit,
    filter: MapPlaceFilter,
    onSelectFilter: (MapPlaceFilter) -> Unit,
    offlineMapStatus: OfflineMapStatus,
    onDownloadMap: () -> Unit,
    onPauseDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trips = state.activeTrips
    val selectedTrip = trips?.firstOrNull { it.id == mapPlaces.tripId }
    var showTrips by rememberSaveable { mutableStateOf(false) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var showOfflineMap by rememberSaveable { mutableStateOf(false) }
    var savedRegionSelected by rememberSaveable { mutableStateOf(false) }
    val useSavedRegion = savedRegionSelected && offlineMapStatus == OfflineMapStatus.Ready
    var placeId by rememberSaveable { mutableStateOf<String?>(null) }
    val visiblePlaces = remember(mapPlaces.places, filter, useSavedRegion) {
        mapPlaces.places.filter { place ->
            filter.includes(place.amenityType) &&
                (!useSavedRegion || GrasmereRegion.bounds.contains(LatLng(place.latitude, place.longitude)))
        }
    }
    val selectedPlace = visiblePlaces.firstOrNull { it.id.toString() == placeId }

    Column(modifier) {
        Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)) {
            if (!trips.isNullOrEmpty()) {
                Box {
                    OutlinedButton(
                        onClick = { showTrips = true },
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            if (selectedTrip == null) stringResource(R.string.amenity_choose_trip)
                            else stringResource(R.string.explore_map_trip, selectedTrip.name),
                        )
                    }
                    DropdownMenu(expanded = showTrips, onDismissRequest = { showTrips = false }) {
                        trips.forEach { trip ->
                            DropdownMenuItem(
                                text = { Text(trip.name) },
                                onClick = {
                                    showTrips = false
                                    placeId = null
                                    onSelectTrip(trip.id)
                                },
                            )
                        }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (selectedTrip != null) {
                    Box {
                        OutlinedButton(
                            onClick = { showFilters = true },
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(stringResource(R.string.explore_map_filter, stringResource(filter.label)))
                        }
                        DropdownMenu(expanded = showFilters, onDismissRequest = { showFilters = false }) {
                            MapPlaceFilter.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(option.label)) },
                                    onClick = {
                                        showFilters = false
                                        placeId = null
                                        onSelectFilter(option)
                                    },
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (useSavedRegion) {
                            savedRegionSelected = false
                            placeId = null
                        } else {
                            showOfflineMap = true
                        }
                    },
                    shape = MaterialTheme.shapes.small,
                ) {
                    val label = if (useSavedRegion) R.string.explore_offline_show_all else R.string.explore_offline_map
                    Text(stringResource(label))
                }
            }
            val message = when {
                state.tripsUnavailable -> R.string.explore_trips_unavailable
                trips == null -> R.string.explore_trips_loading
                trips.isEmpty() -> R.string.amenity_no_active_trips
                mapPlaces.isLoading -> R.string.saved_places_loading
                mapPlaces.unavailable -> R.string.saved_places_unavailable
                selectedTrip != null && mapPlaces.places.isEmpty() -> R.string.saved_places_empty
                useSavedRegion && selectedTrip != null && visiblePlaces.isEmpty() -> R.string.explore_map_region_empty
                selectedTrip != null && visiblePlaces.isEmpty() -> R.string.explore_map_filter_empty
                else -> null
            }
            message?.let { ExploreNotice(stringResource(it)) }
        }
        ExploreMap(
            places = mapPlaces,
            visiblePlaces = visiblePlaces,
            useSavedRegion = useSavedRegion,
            onSelectPlace = { placeId = it },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }

    if (showOfflineMap) {
        OfflineMapDialog(
            status = offlineMapStatus,
            onDownload = onDownloadMap,
            onPause = onPauseDownload,
            onOpen = {
                placeId = null
                savedRegionSelected = true
                showOfflineMap = false
            },
            onDismiss = { showOfflineMap = false },
        )
    }

    selectedPlace?.let { MapPlaceDetails(it, onDismiss = { placeId = null }) }
}

@Composable
private fun MapPlaceDetails(place: SavedPlace, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(place.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                place.amenityType?.let { Text(stringResource(it.label)) }
                Text(stringResource(R.string.saved_place_latitude, place.latitude))
                Text(stringResource(R.string.saved_place_longitude, place.longitude))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) }
        },
    )
}
