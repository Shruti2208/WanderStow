package com.shruti.wanderstow.ui.explore

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.maps.OfflineMapRepository
import com.shruti.wanderstow.maps.OfflineMapState
import com.shruti.wanderstow.maps.TripMapKey
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.amenity.AmenityDiscovery
import com.shruti.wanderstow.places.amenity.NearbyAmenity
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.places.search.PlaceSearch
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.places.search.PlaceSearchUnavailableException
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.ui.explore.map.ExploreMapPlacesUiState
import com.shruti.wanderstow.ui.explore.nearby.NearbyAmenitiesStatus
import com.shruti.wanderstow.ui.explore.nearby.NearbyAmenitiesUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class ExploreViewModel @Inject constructor(
    private val placeSearch: PlaceSearch,
    private val trips: TripRepository,
    private val savedPlaces: SavedPlaceRepository,
    private val savedStateHandle: SavedStateHandle,
    private val amenityDiscovery: AmenityDiscovery,
    private val offlineMaps: OfflineMapRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ExploreUiState(query = savedStateHandle[QUERY] ?: ""))
    val uiState = mutableState.asStateFlow()

    val mapFilter = savedStateHandle.getStateFlow(MAP_FILTER, MapPlaceFilter.All)

    fun selectMapFilter(filter: MapPlaceFilter) {
        savedStateHandle[MAP_FILTER] = filter
    }

    private val mapTripId = savedStateHandle.getStateFlow<String?>(MAP_TRIP_ID, null)

    private fun selectedMapTrip() = uiState.value.activeTrips?.firstOrNull { it.id.toString() == mapTripId.value }

    @OptIn(ExperimentalCoroutinesApi::class)
    val offlineMap = combine(mapTripId, uiState.map { it.activeTrips }.distinctUntilChanged()) { id, trips ->
        trips?.firstOrNull { it.id.toString() == id }
    }.distinctUntilChanged().flatMapLatest { it?.let(offlineMaps::observe) ?: flowOf(OfflineMapState()) }

    private val mapDownloads = mutableMapOf<TripMapKey, Job>()

    fun downloadOfflineMap() {
        val trip = selectedMapTrip() ?: return
        val key = TripMapKey(trip)
        if (mapDownloads[key]?.isActive == true) return
        mapDownloads[key] = viewModelScope.launch { offlineMaps.downloadForTrip(trip) }
    }

    fun pauseOfflineMap() {
        val trip = selectedMapTrip() ?: return
        mapDownloads.remove(TripMapKey(trip))?.cancel()
        offlineMaps.pause(trip)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val mapPlaces = combine(mapTripId, uiState.map { it.activeTrips }.distinctUntilChanged()) { id, activeTrips ->
        activeTrips?.firstOrNull { it.id.toString() == id }?.id
    }.distinctUntilChanged().flatMapLatest { tripId ->
        if (tripId == null) {
            flowOf(ExploreMapPlacesUiState())
        } else {
            savedPlaces.observePlacesForTrip(tripId)
                .map { ExploreMapPlacesUiState(tripId, it) }
                .onStart { emit(ExploreMapPlacesUiState(tripId, isLoading = true)) }
                .catch { emit(ExploreMapPlacesUiState(tripId, unavailable = true)) }
        }
    }

    private var searchJob: Job? = null
    private var nearbyJob: Job? = null

    init {
        if (mapFilter.value == MapPlaceFilter.Other) {
            selectMapFilter(MapPlaceFilter.All)
        }
        viewModelScope.launch {
            trips.activeTrips
                .catch { mutableState.update { it.copy(activeTrips = null, tripsUnavailable = true) } }
                .collect { activeTrips ->
                    val previous = mutableState.value
                    val tripId = previous.nearby.tripId
                    val selected = activeTrips.firstOrNull { it.id == tripId }
                    val oldDestination = previous.activeTrips?.firstOrNull { it.id == tripId }?.destination
                    val reset = tripId != null && (selected == null || selected.destination != oldDestination)
                    if (reset) nearbyJob?.cancel()
                    mutableState.update {
                        it.copy(
                            activeTrips = activeTrips,
                            nearby = if (reset) NearbyAmenitiesUiState(tripId = selected?.id) else it.nearby,
                        )
                    }
                }
        }
    }

    fun updateQuery(query: String) {
        if (query == mutableState.value.query) return
        searchJob?.cancel()
        savedStateHandle[QUERY] = query
        mutableState.update {
            it.copy(query = query, searchStatus = ExploreSearchStatus.Idle, results = emptyList(), savedToTrip = null)
        }
    }

    fun search() {
        val state = mutableState.value
        if (!state.canSearch) return

        mutableState.update {
            it.copy(searchStatus = ExploreSearchStatus.Searching, results = emptyList(), savedToTrip = null)
        }
        searchJob = viewModelScope.launch {
            try {
                val results = placeSearch.search(state.query.trim())
                mutableState.update { it.copy(searchStatus = ExploreSearchStatus.Results, results = results) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: PlaceSearchUnavailableException) {
                mutableState.update { it.copy(searchStatus = ExploreSearchStatus.Unavailable) }
            } catch (_: Exception) {
                mutableState.update { it.copy(searchStatus = ExploreSearchStatus.Failed) }
            }
        }
    }

    fun selectMapTrip(tripId: UUID) {
        savedStateHandle[MAP_TRIP_ID] = tripId.toString()
    }

    fun selectNearbyTrip(tripId: UUID) {
        if (tripId == mutableState.value.nearby.tripId) return
        nearbyJob?.cancel()
        mutableState.update { it.copy(nearby = NearbyAmenitiesUiState(tripId = tripId), savedToTrip = null) }
    }

    fun findAmenities() {
        val state = mutableState.value
        val trip = state.activeTrips?.firstOrNull { it.id == state.nearby.tripId } ?: return
        if (state.nearby.status == NearbyAmenitiesStatus.Searching) return

        updateNearby(NearbyAmenitiesStatus.Searching)
        nearbyJob = viewModelScope.launch {
            try {
                val destination = placeSearch.search(trip.destination).firstOrNull()
                if (destination == null) {
                    updateNearby(NearbyAmenitiesStatus.DestinationNotFound)
                } else {
                    updateNearby(NearbyAmenitiesStatus.Results, amenityDiscovery.findNear(destination))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: PlaceSearchUnavailableException) {
                updateNearby(NearbyAmenitiesStatus.DestinationNotFound)
            } catch (_: Exception) {
                updateNearby(NearbyAmenitiesStatus.Failed)
            }
        }
    }

    private fun updateNearby(status: NearbyAmenitiesStatus, results: List<NearbyAmenity> = emptyList()) {
        mutableState.update { it.copy(nearby = it.nearby.copy(status = status, results = results), savedToTrip = null) }
    }

    fun saveAmenity(amenity: NearbyAmenity, name: String) {
        val nearby = mutableState.value.nearby
        val tripId = nearby.tripId ?: return
        if (amenity !in nearby.results) return
        savePlace(SavedPlace(UUID.randomUUID(), tripId, name, amenity.latitude, amenity.longitude, amenity.type))
    }

    fun selectPlace(place: PlaceSearchResult) {
        mutableState.update { it.copy(selectedPlace = place, saveStatus = ExploreSaveStatus.Idle, savedToTrip = null) }
    }

    fun dismissTripPicker() {
        mutableState.update {
            if (it.saveStatus == ExploreSaveStatus.Saving) it
            else it.copy(selectedPlace = null, saveStatus = ExploreSaveStatus.Idle)
        }
    }

    fun saveToTrip(tripId: UUID) {
        val place = mutableState.value.selectedPlace ?: return
        savePlace(SavedPlace(UUID.randomUUID(), tripId, place.name, place.latitude, place.longitude))
    }

    private fun savePlace(place: SavedPlace) {
        if (mutableState.value.saveStatus == ExploreSaveStatus.Saving) return

        mutableState.update { it.copy(saveStatus = ExploreSaveStatus.Saving, savedToTrip = null) }
        viewModelScope.launch {
            try {
                val trip = trips.getActiveTrip(place.tripId)
                if (trip == null) {
                    mutableState.update { it.copy(saveStatus = ExploreSaveStatus.Failed) }
                    return@launch
                }
                savedPlaces.createPlace(place)
                mutableState.update {
                    it.copy(selectedPlace = null, saveStatus = ExploreSaveStatus.Idle, savedToTrip = trip.name)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(saveStatus = ExploreSaveStatus.Failed) }
            }
        }
    }

    private companion object {
        const val QUERY = "query"
        const val MAP_FILTER = "mapFilter"
        const val MAP_TRIP_ID = "mapTripId"
    }
}
