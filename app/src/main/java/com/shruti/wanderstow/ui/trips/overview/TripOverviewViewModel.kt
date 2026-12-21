package com.shruti.wanderstow.ui.trips.overview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepository
import com.shruti.wanderstow.packing.data.PackingListItemRepository
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import com.shruti.wanderstow.weather.data.ForecastRefreshResult
import com.shruti.wanderstow.weather.data.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
internal class TripOverviewViewModel @Inject constructor(
    trips: TripRepository,
    itinerary: ItineraryItemRepository,
    packing: PackingListItemRepository,
    places: SavedPlaceRepository,
    private val weatherRepository: WeatherRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { argument ->
        runCatching { UUID.fromString(argument) }.getOrNull()
    }

    private val weatherRefresh = MutableStateFlow<Pair<Trip, TripWeatherStatus>?>(null)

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

    private val overviewWithWeather = if (tripId == null) overview else combine(
        overview,
        weatherRepository.observeForecast(tripId).catch { emit(null) },
        weatherRefresh,
    ) { state, forecast, refresh ->
        if (state !is TripOverviewUiState.Content) return@combine state
        val trip = state.trip
        // Trip edits can invalidate a previously saved forecast or remove some of its dates.
        val relevantForecast = forecast?.takeIf { it.destination == trip.destination }?.let { saved ->
            val days = saved.days.filter { it.date in trip.startDate..trip.endDate }
            saved.copy(days = days).takeIf { days.isNotEmpty() }
        }
        val status = when {
            refresh?.second == TripWeatherStatus.Refreshing -> TripWeatherStatus.Refreshing
            refresh?.first == trip -> refresh.second
            else -> TripWeatherStatus.Idle
        }
        state.copy(weather = TripWeatherUiState(relevantForecast, status))
    }

    val uiState: StateFlow<TripOverviewUiState> = overviewWithWeather.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = if (tripId == null) TripOverviewUiState.Unavailable else TripOverviewUiState.Loading,
    )

    fun refreshWeather() {
        val trip = (uiState.value as? TripOverviewUiState.Content)?.trip ?: return
        if (weatherRefresh.value?.second == TripWeatherStatus.Refreshing) return

        weatherRefresh.value = trip to TripWeatherStatus.Refreshing
        viewModelScope.launch {
            val status = try {
                when (weatherRepository.refresh(trip)) {
                    ForecastRefreshResult.Updated -> TripWeatherStatus.Idle
                    ForecastRefreshResult.DestinationNotFound -> TripWeatherStatus.DestinationNotFound
                    ForecastRefreshResult.OutsideForecastWindow -> TripWeatherStatus.OutsideForecastWindow
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                TripWeatherStatus.Failed
            }
            weatherRefresh.value = trip to status
        }
    }
}
