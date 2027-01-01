package com.shruti.wanderstow.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepository
import com.shruti.wanderstow.maps.OfflineMapDownloader
import com.shruti.wanderstow.offline.data.PlacesPackRepository
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.cover.TripCoverRepository
import com.shruti.wanderstow.trips.data.TripLists
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.trips.nextUpcomingTrip
import com.shruti.wanderstow.ui.trips.list.TripCardStateHolder
import com.shruti.wanderstow.ui.trips.readiness.TripOfflineReadinessUiState
import com.shruti.wanderstow.ui.trips.readiness.tripOfflineReadiness
import com.shruti.wanderstow.weather.data.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
internal class TripsViewModel @Inject constructor(
    repository: TripRepository,
    covers: TripCoverRepository,
    private val weather: WeatherRepository,
    private val placesPacks: PlacesPackRepository,
    private val places: SavedPlaceRepository,
    private val itinerary: ItineraryItemRepository,
    private val offlineMaps: OfflineMapDownloader,
) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now())
    val cards = TripCardStateHolder(covers::load, ::observeReadiness, ::observeItinerary)

    val uiState: StateFlow<TripsUiState> = repository.tripLists
        .combine<TripLists, LocalDate, TripsUiState>(today) { lists, date ->
            TripsUiState.Content(lists.active, lists.archived, nextUpcomingTrip(lists.active, date))
        }
        .catch { emit(TripsUiState.Unavailable) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = TripsUiState.Loading,
        )

    fun refreshToday() {
        today.value = LocalDate.now()
    }

    private fun observeItinerary(tripId: UUID): Flow<Result<List<ItineraryItem>>> =
        itinerary.observeItemsForTrip(tripId)
            .map { Result.success(it) }
            .catch { emit(Result.failure(it)) }

    fun observeReadiness(trip: Trip): Flow<TripOfflineReadinessUiState> {
        val savedPlaces: Flow<List<SavedPlace>?> = places.observePlacesForTrip(trip.id)
        return combine(
            weather.observeForecast(trip.id).catch { emit(null) },
            placesPacks.observe(trip.id).catch { emit(null) },
            savedPlaces.catch { emit(null) },
            offlineMaps.observe(trip),
        ) { forecast, pack, pins, map ->
            tripOfflineReadiness(trip, forecast, pack, pins, Instant.now(), map)
        }
    }
}
