package com.shruti.wanderstow.ui.explore.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapStatus

@Composable
internal fun ExploreOfflineMapBanner(
    status: OfflineMapStatus,
    useSavedRegion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ready = status == OfflineMapStatus.Ready
    val title = when {
        useSavedRegion -> R.string.explore_offline_show_all
        ready -> R.string.explore_offline_region_saved
        else -> R.string.explore_offline_map
    }
    val detail = if (useSavedRegion) R.string.explore_offline_region_viewing else when (status) {
        OfflineMapStatus.Checking -> R.string.explore_offline_checking
        OfflineMapStatus.NotSaved -> R.string.explore_offline_region_available
        OfflineMapStatus.Starting, OfflineMapStatus.Downloading -> R.string.trip_map_status_downloading
        OfflineMapStatus.Paused -> R.string.trip_map_status_paused
        OfflineMapStatus.Ready -> R.string.explore_offline_region_downloaded
        OfflineMapStatus.Failed -> R.string.trip_map_status_unavailable
        OfflineMapStatus.LimitReached -> R.string.trip_map_status_limit
    }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = if (ready) colors.secondaryContainer else colors.surfaceContainerHigh,
        contentColor = if (ready) colors.onSecondaryContainer else colors.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(if (useSavedRegion) R.drawable.ic_nav_explore else R.drawable.ic_map_download),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(detail), style = MaterialTheme.typography.bodySmall)
            }
            if (ready && !useSavedRegion) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.primary, contentColor = colors.onPrimary) {
                    Icon(
                        painterResource(R.drawable.ic_map_ready),
                        contentDescription = null,
                        modifier = Modifier.padding(4.dp).size(14.dp),
                    )
                }
            } else {
                Icon(painterResource(R.drawable.ic_trip_open), contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}
