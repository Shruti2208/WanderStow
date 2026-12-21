package com.shruti.wanderstow.places.amenity

import com.shruti.wanderstow.places.search.PlaceSearchResult

internal interface AmenityDiscovery {
    suspend fun findNear(destination: PlaceSearchResult): List<NearbyAmenity>

    suspend fun findForTripPack(destination: PlaceSearchResult): List<NearbyAmenity> = findNear(destination)
}

internal data class NearbyAmenity(
    val type: AmenityType,
    val name: String?,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Float,
)
