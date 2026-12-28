package com.shruti.wanderstow.ui.explore.offline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.GrasmereRegion
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.ui.components.PageHeader
import com.shruti.wanderstow.ui.explore.ExploreNotice
import com.shruti.wanderstow.ui.explore.map.ExploreMap
import com.shruti.wanderstow.ui.explore.map.ExploreMapPlacesUiState
import com.shruti.wanderstow.ui.places.SavedPlaceMapDialog
import com.shruti.wanderstow.ui.places.SavedPlacesUiState
import com.shruti.wanderstow.ui.places.SavedPlacesViewModel

@Composable
internal fun OfflineTripMapRoute(
    onBack: () -> Unit,
    mapViewModel: OfflineMapViewModel = hiltViewModel(),
    placesViewModel: SavedPlacesViewModel = hiltViewModel(),
) {
    val status by mapViewModel.status.collectAsStateWithLifecycle()
    val placesState by placesViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(mapViewModel) { mapViewModel.load() }

    var selectedPlaceId by rememberSaveable { mutableStateOf<String?>(null) }
    val visiblePlaces = remember(placesState) {
        (placesState as? SavedPlacesUiState.Content)?.places.orEmpty().filter { place ->
            GrasmereRegion.contains(place.latitude, place.longitude)
        }
    }

    Column(Modifier.fillMaxSize()) {
        PageHeader(R.string.explore_offline_title, onBack, R.string.trip_back_to_overview)
        if (status == OfflineMapStatus.Ready) {
            val notice = when (placesState) {
                SavedPlacesUiState.Loading -> R.string.saved_places_loading
                SavedPlacesUiState.Unavailable -> R.string.saved_places_unavailable
                is SavedPlacesUiState.Content -> R.string.explore_map_region_empty.takeIf { visiblePlaces.isEmpty() }
            }
            notice?.let { ExploreNotice(stringResource(it), modifier = Modifier.padding(20.dp)) }
            ExploreMap(
                places = ExploreMapPlacesUiState(),
                visiblePlaces = visiblePlaces,
                useSavedRegion = true,
                onSelectPlace = { selectedPlaceId = it },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        } else {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OfflineMapMessage(status)
            }
        }
    }

    if (status == OfflineMapStatus.Ready) {
        visiblePlaces.firstOrNull { it.id.toString() == selectedPlaceId }?.let { place ->
            SavedPlaceMapDialog(place, onDismiss = { selectedPlaceId = null })
        }
    }
}
