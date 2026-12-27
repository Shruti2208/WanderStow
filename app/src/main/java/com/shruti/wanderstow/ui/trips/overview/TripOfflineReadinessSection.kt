package com.shruti.wanderstow.ui.trips.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.shruti.wanderstow.offline.TripPreparationState
import com.shruti.wanderstow.offline.TripPreparationStatus
import com.shruti.wanderstow.offline.data.PreparedPlaces
import com.shruti.wanderstow.ui.trips.Readiness
import com.shruti.wanderstow.ui.trips.ReadinessLabel
import com.shruti.wanderstow.ui.trips.TripOfflineReadinessUiState

@Composable
internal fun TripOfflineReadinessSection(
    state: TripOfflineReadinessUiState,
    preparation: TripPreparationState,
    places: PreparedPlaces?,
    weatherRefreshing: Boolean,
    onPrepareTrip: () -> Unit,
    onCancelPreparation: () -> Unit,
    offlineMap: @Composable () -> Unit,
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
            TripPreparationProgress(preparation)
            if (preparation.isRunning) {
                OutlinedButton(
                    onClick = onCancelPreparation,
                    shape = MaterialTheme.shapes.small,
                    enabled = preparation.status != TripPreparationStatus.Cancelling,
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            } else {
                Button(
                    onClick = onPrepareTrip,
                    enabled = !weatherRefreshing,
                    shape = MaterialTheme.shapes.small,
                ) {
                    val label = when {
                        preparation.status == TripPreparationStatus.Interrupted -> R.string.trip_pack_resume
                        preparation.canRetry -> R.string.trip_pack_retry
                        else -> R.string.trip_pack_prepare
                    }
                    Text(stringResource(label))
                }
            }
            offlineMap()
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

@Composable
private fun TripPreparationProgress(state: TripPreparationState) {
    val message = when (state.status) {
        TripPreparationStatus.Idle -> return
        TripPreparationStatus.DownloadingWeather -> R.string.trip_pack_weather_progress
        TripPreparationStatus.DownloadingPlaces -> R.string.trip_pack_places_progress
        TripPreparationStatus.Cancelling -> R.string.trip_pack_cancelling
        TripPreparationStatus.Cancelled -> R.string.trip_pack_cancelled
        TripPreparationStatus.Interrupted -> R.string.trip_pack_interrupted
        TripPreparationStatus.Complete -> when {
            state.weatherDownloaded && state.placesDownloaded -> R.string.trip_pack_complete
            state.weatherDownloaded -> R.string.trip_pack_places_failed
            state.placesDownloaded -> R.string.trip_pack_weather_failed
            else -> R.string.trip_pack_failed
        }
    }
    Text(
        stringResource(message),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
    )
    if (state.isRunning && state.status != TripPreparationStatus.Cancelling) {
        val progress = if (state.status == TripPreparationStatus.DownloadingWeather) 0f else 0.5f
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
    }
}
