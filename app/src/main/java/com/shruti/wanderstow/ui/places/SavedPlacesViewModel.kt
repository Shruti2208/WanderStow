package com.shruti.wanderstow.ui.places

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
internal class SavedPlacesViewModel @Inject constructor(
    repository: SavedPlaceRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { argument ->
        runCatching { UUID.fromString(argument) }.getOrNull()
    }

    val uiState: StateFlow<SavedPlacesUiState> = if (tripId == null) {
        MutableStateFlow<SavedPlacesUiState>(SavedPlacesUiState.Unavailable).asStateFlow()
    } else {
        repository.observePlacesForTrip(tripId)
            .map<List<SavedPlace>, SavedPlacesUiState> { SavedPlacesUiState.Content(it) }
            .catch { emit(SavedPlacesUiState.Unavailable) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                initialValue = SavedPlacesUiState.Loading,
            )
    }
}
