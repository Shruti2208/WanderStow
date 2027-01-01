package com.shruti.wanderstow.ui.places

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.SavedPlace

@Composable
internal fun SavedPlaceMapDialog(place: SavedPlace, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var openFailed by rememberSaveable(place.id.toString()) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(place.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                place.amenityType?.let { Text(stringResource(it.label)) }
                Text(stringResource(R.string.saved_place_latitude, place.latitude))
                Text(stringResource(R.string.saved_place_longitude, place.longitude))
                ExternalPlaceMap.entries.forEach { provider ->
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        onClick = { openFailed = !provider.open(place, context) },
                    ) {
                        Text(stringResource(provider.label))
                    }
                    if (provider == ExternalPlaceMap.GoogleDirections) {
                        SavedPlaceOfflineDirectionsNote()
                    }
                }
                if (openFailed) {
                    Text(
                        stringResource(R.string.saved_place_open_maps_failed),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) }
        },
    )
}

@Composable
internal fun SavedPlaceOfflineDirectionsNote() {
    Text(
        text = stringResource(R.string.saved_place_offline_directions_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
