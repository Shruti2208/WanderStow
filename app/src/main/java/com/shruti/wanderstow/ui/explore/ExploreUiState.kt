package com.shruti.wanderstow.ui.explore

import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.ui.explore.nearby.NearbyAmenitiesUiState

internal data class ExploreUiState(
    val query: String = "",
    val searchStatus: ExploreSearchStatus = ExploreSearchStatus.Idle,
    val results: List<PlaceSearchResult> = emptyList(),
    val selectedPlace: PlaceSearchResult? = null,
    val activeTrips: List<Trip>? = null,
    val tripsUnavailable: Boolean = false,
    val saveStatus: ExploreSaveStatus = ExploreSaveStatus.Idle,
    val savedToTrip: String? = null,
    val nearby: NearbyAmenitiesUiState = NearbyAmenitiesUiState(),
) {
    val canSearch: Boolean
        get() = query.isNotBlank() && searchStatus != ExploreSearchStatus.Searching
}
