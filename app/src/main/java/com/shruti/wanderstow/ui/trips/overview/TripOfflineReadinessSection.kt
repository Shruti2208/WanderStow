package com.shruti.wanderstow.ui.trips.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.offline.data.PreparedPlaces
import com.shruti.wanderstow.ui.trips.Readiness
import com.shruti.wanderstow.ui.trips.ReadinessLabel
import com.shruti.wanderstow.ui.trips.TripOfflineReadinessUiState

@Composable
internal fun TripOfflineReadinessSection(
    state: TripOfflineReadinessUiState,
    places: PreparedPlaces?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.trip_offline_readiness),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            ReadinessRow(stringResource(R.string.trip_weather), state.weather)
            ReadinessRow(stringResource(R.string.trip_places), state.places)
            if (places != null) DownloadedPlacesSection(places)
        }
    }
}

@Composable
private fun ReadinessRow(title: String, readiness: Readiness) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
        },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        ReadinessLabel(readiness, modifier = Modifier.weight(0.6f, fill = false))
    }
}
