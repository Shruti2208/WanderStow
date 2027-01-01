package com.shruti.wanderstow.ui.explore.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.TripMapRegion
import com.shruti.wanderstow.maps.rememberMapView
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import com.shruti.wanderstow.ui.explore.ExploreNotice
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions

@Composable
internal fun TripAreaMap(
    region: TripMapRegion?,
    onMapClick: (MapLibreMap, LatLng) -> Boolean,
    modifier: Modifier = Modifier,
    initialCamera: CameraPosition = region?.let(::tripMapCamera) ?: worldMapCamera,
    content: @Composable (MapLibreMap) -> Unit,
) {
    var attempt by remember { mutableIntStateOf(0) }
    key(attempt, region) {
        MapContent(region, onMapClick, modifier, initialCamera, { attempt++ }, content)
    }
}

@Composable
private fun MapContent(
    region: TripMapRegion?,
    onMapClick: (MapLibreMap, LatLng) -> Boolean,
    modifier: Modifier,
    initialCamera: CameraPosition,
    onRetry: () -> Unit,
    content: @Composable (MapLibreMap) -> Unit,
) {
    val handleMapClick by rememberUpdatedState(onMapClick)
    val description = stringResource(R.string.explore_map_description)
    var notice by remember { mutableStateOf<Int?>(R.string.explore_map_loading) }
    var mapWithMarkers by remember { mutableStateOf<MapLibreMap?>(null) }
    val mapView = rememberMapView(
        options = { context ->
            MapLibreMapOptions.createFromAttributes(context)
                .camera(initialCamera)
                .rotateGesturesEnabled(false)
                .tiltGesturesEnabled(false)
        },
    ) {
        addOnDidFinishLoadingMapListener { notice = null }
        addOnDidFailLoadingMapListener {
            notice = R.string.explore_map_unavailable
            mapWithMarkers = null
        }
        getMapAsync { map ->
            map.addOnMapClickListener { position ->
                mapWithMarkers != null && handleMapClick(map, position)
            }
            if (region != null) {
                map.setLatLngBoundsForCameraTarget(region.cameraBounds)
                map.setMinZoomPreference(13.0)
                map.setMaxZoomPreference(TripMapRegion.MAX_ZOOM)
                map.setPrefetchZoomDelta(0)
            }
            map.setStyle(TripMapRegion.STYLE) { style ->
                style.addSavedPlaceMarkers(context)
                mapWithMarkers = map
            }
        }
    }

    mapWithMarkers?.let { content(it) }

    Box(modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { it.contentDescription = description },
        )
        notice?.let { message ->
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(20.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExploreNotice(stringResource(message))
                    if (message == R.string.explore_map_unavailable) {
                        PrimaryActionButton(R.string.explore_map_retry, onClick = onRetry)
                    }
                }
            }
        }
    }
}
