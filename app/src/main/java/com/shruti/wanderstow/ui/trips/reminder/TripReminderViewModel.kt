package com.shruti.wanderstow.ui.trips.reminder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.trips.reminder.TripReminderNotifications
import com.shruti.wanderstow.trips.reminder.TripReminderScheduler
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class TripReminderViewModel @Inject constructor(
    private val scheduler: TripReminderScheduler,
    private val notifications: TripReminderNotifications,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = UUID.fromString(requireNotNull(savedStateHandle.get<String>(TRIP_ID_ARGUMENT)))
    private val mutableState = MutableStateFlow(TripReminderUiState())
    val uiState = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            scheduler.observe(tripId)
                .catch { mutableState.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { at -> mutableState.update { it.copy(scheduledAt = at, isLoading = false) } }
        }
    }

    fun canPostNotifications() = notifications.canPost()

    fun schedule(at: Instant) = updateReminder { scheduler.schedule(tripId, at) }

    fun cancel() = updateReminder { scheduler.cancel(tripId) }

    private fun updateReminder(operation: suspend () -> Unit) {
        if (mutableState.value.isUpdating) return
        mutableState.update { it.copy(isUpdating = true, updateFailed = false) }
        viewModelScope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(updateFailed = true) }
            } finally {
                mutableState.update { it.copy(isUpdating = false) }
            }
        }
    }
}
