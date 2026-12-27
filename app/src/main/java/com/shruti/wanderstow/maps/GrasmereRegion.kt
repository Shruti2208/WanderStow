package com.shruti.wanderstow.maps

import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition

internal object GrasmereRegion {
    const val STYLE = "https://tiles.openfreemap.org/styles/liberty"
    const val MAX_ZOOM = 15.0
    const val MAX_TILES = 3_000L
    const val MAX_BYTES = 50_000_000L

    private const val NORTH = 54.50
    private const val EAST = -2.95
    private const val SOUTH = 54.41
    private const val WEST = -3.10

    val center by lazy { LatLng(54.4589, -3.0246) }
    private val bounds by lazy { LatLngBounds.from(NORTH, EAST, SOUTH, WEST) }
    val cameraBounds by lazy { LatLngBounds.from(54.48, -2.98, 54.43, -3.07) }

    fun contains(latitude: Double, longitude: Double): Boolean =
        latitude in SOUTH..NORTH && longitude in WEST..EAST

    // The extra coverage around the camera area supplies tiles along the viewport edges.
    fun definition(pixelRatio: Float) =
        OfflineTilePyramidRegionDefinition(STYLE, bounds, 11.0, MAX_ZOOM, pixelRatio)
}
