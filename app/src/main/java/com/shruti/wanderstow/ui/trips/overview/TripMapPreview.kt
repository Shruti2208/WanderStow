package com.shruti.wanderstow.ui.trips.overview

import android.annotation.SuppressLint
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.GrasmereRegion
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.maps.rememberMapView
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.maps.MapLibreMapOptions

@Composable
internal fun TripMapPreview(mapStatus: OfflineMapStatus, onOpen: () -> Unit) {
    val mapSaved = mapStatus == OfflineMapStatus.Ready
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.trip_map_preview),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
        )
        if (mapSaved) {
            TextButton(onClick = onOpen) { Text(stringResource(R.string.trip_open_offline_map)) }
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().height(156.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        when {
            LocalInspectionMode.current -> MapPreviewNotice(R.string.trip_map_preview)
            mapStatus == OfflineMapStatus.Checking -> MapPreviewNotice(R.string.explore_map_loading)
            else -> key(mapSaved) { GrasmerePreviewMap(mapSaved) }
        }
    }
}

@Composable
@SuppressLint("ClickableViewAccessibility")
private fun GrasmerePreviewMap(mapSaved: Boolean) {
    var notice by remember { mutableStateOf<Int?>(R.string.explore_map_loading) }
    val mapView = rememberMapView(
        options = { context ->
            MapLibreMapOptions.createFromAttributes(context)
                .textureMode(true)
                .camera(CameraPosition.Builder().target(GrasmereRegion.center).zoom(13.0).build())
        },
    ) {
        contentDescription = null
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        // Keep attribution clickable while letting drags on the map scroll the overview.
        setOnTouchListener { view, _ ->
            view.parent?.requestDisallowInterceptTouchEvent(false)
            true
        }
        addOnDidFinishLoadingMapListener { notice = null }
        addOnDidFailLoadingMapListener { notice = R.string.trip_map_preview_unavailable }
        getMapAsync { map ->
            map.uiSettings.setAllGesturesEnabled(false)
            // The preview stays at the saved region's zoom without fetching nearby zoom levels.
            if (mapSaved) {
                map.setMinZoomPreference(13.0)
                map.setMaxZoomPreference(GrasmereRegion.MAX_ZOOM)
            }
            map.setPrefetchZoomDelta(0)
            map.setStyle(GrasmereRegion.STYLE)
        }
    }

    Box(Modifier.fillMaxSize().clip(MaterialTheme.shapes.large)) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        notice?.let { message ->
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                MapPreviewNotice(message)
            }
        }
    }
}

@Composable
private fun MapPreviewNotice(@StringRes message: Int) {
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
    }
}
