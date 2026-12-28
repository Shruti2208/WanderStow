package com.shruti.wanderstow.ui.explore.nearby

import com.shruti.wanderstow.places.amenity.NearbyAmenity
import java.util.UUID

internal data class NearbyAmenitiesUiState(
    val tripId: UUID? = null,
    val status: NearbyAmenitiesStatus = NearbyAmenitiesStatus.Idle,
    val results: List<NearbyAmenity> = emptyList(),
)
