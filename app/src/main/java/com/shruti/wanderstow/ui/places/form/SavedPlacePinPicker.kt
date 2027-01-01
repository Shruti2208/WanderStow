package com.shruti.wanderstow.ui.places.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.ui.components.PageHeader
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import com.shruti.wanderstow.ui.explore.map.ExploreOfflineMapBanner
import com.shruti.wanderstow.ui.explore.map.TripAreaMap
import com.shruti.wanderstow.ui.explore.map.tripMapCamera
import com.shruti.wanderstow.ui.explore.map.worldMapCamera
import com.shruti.wanderstow.ui.explore.map.showDraftPin
import com.shruti.wanderstow.ui.explore.offline.OfflineMapDialog
import com.shruti.wanderstow.ui.explore.offline.OfflineMapViewModel
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

@Composable
internal fun SavedPlacePinPicker(
    onBack: () -> Unit,
    onUsePin: (LatLng) -> Unit,
    offlineMap: OfflineMapViewModel = hiltViewModel(),
) {
    val map by offlineMap.map.collectAsStateWithLifecycle()
    val status = map.status

    var showFullMap by rememberSaveable { mutableStateOf(false) }
    var showOfflineDialog by rememberSaveable { mutableStateOf(false) }
    var pin by rememberSaveable { mutableStateOf<LatLng?>(null) }
    var outsideSavedMap by rememberSaveable { mutableStateOf(false) }
    var readyMap by remember { mutableStateOf<MapLibreMap?>(null) }
    val region = map.region.takeIf { status == OfflineMapStatus.Ready && !showFullMap }
    val selectedPin = pin?.takeIf { region == null || region.contains(it.latitude, it.longitude) }

    Surface(Modifier.fillMaxSize()) {
        Column {
            PageHeader(R.string.saved_place_drop_pin, onBack, R.string.saved_place_back_to_search)
            ExploreOfflineMapBanner(
                status = status,
                useSavedRegion = region != null,
                onClick = {
                    outsideSavedMap = false
                    if (region != null) showFullMap = true else showOfflineDialog = true
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            if (status == OfflineMapStatus.Checking) {
                Column(Modifier.weight(1f).padding(20.dp)) {
                    Text(stringResource(R.string.explore_offline_checking))
                }
            } else {
                val initial = map.region?.let(::tripMapCamera) ?: worldMapCamera
                val camera = selectedPin?.let { CameraPosition.Builder(initial).target(it).build() } ?: initial
                TripAreaMap(
                    region = region,
                    onMapClick = { _, position ->
                        val location = position.wrap()
                        outsideSavedMap = region != null &&
                            !region.contains(location.latitude, location.longitude)
                        if (!outsideSavedMap) pin = location
                        true
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    initialCamera = camera,
                ) { map ->
                    DisposableEffect(map) {
                        readyMap = map
                        onDispose { readyMap = null }
                    }
                    LaunchedEffect(map, selectedPin) { map.showDraftPin(selectedPin) }
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(
                        when {
                            outsideSavedMap -> R.string.saved_place_pin_outside_map
                            selectedPin != null -> R.string.saved_place_pin_selected
                            else -> R.string.saved_place_pin_instruction
                        },
                    ),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                )
                PrimaryActionButton(
                    label = if (selectedPin == null) R.string.saved_place_use_map_center else R.string.saved_place_use_pin,
                    onClick = {
                        val position = selectedPin ?: readyMap?.cameraPosition?.target?.wrap()
                        if (position != null) onUsePin(position)
                    },
                    enabled = readyMap != null,
                )
            }
        }
    }

    if (showOfflineDialog) {
        OfflineMapDialog(
            status = status,
            onDownload = offlineMap::download,
            onPause = offlineMap::pause,
            onOpen = {
                showFullMap = false
                showOfflineDialog = false
            },
            onDismiss = { showOfflineDialog = false },
        )
    }
}
