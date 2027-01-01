package com.shruti.wanderstow.ui.trips.overview.offline

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.ui.trips.overview.TripOverviewUiState
import com.shruti.wanderstow.ui.trips.readiness.MapCoverage
import com.shruti.wanderstow.ui.trips.readiness.Readiness
import com.shruti.wanderstow.ui.trips.readiness.ReadinessLabel
import com.shruti.wanderstow.ui.trips.readiness.TripMapCoverageDetails
import com.shruti.wanderstow.ui.trips.readiness.readinessLabel

@Composable
internal fun TripOfflineReadinessSection(state: TripOverviewUiState.Content, mapStatus: OfflineMapStatus) {
    val readiness = state.offlineReadiness
    val mapLabel = when {
        readiness.destinationCoverage == MapCoverage.Outside -> R.string.trip_map_status_outside_region
        mapStatus != OfflineMapStatus.Ready -> mapStatus.readinessLabel
        readiness.destinationCoverage == MapCoverage.Unknown || readiness.savedPlacesOutsideMap == null ->
            R.string.trip_map_status_coverage_unverified
        readiness.savedPlacesOutsideMap > 0 -> R.string.trip_map_status_partial_coverage
        else -> R.string.trip_status_ready
    }
    val mapReadiness = when (mapLabel) {
        R.string.trip_status_ready -> Readiness.Ready
        R.string.trip_map_status_coverage_unverified, R.string.trip_map_status_partial_coverage,
        R.string.trip_map_status_downloading, R.string.trip_map_status_paused -> Readiness.Partial
        else -> Readiness.NotSaved
    }
    val checklistLabel = when {
        state.packing.isEmpty() -> R.string.trip_checklist_not_created
        state.packedCount == state.packing.size -> R.string.trip_checklist_packed
        state.packedCount == 0 -> R.string.trip_checklist_not_packed
        else -> R.string.trip_checklist_in_progress
    }
    val checklistReadiness = when (checklistLabel) {
        R.string.trip_checklist_packed -> Readiness.Ready
        R.string.trip_checklist_in_progress -> Readiness.Partial
        else -> Readiness.NotSaved
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(
            text = stringResource(R.string.trip_offline_readiness),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp).semantics { heading() },
        )
        ReadinessRow(R.drawable.ic_trip_map, R.string.trip_maps, R.string.trip_map_readiness_detail, mapReadiness, mapLabel)
        if (readiness.destinationCoverage != MapCoverage.Inside || readiness.savedPlacesOutsideMap != 0) {
            Column(
                modifier = Modifier.padding(start = 30.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (mapStatus == OfflineMapStatus.Ready) TripMapCoverageDetails(readiness)
            }
        }
        ReadinessRow(R.drawable.ic_field_distance, R.string.trip_places, R.string.trip_places_readiness_detail, readiness.places)
        ReadinessRow(R.drawable.ic_trip_weather, R.string.trip_weather, R.string.trip_weather_readiness_detail, readiness.weather)
        ReadinessRow(
            R.drawable.ic_trip_checklist, R.string.trip_checklist, R.string.trip_checklist_detail,
            checklistReadiness, checklistLabel,
        )
        HorizontalDivider()
        state.downloadedPlaces?.let { places ->
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DownloadedPlacesSection(places)
            }
        }
    }
}

@Composable
private fun ReadinessRow(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    @StringRes detail: Int,
    readiness: Readiness,
    @StringRes label: Int = readiness.label,
) {
    val colors = MaterialTheme.colorScheme
    HorizontalDivider()
    Row(
        modifier = Modifier.fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp),
            tint = colors.primary,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(detail), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Box(Modifier.weight(0.65f), contentAlignment = Alignment.CenterEnd) {
            ReadinessLabel(readiness, label = label, showReadyIcon = true)
        }
    }
}
