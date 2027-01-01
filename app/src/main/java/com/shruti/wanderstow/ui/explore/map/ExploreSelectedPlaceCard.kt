package com.shruti.wanderstow.ui.explore.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.TripMapRegion
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.ui.places.label

@Composable
internal fun ExploreSelectedPlaceCard(
    place: SavedPlace,
    mapStatus: OfflineMapStatus,
    onOpenMaps: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    region: TripMapRegion? = null,
) {
    val colors = MaterialTheme.colorScheme
    val onSavedMap = mapStatus == OfflineMapStatus.Ready && region?.contains(place.latitude, place.longitude) == true
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = colors.surfaceContainerLowest,
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Surface(shape = MaterialTheme.shapes.medium, color = colors.secondaryContainer) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            painterResource(R.drawable.ic_saved_place_pin),
                            contentDescription = null,
                            modifier = Modifier.size(width = 25.dp, height = 32.dp),
                            tint = Color.Unspecified,
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(place.name, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    place.amenityType?.let {
                        Text(stringResource(it.label), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    if (onSavedMap) {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = colors.secondaryContainer,
                            contentColor = colors.onSecondaryContainer,
                        ) {
                            Text(
                                stringResource(R.string.explore_place_offline),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        painterResource(R.drawable.ic_place_close),
                        contentDescription = stringResource(R.string.explore_place_dismiss),
                    )
                }
            }
            Button(onClick = onOpenMaps, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small) {
                Text(stringResource(R.string.saved_place_open_maps))
            }
        }
    }
}
