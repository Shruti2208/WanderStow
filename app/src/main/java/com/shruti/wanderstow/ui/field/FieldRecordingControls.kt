package com.shruti.wanderstow.ui.field

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.journey.GpsStatus
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import com.shruti.wanderstow.ui.field.route.distanceMeters
import com.shruti.wanderstow.ui.theme.CampfireInk
import com.shruti.wanderstow.ui.theme.ForestPine
import com.shruti.wanderstow.ui.theme.Parchment
import com.shruti.wanderstow.ui.theme.TrailOrange
import kotlinx.coroutines.delay

@Composable
internal fun FieldRecordingSummary(
    state: FieldUiState,
    locationDenied: Boolean,
    notificationDenied: Boolean,
    onStartOrResume: () -> Unit,
    onAppSettings: () -> Unit,
    onLocationSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canStop = state.status.hasRecordingActions
    val statusLabel = when (state.status) {
        FieldStatus.Loading -> R.string.field_loading
        FieldStatus.Ready -> R.string.field_ready
        FieldStatus.Recording -> R.string.field_recording
        FieldStatus.Paused -> R.string.field_paused
        FieldStatus.Interrupted -> R.string.field_interrupted
        FieldStatus.Saved -> R.string.field_saved
        FieldStatus.Unavailable -> R.string.field_unavailable
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = if (canStop) RectangleShape else MaterialTheme.shapes.large,
        color = if (canStop) ForestPine else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = if (canStop) Parchment else MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (canStop) {
                RecordingReadout(state, statusLabel)
            } else {
                Text(stringResource(statusLabel), style = MaterialTheme.typography.titleLarge)
                if (state.journeyId != null) {
                    Text(journeyElapsedLabel(state.savedElapsedMillis), style = MaterialTheme.typography.headlineSmall)
                    Text(journeyDistanceLabel(state.distanceMeters))
                    Text(pluralStringResource(R.plurals.field_points, state.pointCount, state.pointCount))
                }
            }

            if (state.status == FieldStatus.Interrupted) Text(stringResource(R.string.field_recovered))
            if (state.status == FieldStatus.Recording) {
                when (state.active?.gps) {
                    GpsStatus.Waiting -> Text(stringResource(R.string.field_waiting_for_gps))
                    GpsStatus.Disabled -> {
                        Text(stringResource(R.string.field_gps_disabled))
                        RecordingSettingsButton(R.string.field_location_settings, onLocationSettings, onDashboard = true)
                    }
                    else -> Unit
                }
            }
            if (locationDenied) {
                Text(stringResource(R.string.field_precise_required))
                RecordingSettingsButton(R.string.field_app_settings, onAppSettings, onDashboard = canStop)
            }
            if (notificationDenied) Text(stringResource(R.string.field_notifications_off))
            if (state.failed) {
                Text(
                    stringResource(R.string.field_recording_error),
                    color = if (canStop) Parchment else MaterialTheme.colorScheme.error,
                )
            }

            if (state.status == FieldStatus.Ready || state.status == FieldStatus.Saved) {
                PrimaryActionButton(R.string.field_start, onStartOrResume, Modifier.fillMaxWidth(), enabled = !state.busy)
            }
        }
    }
}

@Composable
private fun RecordingReadout(state: FieldUiState, @StringRes statusLabel: Int) {
    val segmentStart = state.active?.segmentStart
    val now by produceState(SystemClock.elapsedRealtime(), segmentStart) {
        if (segmentStart != null) {
            while (true) {
                value = SystemClock.elapsedRealtime()
                delay(1_000)
            }
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val recording = state.status == FieldStatus.Recording
            Box(Modifier.size(8.dp).background(if (recording) TrailOrange else Parchment, CircleShape))
            Text(stringResource(statusLabel), style = MaterialTheme.typography.labelLarge)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.semantics(mergeDescendants = true) {},
        ) {
            val typography = MaterialTheme.typography
            val style = if (largeRecordingText()) typography.displaySmall else typography.displayMedium
            Text(
                journeyElapsedTime(state.elapsedMillis(now)),
                style = style.copy(fontFeatureSettings = "tnum"),
                textAlign = TextAlign.Center,
            )
            Text(stringResource(R.string.field_elapsed_label), style = typography.bodyMedium)
        }
        RecordingStats(state)
        Text(
            pluralStringResource(R.plurals.field_points, state.pointCount, state.pointCount),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun RecordingStats(state: FieldUiState) {
    val unavailable = stringResource(R.string.field_stat_unavailable)
    val fix = state.active?.fixStats
    val distance = journeyDistanceValue(state.distanceMeters)
    val accuracy = fix?.accuracyMeters?.let { stringResource(R.string.field_accuracy_value, it) } ?: unavailable
    val altitude = fix?.altitudeMeters?.let { stringResource(R.string.field_altitude_value, it) } ?: unavailable

    if (largeRecordingText()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RecordingStat(distance, R.string.field_distance_label, inline = true)
            RecordingStat(accuracy, R.string.field_accuracy_label, inline = true)
            RecordingStat(altitude, R.string.field_altitude_label, inline = true)
        }
    } else {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            RecordingStat(distance, R.string.field_distance_label, R.drawable.ic_field_distance, modifier = Modifier.weight(1f))
            RecordingStatDivider()
            RecordingStat(accuracy, R.string.field_accuracy_label, R.drawable.ic_field_accuracy, modifier = Modifier.weight(1f))
            RecordingStatDivider()
            RecordingStat(altitude, R.string.field_altitude_label, R.drawable.ic_field_altitude, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun RecordingStat(
    value: String,
    @StringRes label: Int,
    @DrawableRes icon: Int? = null,
    modifier: Modifier = Modifier,
    inline: Boolean = false,
) {
    val name = stringResource(label)
    val valueStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
    if (inline) {
        Row(
            modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(value, modifier = Modifier.weight(1f), style = valueStyle, textAlign = TextAlign.End)
        }
    } else {
        Column(
            modifier.semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            icon?.let {
                Icon(painterResource(it), contentDescription = null, modifier = Modifier.padding(bottom = 4.dp).size(20.dp))
            }
            Text(value, style = valueStyle, textAlign = TextAlign.Center)
            Text(name, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RecordingStatDivider() {
    VerticalDivider(Modifier.fillMaxHeight().padding(horizontal = 6.dp), color = Parchment.copy(alpha = 0.35f))
}

@Composable
internal fun FieldRecordingActionBar(
    state: FieldUiState,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
) {
    val recording = state.status == FieldStatus.Recording
    Surface(modifier = Modifier.fillMaxWidth(), color = ForestPine, contentColor = Parchment) {
        Box(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            RecordingActions(
                recording = recording,
                enabled = !state.busy,
                onToggle = if (recording) onPause else onStartOrResume,
                onStop = onStop,
            )
        }
    }
}

@Composable
private fun RecordingActions(recording: Boolean, enabled: Boolean, onToggle: () -> Unit, onStop: () -> Unit) {
    val toggle = @Composable { modifier: Modifier ->
        OutlinedButton(
            onClick = onToggle,
            enabled = enabled,
            modifier = modifier.heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Parchment,
                disabledContentColor = Parchment.copy(alpha = 0.55f),
            ),
            border = BorderStroke(1.dp, Parchment.copy(alpha = if (enabled) 1f else 0.35f)),
        ) {
            RecordingActionLabel(
                if (recording) R.drawable.ic_field_pause else R.drawable.ic_field_resume,
                if (recording) R.string.field_pause else R.string.field_resume,
            )
        }
    }
    val stop = @Composable { modifier: Modifier ->
        Button(
            onClick = onStop,
            enabled = enabled,
            modifier = modifier.heightIn(min = 52.dp),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = TrailOrange,
                contentColor = CampfireInk,
                disabledContainerColor = Parchment.copy(alpha = 0.12f),
                disabledContentColor = Parchment.copy(alpha = 0.55f),
            ),
        ) {
            RecordingActionLabel(R.drawable.ic_field_stop, R.string.field_stop)
        }
    }
    if (largeRecordingText()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            toggle(Modifier.fillMaxWidth())
            stop(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            toggle(Modifier.weight(1f))
            stop(Modifier.weight(1.25f))
        }
    }
}

@Composable
private fun RecordingActionLabel(@DrawableRes icon: Int, @StringRes label: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(label), textAlign = TextAlign.Center)
    }
}

@Composable
private fun RecordingSettingsButton(@StringRes label: Int, onClick: () -> Unit, onDashboard: Boolean) {
    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (onDashboard) Parchment else Color.Unspecified),
    ) { Text(stringResource(label)) }
}

@Composable
private fun largeRecordingText(): Boolean = LocalDensity.current.fontScale >= 1.3f
