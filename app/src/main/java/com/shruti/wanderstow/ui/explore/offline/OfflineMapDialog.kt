package com.shruti.wanderstow.ui.explore.offline

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import com.shruti.wanderstow.ui.explore.ExploreNotice

@Composable
internal fun OfflineMapDialog(
    status: OfflineMapStatus,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.explore_offline_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OfflineMapMessage(status)
            }
        },
        confirmButton = {
            OfflineMapAction(status, onDownload, onPause, onOpen)
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.explore_offline_close)) }
        },
    )
}

@Composable
internal fun OfflineMapMessage(status: OfflineMapStatus) {
    val message = when (status) {
        OfflineMapStatus.Checking -> R.string.explore_offline_checking
        OfflineMapStatus.NotSaved -> R.string.explore_offline_not_saved
        OfflineMapStatus.Starting, OfflineMapStatus.Downloading -> R.string.explore_offline_downloading
        OfflineMapStatus.Paused -> R.string.explore_offline_paused
        OfflineMapStatus.Ready -> R.string.explore_offline_ready
        OfflineMapStatus.Failed -> R.string.explore_offline_failed
        OfflineMapStatus.LimitReached -> R.string.explore_offline_limit
    }
    ExploreNotice(stringResource(message))
    if (status == OfflineMapStatus.Starting || status == OfflineMapStatus.Downloading) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
internal fun OfflineMapAction(
    status: OfflineMapStatus,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onOpen: () -> Unit,
    @StringRes downloadLabel: Int = R.string.explore_offline_download,
    @StringRes openLabel: Int = R.string.explore_offline_open,
) {
    when (status) {
        OfflineMapStatus.NotSaved -> PrimaryActionButton(downloadLabel, onDownload)
        OfflineMapStatus.Downloading -> PrimaryActionButton(R.string.explore_offline_pause, onPause)
        OfflineMapStatus.Paused -> PrimaryActionButton(R.string.explore_offline_resume, onDownload)
        OfflineMapStatus.Ready -> PrimaryActionButton(openLabel, onOpen)
        OfflineMapStatus.Failed -> PrimaryActionButton(R.string.explore_map_retry, onDownload)
        else -> Unit
    }
}
