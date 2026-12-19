package com.shruti.wanderstow.ui.itinerary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
internal class ItineraryViewModel @Inject constructor(
    private val repository: ItineraryItemRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { argument ->
        runCatching { UUID.fromString(argument) }.getOrNull()
    }

    private val reorderStatus = MutableStateFlow(ItineraryReorderStatus.Idle)

    val uiState: StateFlow<ItineraryUiState> = if (tripId == null) {
        MutableStateFlow<ItineraryUiState>(ItineraryUiState.Unavailable).asStateFlow()
    } else {
        repository.observeItemsForTrip(tripId)
            .combine<List<ItineraryItem>, ItineraryReorderStatus, ItineraryUiState>(reorderStatus) { items, status ->
                ItineraryUiState.Content(items, status)
            }
            .catch { emit(ItineraryUiState.Unavailable) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                initialValue = ItineraryUiState.Loading,
            )
    }

    fun moveItemBefore(date: LocalDate, id: UUID, beforeId: UUID) {
        val trip = tripId ?: return
        if (reorderStatus.value == ItineraryReorderStatus.Saving) return

        reorderStatus.value = ItineraryReorderStatus.Saving
        viewModelScope.launch {
            val moved = try {
                repository.moveItemBefore(trip, date, id, beforeId)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                false
            }
            reorderStatus.value = if (moved) ItineraryReorderStatus.Idle else ItineraryReorderStatus.Failed
        }
    }
}
