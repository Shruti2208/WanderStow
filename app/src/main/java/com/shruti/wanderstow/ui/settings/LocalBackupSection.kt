package com.shruti.wanderstow.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import java.time.LocalDate

@Composable
internal fun LocalBackupSection(viewModel: LocalBackupViewModel = hiltViewModel()) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    var selectedBackup by rememberSaveable { mutableStateOf<Uri?>(null) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) {
        it?.let(viewModel::export)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        selectedBackup = it
    }

    Text(
        stringResource(R.string.settings_backup_title),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() }.padding(top = 8.dp),
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_backup_description), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.settings_backup_exclusions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { create.launch("WanderStow-${LocalDate.now()}.zip") },
                enabled = !status.isWorking,
            ) { Text(stringResource(R.string.settings_backup_create)) }
            OutlinedButton(
                onClick = { open.launch(arrayOf("application/zip", "application/octet-stream")) },
                enabled = !status.isWorking,
            ) { Text(stringResource(R.string.settings_backup_restore)) }
            val result = when (status) {
                LocalBackupStatus.Exported -> R.string.settings_backup_exported
                LocalBackupStatus.Restored -> R.string.settings_backup_restored
                LocalBackupStatus.ExportFailed -> R.string.settings_backup_export_failed
                LocalBackupStatus.RestoreFailed -> R.string.settings_backup_restore_failed
                LocalBackupStatus.UnsupportedVersion -> R.string.settings_backup_version
                LocalBackupStatus.Recording -> R.string.settings_backup_recording
                else -> null
            }
            if (result != null) {
                Text(
                    stringResource(result),
                    color = when (status) {
                        LocalBackupStatus.Exported, LocalBackupStatus.Restored -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }

    selectedBackup?.let { uri ->
        AlertDialog(
            onDismissRequest = { selectedBackup = null },
            title = { Text(stringResource(R.string.settings_backup_confirm_title)) },
            text = { Text(stringResource(R.string.settings_backup_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    selectedBackup = null
                    viewModel.restore(uri)
                }) { Text(stringResource(R.string.settings_backup_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { selectedBackup = null }) {
                    Text(stringResource(R.string.create_trip_cancel))
                }
            },
        )
    }
    if (status.isWorking) {
        AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = {
                Text(
                    stringResource(
                        if (status == LocalBackupStatus.Exporting) R.string.settings_backup_exporting
                        else R.string.settings_backup_restoring,
                    ),
                )
            },
            text = { LinearProgressIndicator(Modifier.fillMaxWidth()) },
            confirmButton = {},
        )
    }
}
