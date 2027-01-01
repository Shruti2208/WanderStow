package com.shruti.wanderstow.ui.trips.readiness

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapStatus

@Composable
internal fun TripOfflineReadinessSummary(
    readiness: TripOfflineReadinessUiState?,
    mapStatus: OfflineMapStatus,
    modifier: Modifier = Modifier,
) {
    val ready = readiness?.isReady(mapStatus) == true
    val title = when {
        ready -> R.string.trip_summary_ready
        readiness == null || mapStatus == OfflineMapStatus.Checking -> R.string.trip_summary_checking
        else -> R.string.trip_summary_incomplete
    }
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (ready) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (ready) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            if (readiness != null) {
                ReadinessDetail(
                    stringResource(
                        R.string.trip_summary_components,
                        stringResource(readiness.weather.label),
                        stringResource(readiness.places.label),
                    ),
                )
            }
            ReadinessDetail(stringResource(R.string.trip_summary_map, stringResource(mapStatus.readinessLabel)))
            if (readiness != null && mapStatus == OfflineMapStatus.Ready) TripMapCoverageDetails(readiness)
        }
    }
}

@Composable
private fun ReadinessDetail(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall)
}

internal val OfflineMapStatus.readinessLabel: Int
    @StringRes get() = when (this) {
        OfflineMapStatus.Checking -> R.string.trip_map_status_checking
        OfflineMapStatus.NotSaved -> R.string.trip_status_not_saved
        OfflineMapStatus.Starting, OfflineMapStatus.Downloading -> R.string.trip_map_status_downloading
        OfflineMapStatus.Paused -> R.string.trip_map_status_paused
        OfflineMapStatus.Ready -> R.string.trip_status_ready
        OfflineMapStatus.Failed -> R.string.trip_map_status_unavailable
        OfflineMapStatus.LimitReached -> R.string.trip_map_status_limit
    }

@Composable
internal fun TripMapCoverageDetails(readiness: TripOfflineReadinessUiState) {
    when (readiness.destinationCoverage) {
        MapCoverage.Outside -> ReadinessDetail(stringResource(R.string.trip_summary_destination_outside))
        MapCoverage.Unknown -> ReadinessDetail(stringResource(R.string.trip_summary_destination_unknown))
        MapCoverage.Inside -> Unit
    }
    val count = readiness.savedPlacesOutsideMap
    when {
        count == null -> ReadinessDetail(stringResource(R.string.trip_summary_places_unknown))
        count > 0 -> ReadinessDetail(pluralStringResource(R.plurals.trip_summary_places_outside, count, count))
    }
}
