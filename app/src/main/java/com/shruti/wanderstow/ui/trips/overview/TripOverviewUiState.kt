package com.shruti.wanderstow.ui.trips.overview

import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.offline.TripPreparationState
import com.shruti.wanderstow.offline.data.PreparedPlaces
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.ui.trips.TripOfflineReadinessUiState

internal sealed interface TripOverviewUiState {
    data object Loading : TripOverviewUiState

    data class Content(
        val trip: Trip,
        val itinerary: List<ItineraryItem>,
        val packing: List<PackingListItem>,
        val places: List<SavedPlace>,
        val weather: TripWeatherUiState = TripWeatherUiState(),
        val downloadedPlaces: PreparedPlaces? = null,
        val preparation: TripPreparationState = TripPreparationState(),
        val offlineReadiness: TripOfflineReadinessUiState = TripOfflineReadinessUiState(),
    ) : TripOverviewUiState {
        val packedCount: Int = packing.count(PackingListItem::isPacked)
    }

    data object Unavailable : TripOverviewUiState
}
