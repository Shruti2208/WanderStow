package com.shruti.wanderstow.ui.trips.overview

import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.maps.GrasmereRegion
import com.shruti.wanderstow.offline.TripPreparationState
import com.shruti.wanderstow.offline.data.PreparedPlaces
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.ui.trips.overview.weather.TripWeatherUiState
import com.shruti.wanderstow.ui.trips.readiness.MapCoverage
import com.shruti.wanderstow.ui.trips.readiness.Readiness
import com.shruti.wanderstow.ui.trips.readiness.TripOfflineReadinessUiState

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
        val usesGrasmereMap: Boolean
            get() = offlineReadiness.destinationCoverage == MapCoverage.Inside ||
                places.any { GrasmereRegion.contains(it.latitude, it.longitude) }

        val canResumeMap: Boolean
            get() = usesGrasmereMap && preparation.weatherDownloaded && preparation.placesDownloaded &&
                (offlineReadiness.weather == Readiness.Ready || offlineReadiness.weather == Readiness.Partial) &&
                offlineReadiness.places == Readiness.Ready
    }

    data object Unavailable : TripOverviewUiState
}
