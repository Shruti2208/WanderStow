package com.shruti.wanderstow.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.amenity.AmenityType
import com.shruti.wanderstow.places.amenity.NearbyAmenity
import com.shruti.wanderstow.ui.places.OpenStreetMapAttribution
import com.shruti.wanderstow.ui.places.label
import java.util.UUID

private enum class AmenityFilter(val label: Int) {
    All(R.string.amenity_filter_all),
    Campsites(R.string.amenity_filter_campsites),
    Parking(R.string.amenity_parking),
    Facilities(R.string.amenity_filter_facilities);

    fun includes(type: AmenityType): Boolean = when (this) {
        All -> true
        Campsites -> type == AmenityType.Campsite
        Parking -> type == AmenityType.Parking
        Facilities -> type != AmenityType.Campsite && type != AmenityType.Parking
    }
}

@Composable
internal fun NearbyAmenitiesScreen(
    state: ExploreUiState,
    onSelectTrip: (UUID) -> Unit,
    onFindAmenities: () -> Unit,
    onSave: (NearbyAmenity, String) -> Unit,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(AmenityFilter.All) }
    val trips = state.activeTrips
    val nearby = state.nearby
    val selectedTrip = trips?.firstOrNull { it.id == nearby.tripId }
    val saving = state.saveStatus == ExploreSaveStatus.Saving
    val searching = nearby.status == NearbyAmenitiesStatus.Searching

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (trips.isNullOrEmpty()) {
                    val message = when {
                        state.tripsUnavailable -> R.string.explore_trips_unavailable
                        trips == null -> R.string.explore_trips_loading
                        else -> R.string.amenity_no_active_trips
                    }
                    ExploreNotice(stringResource(message))
                } else {
                    OutlinedButton(onClick = { showPicker = true }, enabled = !saving) {
                        Text(selectedTrip?.name ?: stringResource(R.string.amenity_choose_trip))
                    }
                    if (selectedTrip != null) {
                        Text(
                            stringResource(R.string.amenity_near_destination, selectedTrip.destination),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(onClick = onFindAmenities, enabled = !searching && !saving) {
                            Text(stringResource(R.string.amenity_find))
                        }
                    }
                }
                if (searching) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
        if (nearby.status == NearbyAmenitiesStatus.Results) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AmenityFilter.entries.forEach { option ->
                            FilterChip(
                                selected = option == filter,
                                onClick = { filter = option },
                                label = { Text(stringResource(option.label)) },
                            )
                        }
                    }
                    OpenStreetMapAttribution()
                }
            }
        }

        val visible = nearby.results.filter { filter.includes(it.type) }
        val message = when (nearby.status) {
            NearbyAmenitiesStatus.Idle -> null
            NearbyAmenitiesStatus.Searching -> R.string.amenity_searching
            NearbyAmenitiesStatus.DestinationNotFound -> R.string.amenity_destination_not_found
            NearbyAmenitiesStatus.Failed -> R.string.amenity_search_failed
            NearbyAmenitiesStatus.Results -> R.string.amenity_empty.takeIf { visible.isEmpty() }
        }
        if (message != null) item { ExploreNotice(stringResource(message)) }
        if (state.saveStatus == ExploreSaveStatus.Failed) {
            item { ExploreNotice(stringResource(R.string.amenity_save_failed)) }
        }
        state.savedToTrip?.let { tripName ->
            item { ExploreNotice(stringResource(R.string.explore_saved_to_trip, tripName)) }
        }
        items(visible) { amenity ->
            val type = stringResource(amenity.type.label)
            val name = amenity.name ?: type
            PlaceResultCard(
                name = name,
                detail = if (amenity.name == null) {
                    stringResource(R.string.amenity_distance, amenity.distanceMeters / 1000f)
                } else {
                    stringResource(R.string.amenity_type_and_distance, type, amenity.distanceMeters / 1000f)
                },
                enabled = !saving,
                onAddToTrip = { onSave(amenity, name) },
            )
        }
    }

    if (showPicker && !trips.isNullOrEmpty()) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(stringResource(R.string.amenity_choose_trip)) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                    items(trips, key = { it.id.toString() }) { trip ->
                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onSelectTrip(trip.id)
                                filter = AmenityFilter.All
                                showPicker = false
                            },
                        ) {
                            Text(trip.name)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}
