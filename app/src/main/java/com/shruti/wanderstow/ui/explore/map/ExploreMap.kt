package com.shruti.wanderstow.ui.explore.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.maps.TripMapRegion
import com.shruti.wanderstow.places.SavedPlace
import java.util.UUID

@Composable
internal fun ExploreMap(
    places: ExploreMapPlacesUiState,
    visiblePlaces: List<SavedPlace>,
    region: TripMapRegion?,
    onSelectPlace: (String) -> Unit,
    modifier: Modifier = Modifier,
    cameraRegion: TripMapRegion? = region,
) {
    val hitPadding = with(LocalDensity.current) { 12.dp.toPx() }
    val viewportPadding = with(LocalDensity.current) { 48.dp.roundToPx() }
    TripAreaMap(
        region = region,
        initialCamera = cameraRegion?.let(::tripMapCamera) ?: worldMapCamera,
        onMapClick = { map, position ->
            val placeId = map.savedPlaceAt(position, hitPadding)
            if (placeId != null) onSelectPlace(placeId)
            placeId != null
        },
        modifier = modifier,
    ) { map ->
        var framedTripId by remember(map) { mutableStateOf<UUID?>(null) }
        LaunchedEffect(map, visiblePlaces) {
            map.updateSavedPlaceMarkers(visiblePlaces)
        }
        LaunchedEffect(map, places) {
            if (region == null && places.tripId != framedTripId && !places.isLoading) {
                framedTripId = places.tripId
                map.frameSavedPlaces(places.places, viewportPadding)
            }
        }
    }
}
