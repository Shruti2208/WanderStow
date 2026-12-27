package com.shruti.wanderstow.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.offline.data.PlacesPackRepository
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.cover.TripCoverRepository
import com.shruti.wanderstow.trips.data.TripLists
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.weather.data.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
internal class TripsViewModel @Inject constructor(
    repository: TripRepository,
    private val covers: TripCoverRepository,
    private val weather: WeatherRepository,
    private val placesPacks: PlacesPackRepository,
    private val places: SavedPlaceRepository,
) : ViewModel() {
    val uiState: StateFlow<TripsUiState> = repository.tripLists
        .map<TripLists, TripsUiState> { TripsUiState.Content(it.active, it.archived) }
        .catch { emit(TripsUiState.Unavailable) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = TripsUiState.Loading,
        )

    suspend fun loadCover(destination: String) = covers.load(destination)

    fun observeReadiness(trip: Trip): Flow<TripOfflineReadinessUiState> {
        val savedPlaces: Flow<List<SavedPlace>?> = places.observePlacesForTrip(trip.id)
        return combine(
            weather.observeForecast(trip.id).catch { emit(null) },
            placesPacks.observe(trip.id).catch { emit(null) },
            savedPlaces.catch { emit(null) },
        ) { forecast, pack, pins ->
            tripOfflineReadiness(trip, forecast, pack, pins, Instant.now())
        }
    }
}
