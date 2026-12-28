package com.shruti.wanderstow.ui.trips.overview.offline

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.offline.data.PreparedPlaces
import com.shruti.wanderstow.ui.places.OpenStreetMapAttribution
import com.shruti.wanderstow.ui.places.label

@Composable
internal fun DownloadedPlacesSection(places: PreparedPlaces) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { expanded = !expanded }, shape = MaterialTheme.shapes.small) {
        Text(stringResource(if (expanded) R.string.trip_pack_hide_places else R.string.trip_pack_show_places))
    }
    if (!expanded) return

    Text(stringResource(R.string.trip_pack_places_destination, places.destination))
    if (places.amenities.isEmpty()) {
        Text(stringResource(R.string.trip_pack_places_empty), style = MaterialTheme.typography.bodyMedium)
    }
    places.amenities.forEach { amenity ->
        val type = stringResource(amenity.type.label)
        Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(amenity.name ?: type, style = MaterialTheme.typography.titleSmall)
            if (amenity.name != null) Text(type, style = MaterialTheme.typography.bodySmall)
            Text(
                stringResource(R.string.trip_pack_place_coordinates, amenity.latitude, amenity.longitude),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    OpenStreetMapAttribution()
}
