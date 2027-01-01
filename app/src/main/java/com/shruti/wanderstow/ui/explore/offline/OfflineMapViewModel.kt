package com.shruti.wanderstow.ui.explore.offline

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.maps.OfflineMapRepository
import com.shruti.wanderstow.maps.OfflineMapState
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class OfflineMapViewModel @Inject constructor(
    private val repository: OfflineMapRepository,
    trips: TripRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { runCatching { UUID.fromString(it) }.getOrNull() }
    private val trip = (tripId?.let(trips::observeActiveTrip) ?: flowOf(null))
        .stateIn(viewModelScope, SharingStarted.Lazily, null)
    val map = trip.flatMapLatest { it?.let(repository::observe) ?: flowOf(OfflineMapState()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OfflineMapState())

    private var downloadJob: Job? = null

    fun download() {
        val current = trip.value ?: return
        if (downloadJob?.isActive == true) return
        downloadJob = viewModelScope.launch { repository.downloadForTrip(current) }
    }

    fun pause() {
        downloadJob?.cancel()
        trip.value?.let(repository::pause)
    }
}
