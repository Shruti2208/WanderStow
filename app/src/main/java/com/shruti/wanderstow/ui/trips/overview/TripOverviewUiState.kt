package com.shruti.wanderstow.ui.trips.overview

import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.trips.Trip

internal sealed interface TripOverviewUiState {
    data object Loading : TripOverviewUiState

    data class Content(
        val trip: Trip,
        val itinerary: List<ItineraryItem>,
        val packing: List<PackingListItem>,
        val places: List<SavedPlace>,
        val weather: TripWeatherUiState = TripWeatherUiState(),
    ) : TripOverviewUiState {
        val packedCount: Int = packing.count(PackingListItem::isPacked)
    }

    data object Unavailable : TripOverviewUiState
}
