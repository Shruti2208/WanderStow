package com.shruti.wanderstow.maps

import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition

internal object GrasmereRegion {
    const val STYLE = "https://tiles.openfreemap.org/styles/liberty"
    const val MAX_ZOOM = 15.0
    const val MAX_TILES = 3_000L
    const val MAX_BYTES = 50_000_000L

    val center = LatLng(54.4589, -3.0246)
    val bounds = LatLngBounds.from(54.50, -2.95, 54.41, -3.10)
    val cameraBounds = LatLngBounds.from(54.48, -2.98, 54.43, -3.07)

    // The extra coverage around the camera area supplies tiles along the viewport edges.
    fun definition(pixelRatio: Float) =
        OfflineTilePyramidRegionDefinition(STYLE, bounds, 11.0, MAX_ZOOM, pixelRatio)
}
