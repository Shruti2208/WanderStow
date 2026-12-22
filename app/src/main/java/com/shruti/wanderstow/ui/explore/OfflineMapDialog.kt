package com.shruti.wanderstow.ui.explore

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

@Composable
internal fun OfflineMapDialog(
    status: OfflineMapStatus,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val message = when (status) {
        OfflineMapStatus.Checking -> R.string.explore_offline_checking
        OfflineMapStatus.NotSaved -> R.string.explore_offline_not_saved
        OfflineMapStatus.Starting, OfflineMapStatus.Downloading -> R.string.explore_offline_downloading
        OfflineMapStatus.Paused -> R.string.explore_offline_paused
        OfflineMapStatus.Ready -> R.string.explore_offline_ready
        OfflineMapStatus.Failed -> R.string.explore_offline_failed
        OfflineMapStatus.LimitReached -> R.string.explore_offline_limit
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.explore_offline_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExploreNotice(stringResource(message))
                if (status == OfflineMapStatus.Starting || status == OfflineMapStatus.Downloading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            when (status) {
                OfflineMapStatus.NotSaved -> OfflineMapAction(R.string.explore_offline_download, onDownload)
                OfflineMapStatus.Downloading -> OfflineMapAction(R.string.explore_offline_pause, onPause)
                OfflineMapStatus.Paused -> OfflineMapAction(R.string.explore_offline_resume, onDownload)
                OfflineMapStatus.Ready -> OfflineMapAction(R.string.explore_offline_open, onOpen)
                OfflineMapStatus.Failed -> OfflineMapAction(R.string.explore_map_retry, onDownload)
                else -> Unit
            }
        },
        dismissButton = { OfflineMapAction(R.string.explore_offline_close, onDismiss) },
    )
}

@Composable
private fun OfflineMapAction(label: Int, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(label)) }
}
