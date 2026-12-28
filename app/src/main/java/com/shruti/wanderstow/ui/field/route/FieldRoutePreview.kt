package com.shruti.wanderstow.ui.field.route

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.GrasmereRegion
import com.shruti.wanderstow.maps.rememberMapView
import com.shruti.wanderstow.ui.theme.Parchment
import com.shruti.wanderstow.ui.theme.TrailOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.all
import org.maplibre.android.style.expressions.Expression.eq
import org.maplibre.android.style.expressions.Expression.geometryType
import org.maplibre.android.style.expressions.Expression.has
import org.maplibre.android.style.expressions.Expression.not
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

@Composable
internal fun FieldRoutePreview(
    route: List<List<RouteCoordinate>>,
    modifier: Modifier = Modifier,
    inRecordingPanel: Boolean = false,
) {
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var routeOnly by remember { mutableStateOf(false) }
    var followRoute by remember { mutableStateOf(true) }
    var fitRequest by remember { mutableIntStateOf(0) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val padding = with(LocalDensity.current) { 24.dp.roundToPx() }
    val description = stringResource(R.string.field_route_map_description)
    val mapView = rememberMapView(
        options = { context ->
            val start = route.first().first()
            MapLibreMapOptions.createFromAttributes(context)
                .camera(CameraPosition.Builder().target(LatLng(start.latitude, start.longitude)).zoom(15.0).build())
                .textureMode(true)
                .rotateGesturesEnabled(false)
                .tiltGesturesEnabled(false)
        },
    ) {
        getMapAsync { readyMap ->
            readyMap.setMaxZoomPreference(17.0)
            readyMap.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) followRoute = false
            }

            val onStyleLoaded: (Style) -> Unit = { loadedStyle ->
                loadedStyle.applyFieldMapPalette()
                loadedStyle.addRouteLayers()
                style = loadedStyle
            }
            addOnDidFailLoadingMapListener {
                if (style == null && !routeOnly) {
                    routeOnly = true
                    post {
                        if (isAttachedToWindow) readyMap.setStyle(Style.Builder().fromJson(ROUTE_ONLY_STYLE), onStyleLoaded)
                    }
                }
            }
            map = readyMap
            readyMap.setStyle(GrasmereRegion.STYLE, onStyleLoaded)
        }
    }

    LaunchedEffect(style, route) {
        val source = style?.getSourceAs<GeoJsonSource>(ROUTE_SOURCE) ?: return@LaunchedEffect
        val features = withContext(Dispatchers.Default) { route.toGeoJson() }
        source.setGeoJson(features)
    }

    LaunchedEffect(map, style, route, followRoute, fitRequest, size, padding) {
        if (style == null || !followRoute || size.width <= padding * 2 || size.height <= padding * 2) return@LaunchedEffect
        map?.frameRoute(route, padding)
    }

    Column(modifier) {
        val headingModifier = if (inRecordingPanel) Modifier.padding(horizontal = 16.dp) else Modifier
        Row(
            modifier = headingModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.field_route_preview),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            TextButton(
                enabled = style != null,
                onClick = {
                    followRoute = true
                    fitRequest++
                },
            ) {
                Text(
                    stringResource(R.string.field_fit_route),
                    color = if (inRecordingPanel && style != null) Parchment else Color.Unspecified,
                )
            }
        }
        val mapHeight = if (inRecordingPanel) Modifier.weight(1f) else Modifier.height(240.dp)
        Box(
            mapHeight.fillMaxWidth()
                .background(Color(android.graphics.Color.parseColor(FIELD_MAP_GROUND)))
                .onSizeChanged { size = it },
        ) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize(),
                update = { it.contentDescription = description },
            )
            if (style == null) {
                Text(
                    stringResource(R.string.field_route_loading),
                    color = Parchment,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
        if (routeOnly) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.field_basemap_unavailable),
                modifier = headingModifier,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun Style.addRouteLayers() {
    addSource(GeoJsonSource(ROUTE_SOURCE))
    addLayer(
        LineLayer(ROUTE_LINES, ROUTE_SOURCE).withProperties(
            PropertyFactory.lineColor(TrailOrange.toArgb()),
            PropertyFactory.lineWidth(5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
    addLayer(
        CircleLayer(ROUTE_POINTS, ROUTE_SOURCE)
            .withFilter(all(eq(geometryType(), "Point"), not(has(LATEST_ROUTE_POINT))))
            .withProperties(
                PropertyFactory.circleColor(TrailOrange.toArgb()),
                PropertyFactory.circleRadius(3f),
                PropertyFactory.circleStrokeColor(Parchment.toArgb()),
                PropertyFactory.circleStrokeWidth(1f),
            ),
    )
    addLayer(
        CircleLayer(ROUTE_POSITION, ROUTE_SOURCE)
            .withFilter(has(LATEST_ROUTE_POINT))
            .withProperties(
                PropertyFactory.circleColor(TrailOrange.toArgb()),
                PropertyFactory.circleRadius(7f),
                PropertyFactory.circleStrokeColor(Parchment.toArgb()),
                PropertyFactory.circleStrokeWidth(2.5f),
            ),
    )
}

private fun MapLibreMap.frameRoute(route: List<List<RouteCoordinate>>, padding: Int) {
    val coordinates = route.flatten().distinct().map { LatLng(it.latitude, it.longitude) }
    val camera = if (coordinates.size == 1) {
        CameraUpdateFactory.newLatLngZoom(coordinates.first(), 15.0)
    } else {
        CameraUpdateFactory.newLatLngBounds(LatLngBounds.Builder().includes(coordinates).build(), padding)
    }
    moveCamera(camera)
}

private const val ROUTE_SOURCE = "wanderstow-journey"
private const val ROUTE_LINES = "wanderstow-journey-lines"
private const val ROUTE_POINTS = "wanderstow-journey-points"
private const val ROUTE_POSITION = "wanderstow-journey-position"
private const val ROUTE_ONLY_STYLE = """
    {"version":8,"sources":{},"layers":[
        {"id":"background","type":"background","paint":{"background-color":"$FIELD_MAP_GROUND"}}
    ]}
"""
