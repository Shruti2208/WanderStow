package com.shruti.wanderstow.ui.explore.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.TripMapRegion
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.ui.explore.ExploreNotice
import com.shruti.wanderstow.ui.explore.ExploreUiState
import com.shruti.wanderstow.ui.explore.MapPlaceFilter
import com.shruti.wanderstow.ui.explore.offline.OfflineMapDialog
import com.shruti.wanderstow.ui.places.SavedPlaceMapDialog
import java.util.UUID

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
    mapRegion: TripMapRegion? = null,
) {
    val trips = state.activeTrips
    val selectedTrip = trips?.firstOrNull { it.id == mapPlaces.tripId }
    var showTrips by rememberSaveable { mutableStateOf(false) }
    var showOfflineMap by rememberSaveable { mutableStateOf(false) }
    var savedRegionSelected by rememberSaveable { mutableStateOf(false) }
    val region = mapRegion.takeIf { savedRegionSelected && offlineMapStatus == OfflineMapStatus.Ready }
    val useSavedRegion = savedRegionSelected && offlineMapStatus == OfflineMapStatus.Ready
    var placeId by rememberSaveable { mutableStateOf<String?>(null) }
    val visiblePlaces = remember(mapPlaces.places, filter, region) {
        mapPlaces.places.filter { place ->
            filter.includes(place.amenityType) &&
                (region == null || region.contains(place.latitude, place.longitude))
        }
    }
    val selectedPlace = visiblePlaces.firstOrNull { it.id.toString() == placeId }
    var detailsPlaceId by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = selectedPlace != null && !showOfflineMap && detailsPlaceId != placeId) {
        placeId = null
        detailsPlaceId = null
    }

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
            MapFilterChips(
                filter = filter,
                enabled = selectedTrip != null,
                onSelect = { option ->
                    if (option != filter) {
                        placeId = null
                        detailsPlaceId = null
                        onSelectFilter(option)
                    }
                },
            )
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
            if (selectedTrip != null) ExploreOfflineMapBanner(
                status = offlineMapStatus,
                useSavedRegion = useSavedRegion,
                modifier = Modifier.padding(top = 8.dp),
                onClick = {
                    if (useSavedRegion) {
                        savedRegionSelected = false
                        placeId = null
                    } else {
                        showOfflineMap = true
                    }
                },
            )
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val maxCardHeight = maxHeight * 0.6f
            Column(Modifier.fillMaxSize()) {
                ExploreMap(
                    places = mapPlaces,
                    visiblePlaces = visiblePlaces,
                    region = region,
                    cameraRegion = mapRegion,
                    onSelectPlace = {
                        detailsPlaceId = null
                        placeId = it
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                if (selectedPlace != null) {
                    ExploreSelectedPlaceCard(
                        place = selectedPlace,
                        mapStatus = offlineMapStatus,
                        region = mapRegion,
                        onOpenMaps = { detailsPlaceId = placeId },
                        onDismiss = {
                            detailsPlaceId = null
                            placeId = null
                        },
                        modifier = Modifier.heightIn(max = maxCardHeight),
                    )
                }
            }
        }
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

    if (selectedPlace != null && detailsPlaceId == placeId) {
        SavedPlaceMapDialog(selectedPlace, onDismiss = { detailsPlaceId = null })
    }
}

@Composable
private fun MapFilterChips(
    filter: MapPlaceFilter,
    enabled: Boolean,
    onSelect: (MapPlaceFilter) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MapPlaceFilter.entries.filterNot { it == MapPlaceFilter.Other }.forEach { option ->
            val icon = option.icon
            FilterChip(
                selected = option == filter,
                onClick = { onSelect(option) },
                enabled = enabled,
                label = {
                    Text(stringResource(option.label), style = MaterialTheme.typography.labelMedium)
                },
                leadingIcon = icon?.let { drawable ->
                    {
                        Icon(
                            painterResource(drawable),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                shape = MaterialTheme.shapes.extraLarge,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.primary,
                    selectedLabelColor = colors.onPrimary,
                    selectedLeadingIconColor = colors.onPrimary,
                ),
            )
        }
    }
}
