package com.shruti.wanderstow.ui.trips.overview

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.ui.explore.OfflineMapAction
import com.shruti.wanderstow.ui.explore.OfflineMapMessage

@Composable
internal fun TripOfflineMapReadiness(
    status: OfflineMapStatus,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onOpen: () -> Unit,
) {
    Text(
        stringResource(R.string.explore_offline_title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.semantics { heading() },
    )
    OfflineMapMessage(status)
    OfflineMapAction(
        status, onDownload, onPause, onOpen,
        downloadLabel = R.string.trip_download_offline_map,
        openLabel = R.string.trip_open_offline_map,
    )
}
