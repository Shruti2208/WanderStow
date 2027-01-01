package com.shruti.wanderstow.ui.places

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.ui.components.PageHeader
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import java.util.UUID

@Composable
internal fun SavedPlacesRoute(
    onBack: () -> Unit,
    onAddPlace: () -> Unit,
    onEditPlace: (UUID) -> Unit,
    @StringRes backLabel: Int = R.string.trip_back_to_trips,
    viewModel: SavedPlacesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SavedPlacesScreen(state, onBack, onAddPlace, onEditPlace, backLabel)
}

@Composable
internal fun SavedPlacesScreen(
    state: SavedPlacesUiState,
    onBack: () -> Unit,
    onAddPlace: () -> Unit,
    onEditPlace: (UUID) -> Unit,
    @StringRes backLabel: Int = R.string.trip_back_to_trips,
) {
    var mapPlaceId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PageHeader(R.string.saved_places_title, onBack, backLabel) {
            if (state is SavedPlacesUiState.Content) {
                PrimaryActionButton(R.string.saved_place_add, onClick = onAddPlace)
            }
        }

        when (state) {
            SavedPlacesUiState.Loading -> SavedPlacesNotice(R.string.saved_places_loading)
            SavedPlacesUiState.Unavailable -> SavedPlacesNotice(R.string.saved_places_unavailable)
            is SavedPlacesUiState.Content -> {
                if (state.places.isEmpty()) {
                    SavedPlacesNotice(R.string.saved_places_empty)
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (state.places.any { it.amenityType != null }) item { OpenStreetMapAttribution() }
                        items(state.places, key = { it.id.toString() }) { place ->
                            SavedPlaceRow(
                                place,
                                onEdit = { onEditPlace(place.id) },
                                onOpenMaps = { mapPlaceId = place.id.toString() },
                            )
                        }
                    }
                }
            }
        }
    }
    (state as? SavedPlacesUiState.Content)?.places?.firstOrNull { it.id.toString() == mapPlaceId }?.let { place ->
        SavedPlaceMapDialog(place, onDismiss = { mapPlaceId = null })
    }
}

@Composable
private fun SavedPlacesNotice(@StringRes message: Int) {
    Text(
        text = stringResource(message),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .padding(24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun SavedPlaceRow(place: SavedPlace, onEdit: () -> Unit, onOpenMaps: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var directionsFailed by rememberSaveable(place.latitude, place.longitude) { mutableStateOf(false) }
    Surface(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(place.name, style = MaterialTheme.typography.titleMedium)
            place.amenityType?.let { Text(stringResource(it.label), style = MaterialTheme.typography.bodySmall) }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.saved_place_latitude, place.latitude),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.saved_place_longitude, place.longitude),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val directionsAction = stringResource(R.string.saved_place_get_named_directions, place.name)
                TextButton(
                    onClick = { directionsFailed = !ExternalPlaceMap.GoogleDirections.open(place, context) },
                    modifier = Modifier.semantics { contentDescription = directionsAction },
                ) {
                    Text(stringResource(R.string.saved_place_get_directions))
                }
                val mapsAction = stringResource(R.string.saved_place_open_named_maps, place.name)
                TextButton(
                    onClick = onOpenMaps,
                    modifier = Modifier.semantics { contentDescription = mapsAction },
                ) {
                    Text(stringResource(R.string.saved_place_open_maps))
                }
            }
            SavedPlaceOfflineDirectionsNote()
            if (directionsFailed) {
                Text(
                    stringResource(R.string.saved_place_open_maps_failed),
                    color = colors.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@Preview(name = "Saved places", widthDp = 360, heightDp = 720)
@Preview(
    name = "Saved places · Dark · Large text",
    widthDp = 320,
    heightDp = 720,
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun SavedPlacesPreview() {
    val tripId = UUID(0, 1)
    val places = listOf(
        SavedPlace(UUID(0, 2), tripId, "Grasmere", latitude = 54.46051, longitude = -3.02217),
        SavedPlace(UUID(0, 3), tripId, "Ullswater", latitude = 54.57751, longitude = -2.89831),
    )
    WanderStowTheme {
        SavedPlacesScreen(SavedPlacesUiState.Content(places), onBack = {}, onAddPlace = {}, onEditPlace = {})
    }
}
