package com.shruti.wanderstow.ui.trips.reminder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date

@Composable
internal fun TripReminderSection(
    trip: Trip,
    viewModel: TripReminderViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var notificationsBlocked by rememberSaveable { mutableStateOf(false) }
    var pendingAtMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val at = pendingAtMillis?.let(Instant::ofEpochMilli)
        pendingAtMillis = null
        notificationsBlocked = !granted || !viewModel.canPostNotifications()
        if (!notificationsBlocked && at != null) viewModel.schedule(at)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.trip_reminder_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            val scheduledAt = state.scheduledAt
            if (scheduledAt != null) {
                val date = scheduledAt.atZone(ZoneId.systemDefault()).toLocalDate().format(
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(LocalConfiguration.current.locales[0]),
                )
                val time = DateFormat.getTimeFormat(context).format(Date.from(scheduledAt))
                Text(stringResource(R.string.trip_reminder_scheduled, date, time))
            }
            if (!state.isLoading && !state.loadFailed) {
                val enabled = !state.isUpdating && pendingAtMillis == null
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryActionButton(
                        if (scheduledAt == null) R.string.trip_reminder_set else R.string.trip_reminder_change,
                        onClick = { showEditor = true },
                        enabled = enabled,
                    )
                    if (scheduledAt != null) {
                        TextButton(onClick = viewModel::cancel, enabled = enabled) {
                            Text(stringResource(R.string.trip_reminder_remove))
                        }
                    }
                }
            }

            val error = when {
                state.loadFailed -> R.string.trip_reminder_load_failed
                state.updateFailed -> R.string.trip_reminder_update_failed
                notificationsBlocked -> R.string.trip_reminder_notifications_off
                else -> null
            }
            if (error != null) {
                Text(
                    stringResource(error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (notificationsBlocked) {
                TextButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                }) {
                    Text(stringResource(R.string.trip_reminder_notification_settings))
                }
            }
        }
    }

    if (showEditor) {
        TripReminderEditor(
            tripStart = trip.startDate,
            scheduledAt = state.scheduledAt,
            onDismiss = { showEditor = false },
            onSave = { at ->
                showEditor = false
                notificationsBlocked = false
                when {
                    Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED -> {
                        pendingAtMillis = at.toEpochMilli()
                        requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    viewModel.canPostNotifications() -> viewModel.schedule(at)
                    else -> notificationsBlocked = true
                }
            },
        )
    }
}
