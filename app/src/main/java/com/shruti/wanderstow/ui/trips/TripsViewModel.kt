package com.shruti.wanderstow.ui.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.trips.cover.TripCoverRepository
import com.shruti.wanderstow.trips.data.TripLists
import com.shruti.wanderstow.trips.data.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
internal class TripsViewModel @Inject constructor(
    repository: TripRepository,
    private val covers: TripCoverRepository,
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
}
