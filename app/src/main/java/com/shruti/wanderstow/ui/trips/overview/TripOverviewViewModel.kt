package com.shruti.wanderstow.ui.trips.overview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepository
import com.shruti.wanderstow.packing.data.PackingListItemRepository
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
internal class TripOverviewViewModel @Inject constructor(
    trips: TripRepository,
    itinerary: ItineraryItemRepository,
    packing: PackingListItemRepository,
    places: SavedPlaceRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { argument ->
        runCatching { UUID.fromString(argument) }.getOrNull()
    }

    private val overview: Flow<TripOverviewUiState> = if (tripId == null) {
        flowOf(TripOverviewUiState.Unavailable)
    } else {
        combine(
            trips.activeTrips.map { activeTrips -> activeTrips.firstOrNull { it.id == tripId } },
            itinerary.observeItemsForTrip(tripId),
            packing.observeItemsForTrip(tripId),
            places.observePlacesForTrip(tripId),
        ) { trip, items, packingItems, savedPlaces ->
            if (trip == null) TripOverviewUiState.Unavailable
            else TripOverviewUiState.Content(trip, items, packingItems, savedPlaces)
        }.catch { emit(TripOverviewUiState.Unavailable) }
    }

    val uiState: StateFlow<TripOverviewUiState> = overview.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = if (tripId == null) TripOverviewUiState.Unavailable else TripOverviewUiState.Loading,
    )
}
