@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.shruti.wanderstow.ui.trips.overview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepository
import com.shruti.wanderstow.offline.TripPreparationCoordinator
import com.shruti.wanderstow.offline.data.PlacesPackRepository
import com.shruti.wanderstow.packing.data.PackingListItemRepository
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.trips.cover.TripCoverRepository
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import com.shruti.wanderstow.ui.trips.overview.weather.TripWeatherUiState
import com.shruti.wanderstow.ui.trips.readiness.forTrip
import com.shruti.wanderstow.ui.trips.readiness.tripOfflineReadiness
import com.shruti.wanderstow.ui.trips.readiness.withMap
import com.shruti.wanderstow.weather.TripWeatherStatus
import com.shruti.wanderstow.weather.data.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
internal class TripOverviewViewModel @Inject constructor(
    trips: TripRepository,
    itinerary: ItineraryItemRepository,
    packing: PackingListItemRepository,
    places: SavedPlaceRepository,
    weatherRepository: WeatherRepository,
    placesPackRepository: PlacesPackRepository,
    private val preparationCoordinator: TripPreparationCoordinator,
    private val covers: TripCoverRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { argument ->
        runCatching { UUID.fromString(argument) }.getOrNull()
    }

    private val overview: Flow<TripOverviewUiState> = if (tripId == null) {
        flowOf(TripOverviewUiState.Unavailable)
    } else {
        combine(
            trips.observeActiveTrip(tripId),
            itinerary.observeItemsForTrip(tripId),
            packing.observeItemsForTrip(tripId),
            places.observePlacesForTrip(tripId),
        ) { trip, items, packingItems, savedPlaces ->
            if (trip == null) TripOverviewUiState.Unavailable
            else TripOverviewUiState.Content(trip, items, packingItems, savedPlaces)
        }.catch { emit(TripOverviewUiState.Unavailable) }
    }

    private val overviewWithReadiness = if (tripId == null) overview else combine(
        overview,
        weatherRepository.observeForecast(tripId).catch { emit(null) },
        preparationCoordinator.weatherRefresh,
        placesPackRepository.observe(tripId).catch { emit(null) },
        preparationCoordinator.observe(tripId),
    ) { state, forecast, refresh, preparedPlaces, preparation ->
        if (state !is TripOverviewUiState.Content) return@combine state
        val trip = state.trip
        val relevantForecast = forecast?.forTrip(trip)
        val status = when {
            refresh?.second == TripWeatherStatus.Refreshing -> TripWeatherStatus.Refreshing
            refresh?.first == trip -> refresh.second
            else -> TripWeatherStatus.Idle
        }
        state.copy(
            weather = TripWeatherUiState(relevantForecast, status),
            downloadedPlaces = preparedPlaces,
            preparation = preparation.forTrip(trip, relevantForecast, preparedPlaces),
            offlineReadiness = tripOfflineReadiness(trip, forecast, preparedPlaces, state.places, Instant.now()),
        )
    }

    val uiState: StateFlow<TripOverviewUiState> = overviewWithReadiness.flatMapLatest { state ->
        if (state !is TripOverviewUiState.Content) flowOf(state)
        else preparationCoordinator.observeMap(state.trip).map { map ->
            val destination = state.downloadedPlaces?.takeIf { it.destination == state.trip.destination }
            state.copy(offlineMap = map, offlineReadiness = state.offlineReadiness.withMap(map, state.places, destination))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = if (tripId == null) TripOverviewUiState.Unavailable else TripOverviewUiState.Loading,
    )

    suspend fun loadCover(destination: String) = covers.load(destination)

    fun prepareTrip() {
        val content = uiState.value as? TripOverviewUiState.Content ?: return
        preparationCoordinator.prepareTrip(
            viewModelScope, content.trip, content.preparation,
            resumeMap = content.canResumeMap && content.offlineMap.status.canDownload,
        )
    }

    fun cancelPreparation() = preparationCoordinator.cancelPreparation()
}
