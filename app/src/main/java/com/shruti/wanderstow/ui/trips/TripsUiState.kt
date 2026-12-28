package com.shruti.wanderstow.ui.trips

import com.shruti.wanderstow.trips.Trip

internal sealed interface TripsUiState {
    data object Loading : TripsUiState

    data class Content(
        val activeTrips: List<Trip>,
        val archivedTrips: List<Trip>,
        val nextTrip: Trip? = null,
    ) : TripsUiState

    data object Unavailable : TripsUiState
}
