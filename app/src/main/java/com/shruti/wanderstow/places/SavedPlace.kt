package com.shruti.wanderstow.places

import com.shruti.wanderstow.places.amenity.AmenityType
import java.util.UUID

internal data class SavedPlace(
    val id: UUID,
    val tripId: UUID,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val amenityType: AmenityType? = null,
) {
    init {
        require(name.isNotBlank()) { "Saved place name must not be blank." }
        require(latitude in latitudeRange) { "Latitude must be between -90 and 90 degrees." }
        require(longitude in longitudeRange) { "Longitude must be between -180 and 180 degrees." }
    }

    companion object {
        val latitudeRange = -90.0..90.0
        val longitudeRange = -180.0..180.0
    }
}
