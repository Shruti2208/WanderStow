package com.shruti.wanderstow.ui.packing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.packing.data.PackingListItemRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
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
internal class PackingListViewModel @Inject constructor(
    private val repository: PackingListItemRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { argument ->
        runCatching { UUID.fromString(argument) }.getOrNull()
    }

    private val updateStatus = MutableStateFlow(PackingListUpdateStatus.Idle)

    val uiState: StateFlow<PackingListUiState> = if (tripId == null) {
        MutableStateFlow<PackingListUiState>(PackingListUiState.Unavailable).asStateFlow()
    } else {
        repository.observeItemsForTrip(tripId)
            .combine<List<PackingListItem>, PackingListUpdateStatus, PackingListUiState>(updateStatus) { items, status ->
                PackingListUiState.Content(items, status)
            }
            .catch { emit(PackingListUiState.Unavailable) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                initialValue = PackingListUiState.Loading,
            )
    }

    fun setPacked(id: UUID, isPacked: Boolean) {
        val trip = tripId ?: return
        if (updateStatus.value == PackingListUpdateStatus.Saving) return

        updateStatus.value = PackingListUpdateStatus.Saving
        viewModelScope.launch {
            val updated = try {
                repository.setPacked(trip, id, isPacked)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                false
            }
            updateStatus.value = if (updated) PackingListUpdateStatus.Idle else PackingListUpdateStatus.Failed
        }
    }
}
