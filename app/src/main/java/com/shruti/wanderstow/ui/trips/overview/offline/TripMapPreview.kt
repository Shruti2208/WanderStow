package com.shruti.wanderstow.ui.trips.overview.offline

import android.annotation.SuppressLint
import android.graphics.PointF
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.TripMapRegion
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.maps.rememberMapView
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions

@Composable
internal fun TripMapPreview(mapStatus: OfflineMapStatus, onOpen: () -> Unit, region: TripMapRegion? = null) {
    val mapSaved = mapStatus == OfflineMapStatus.Ready
    Surface(
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).heightIn(min = 128.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        when {
            LocalInspectionMode.current -> MapPreviewNotice(R.string.trip_map_preview)
            mapStatus == OfflineMapStatus.Checking -> MapPreviewNotice(R.string.explore_map_loading)
            region == null -> MapPreviewNotice(R.string.trip_map_preview_download)
            else -> key(region, mapSaved) { TripPreviewMap(region, mapSaved) }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.trip_map_preview),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (mapSaved) {
            TextButton(onClick = onOpen) { Text(stringResource(R.string.trip_open_offline_map)) }
        }
    }
}

@Composable
@SuppressLint("ClickableViewAccessibility")
private fun TripPreviewMap(region: TripMapRegion, mapSaved: Boolean) {
    var notice by remember { mutableStateOf<Int?>(R.string.explore_map_loading) }
    var loadedMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableStateOf<PreviewScale?>(null) }
    val density = LocalDensity.current
    val preferredSpan = with(density) { 100.dp.toPx() }
    val mapView = rememberMapView(
        options = { context ->
            MapLibreMapOptions.createFromAttributes(context)
                .textureMode(true)
                .compassEnabled(false)
                .camera(CameraPosition.Builder().target(region.center).zoom(13.0).build())
        },
    ) {
        contentDescription = null
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        // Leave attribution clickable while letting drags on the map scroll the overview.
        setOnTouchListener { view, _ ->
            view.parent?.requestDisallowInterceptTouchEvent(false)
            true
        }
        addOnDidFinishLoadingMapListener { notice = null }
        addOnDidFailLoadingMapListener { notice = R.string.trip_map_preview_unavailable }
        getMapAsync { map ->
            map.uiSettings.setAllGesturesEnabled(false)
            if (mapSaved) {
                map.setMinZoomPreference(13.0)
                map.setMaxZoomPreference(TripMapRegion.MAX_ZOOM)
            }
            map.setPrefetchZoomDelta(0)
            map.setStyle(TripMapRegion.STYLE) { loadedMap = map }
        }
    }
    LaunchedEffect(loadedMap, notice, size, density) {
        val projection = loadedMap?.projection
        val span = minOf(preferredSpan, size.width / 3f)
        scale = if (notice == null && projection != null && span > 0f && size.height > 0) {
            val x = size.width / 2f
            val y = size.height * 0.8f
            val start = projection.fromScreenLocation(PointF(x - span / 2f, y))
            val end = projection.fromScreenLocation(PointF(x + span / 2f, y))
            val distance = start.distanceTo(end)
            listOf(2_000, 1_000, 500, 200, 100, 50).firstOrNull { it <= distance }?.let { meters ->
                PreviewScale(meters, with(density) { (span * meters / distance).toFloat().toDp() })
            }
        } else null
    }

    Box(Modifier.fillMaxSize().onSizeChanged { size = it }) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        val message = notice
        if (message != null) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                MapPreviewNotice(message)
            }
        } else {
            NorthBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
            scale?.let { MapScaleBadge(it, Modifier.align(Alignment.BottomEnd).padding(8.dp)) }
        }
    }
}

private data class PreviewScale(val meters: Int, val width: Dp)

@Composable
private fun NorthBadge(modifier: Modifier) {
    val label = stringResource(R.string.trip_map_north)
    Surface(
        modifier = modifier.clearAndSetSemantics { contentDescription = label },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.trip_map_north_abbreviation), style = MaterialTheme.typography.labelSmall)
            Icon(painterResource(R.drawable.ic_map_north), contentDescription = null, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun MapScaleBadge(scale: PreviewScale, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val label = if (scale.meters < 1_000) stringResource(R.string.trip_map_scale_meters, scale.meters)
    else stringResource(R.string.trip_map_scale_kilometers, scale.meters / 1_000)
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = colors.surfaceContainerLowest,
        contentColor = colors.onSurface,
    ) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Canvas(Modifier.width(scale.width).height(5.dp)) {
                val stroke = 1.dp.toPx()
                val left = stroke / 2
                val right = size.width - left
                val base = size.height - left
                drawLine(colors.onSurface, Offset(left, base), Offset(right, base), stroke)
                drawLine(colors.onSurface, Offset(left, 0f), Offset(left, base), stroke)
                drawLine(colors.onSurface, Offset(right, 0f), Offset(right, base), stroke)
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
