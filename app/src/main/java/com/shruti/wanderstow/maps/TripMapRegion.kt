package com.shruti.wanderstow.maps

import com.shruti.wanderstow.trips.Trip
import java.util.Locale
import java.util.UUID
import kotlin.math.cos
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition

internal data class TripMapKey(val tripId: UUID, val destination: String) {
    constructor(trip: Trip) : this(trip.id, trip.destination.trim().lowercase(Locale.ROOT))
}

internal data class TripMapRegion(val latitude: Double, val longitude: Double, val legacy: Boolean = false) {
    val center: LatLng get() = LatLng(latitude, longitude)
    private val longitudeSpan = 0.045 / cos(Math.toRadians(latitude))
    private val bounds: LatLngBounds get() = if (legacy) {
        LatLngBounds.from(54.50, -2.95, 54.41, -3.10)
    } else bounds(scale = 1.0)
    val cameraBounds: LatLngBounds get() = if (legacy) {
        LatLngBounds.from(54.48, -2.98, 54.43, -3.07)
    } else bounds(scale = 0.55)

    private fun bounds(scale: Double) = LatLngBounds.from(
        (latitude + 0.045 * scale).coerceAtMost(MAX_LATITUDE),
        (longitude + longitudeSpan * scale).coerceAtMost(180.0),
        (latitude - 0.045 * scale).coerceAtLeast(-MAX_LATITUDE),
        (longitude - longitudeSpan * scale).coerceAtLeast(-180.0),
    )

    fun contains(latitude: Double, longitude: Double): Boolean =
        bounds.contains(LatLng(latitude, longitude))

    fun definition(pixelRatio: Float) =
        OfflineTilePyramidRegionDefinition(STYLE, bounds, 11.0, MAX_ZOOM, pixelRatio)

    companion object {
        const val STYLE = "https://tiles.openfreemap.org/styles/liberty"
        const val MAX_ZOOM = 15.0
        const val MAX_TILES = 3_000L
        const val MAX_BYTES = 50_000_000L
        private const val MAX_LATITUDE = 85.05112878
        val legacyGrasmere = TripMapRegion(54.4589, -3.0246, legacy = true)

        fun around(latitude: Double, longitude: Double): TripMapRegion? =
            if (latitude in -MAX_LATITUDE..MAX_LATITUDE && longitude in -180.0..180.0) {
                TripMapRegion(latitude, longitude)
            } else null
    }
}

internal data class OfflineMapState(
    val status: OfflineMapStatus = OfflineMapStatus.Checking,
    val region: TripMapRegion? = null,
    val key: TripMapKey? = null,
)
