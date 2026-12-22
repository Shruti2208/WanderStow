package com.shruti.wanderstow.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.GrasmereRegion
import com.shruti.wanderstow.maps.MapNetwork
import com.shruti.wanderstow.places.SavedPlace
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import java.util.UUID

@Composable
internal fun ExploreMap(
    places: ExploreMapPlacesUiState,
    visiblePlaces: List<SavedPlace>,
    useSavedRegion: Boolean,
    onSelectPlace: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var attempt by remember { mutableIntStateOf(0) }
    key(attempt, useSavedRegion) {
        GrasmereMap(places, visiblePlaces, useSavedRegion, onSelectPlace, modifier, onRetry = { attempt++ })
    }
}

@Composable
private fun GrasmereMap(
    places: ExploreMapPlacesUiState,
    visiblePlaces: List<SavedPlace>,
    useSavedRegion: Boolean,
    onSelectPlace: (String) -> Unit,
    modifier: Modifier,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val onPlaceTap by rememberUpdatedState(onSelectPlace)
    val hitPadding = with(LocalDensity.current) { 12.dp.toPx() }
    val viewportPadding = with(LocalDensity.current) { 48.dp.roundToPx() }
    val description = stringResource(R.string.explore_map_description)
    var notice by remember { mutableStateOf<Int?>(R.string.explore_map_loading) }
    var mapWithMarkers by remember { mutableStateOf<MapLibreMap?>(null) }
    var framedTripId by remember { mutableStateOf<UUID?>(null) }
    val mapView = remember(context, lifecycle) {
        MapNetwork.initialize(context)
        MapView(
            context,
            MapLibreMapOptions.createFromAttributes(context)
                .camera(grasmereCamera)
                .rotateGesturesEnabled(false)
                .tiltGesturesEnabled(false),
        ).apply {
            onCreate(null)
            addOnDidFinishLoadingMapListener { notice = null }
            addOnDidFailLoadingMapListener { notice = R.string.explore_map_unavailable }
            getMapAsync { map ->
                map.addOnMapClickListener { position ->
                    val placeId = map.savedPlaceAt(position, hitPadding)
                    if (placeId != null) onPlaceTap(placeId)
                    placeId != null
                }
                if (useSavedRegion) {
                    map.setLatLngBoundsForCameraTarget(GrasmereRegion.cameraBounds)
                    map.setMinZoomPreference(13.0)
                    map.setMaxZoomPreference(GrasmereRegion.MAX_ZOOM)
                    map.setPrefetchZoomDelta(0)
                }
                map.setStyle(GrasmereRegion.STYLE) { style ->
                    style.addSavedPlaceMarkers(context)
                    mapWithMarkers = map
                }
            }
        }
    }

    LaunchedEffect(mapWithMarkers, visiblePlaces) {
        mapWithMarkers?.updateSavedPlaceMarkers(visiblePlaces)
    }

    LaunchedEffect(mapWithMarkers, places) {
        val map = mapWithMarkers ?: return@LaunchedEffect
        if (!useSavedRegion && places.tripId != framedTripId && !places.isLoading) {
            framedTripId = places.tripId
            map.frameSavedPlaces(places.places, viewportPadding)
        }
    }

    // The map follows Explore's navigation lifecycle and is released when its mode changes.
    DisposableEffect(mapView, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            val state = lifecycle.currentState
            lifecycle.removeObserver(observer)
            if (state.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (state.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }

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
                        Button(onClick = onRetry, shape = MaterialTheme.shapes.small) {
                            Text(stringResource(R.string.explore_map_retry))
                        }
                    }
                }
            }
        }
    }
}
