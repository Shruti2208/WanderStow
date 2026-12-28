package com.shruti.wanderstow.ui.trips.overview.offline

import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.shruti.wanderstow.R
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.maps.GrasmereRegion
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.offline.TripPreparationState
import com.shruti.wanderstow.offline.TripPreparationStatus
import com.shruti.wanderstow.ui.explore.offline.OfflineMapMessage

@Composable
internal fun TripDownloadAction(
    preparation: TripPreparationState,
    mapStatus: OfflineMapStatus,
    usesGrasmereMap: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
) {
    if (preparation.isRunning) {
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = onCancel,
            enabled = preparation.status != TripPreparationStatus.Cancelling,
            shape = MaterialTheme.shapes.small,
        ) {
            Text(stringResource(android.R.string.cancel))
        }
    } else {
        val label = when {
            preparation.status == TripPreparationStatus.Interrupted ||
                (usesGrasmereMap && mapStatus == OfflineMapStatus.Paused) -> R.string.trip_pack_resume
            preparation.canRetry ||
                (usesGrasmereMap && mapStatus == OfflineMapStatus.Failed) -> R.string.trip_pack_retry
            else -> R.string.trip_pack_prepare
        }
        val mapLimit = if (usesGrasmereMap && mapStatus.canDownload) {
            stringResource(
                R.string.trip_pack_map_limit,
                Formatter.formatShortFileSize(LocalContext.current, GrasmereRegion.MAX_BYTES),
            )
        } else null
        DownloadTripButton(label, mapLimit, onDownload)
    }

    val message = when (preparation.status) {
        TripPreparationStatus.Idle -> null
        TripPreparationStatus.DownloadingWeather -> R.string.trip_pack_weather_progress
        TripPreparationStatus.DownloadingPlaces -> R.string.trip_pack_places_progress
        TripPreparationStatus.DownloadingMap -> R.string.explore_offline_downloading
        TripPreparationStatus.Cancelling -> R.string.trip_pack_cancelling
        TripPreparationStatus.Cancelled -> R.string.trip_pack_cancelled
        TripPreparationStatus.Interrupted -> R.string.trip_pack_interrupted
        TripPreparationStatus.Complete -> when {
            preparation.weatherDownloaded && preparation.placesDownloaded -> R.string.trip_pack_complete
            preparation.weatherDownloaded -> R.string.trip_pack_places_failed
            preparation.placesDownloaded -> R.string.trip_pack_weather_failed
            else -> R.string.trip_pack_failed
        }
    }
    if (message != null) {
        Text(
            stringResource(message),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    if (preparation.isRunning && preparation.status != TripPreparationStatus.Cancelling) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
    if (!preparation.isRunning && usesGrasmereMap &&
        (mapStatus == OfflineMapStatus.Failed || mapStatus == OfflineMapStatus.LimitReached)
    ) {
        OfflineMapMessage(mapStatus)
    }
}

@Composable
private fun DownloadTripButton(@StringRes label: Int, mapLimit: String?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = colors.tertiary, contentColor = colors.onTertiary),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_map_download), contentDescription = null, modifier = Modifier.size(20.dp))
            Column {
                Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                if (mapLimit != null) Text(mapLimit, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
