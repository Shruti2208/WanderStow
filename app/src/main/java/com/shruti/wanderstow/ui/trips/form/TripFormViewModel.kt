package com.shruti.wanderstow.ui.trips.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
internal class TripFormViewModel @Inject constructor(
    private val repository: TripRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val editArgument = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)
    private val isEditing = editArgument != null
    private val tripId = if (editArgument != null) {
        runCatching { UUID.fromString(editArgument) }.getOrNull()
    } else {
        savedStateHandle.get<String>(NEW_TRIP_ID)?.let(UUID::fromString)
            ?: UUID.randomUUID().also { savedStateHandle[NEW_TRIP_ID] = it.toString() }
    }
    private val needsPrefill = isEditing && savedStateHandle.get<Boolean>(DRAFT_LOADED) != true
    private val mutableState = MutableStateFlow(
        TripFormUiState(
            isEditing = isEditing,
            name = savedStateHandle.get<String>(NAME).orEmpty(),
            destination = savedStateHandle.get<String>(DESTINATION).orEmpty(),
            startDate = savedStateHandle.get<Long>(START_DAY)?.let(LocalDate::ofEpochDay),
            endDate = savedStateHandle.get<Long>(END_DAY)?.let(LocalDate::ofEpochDay),
            status = if (needsPrefill) TripFormStatus.Loading else TripFormStatus.Editing,
        ),
    )
    val uiState = mutableState.asStateFlow()

    init {
        if (needsPrefill) loadTrip()
    }

    fun retryLoad() {
        if (mutableState.value.status != TripFormStatus.LoadFailed) return
        mutableState.value = mutableState.value.copy(status = TripFormStatus.Loading)
        loadTrip()
    }

    fun setName(name: String) = updateDraft { it.copy(name = name) }

    fun setDestination(destination: String) = updateDraft { it.copy(destination = destination) }

    fun setStartDate(date: LocalDate) = updateDraft { draft ->
        draft.copy(
            startDate = date,
            endDate = draft.endDate?.takeIf { it.isAfter(date) },
        )
    }

    fun setEndDate(date: LocalDate) = updateDraft { it.copy(endDate = date) }

    fun save() {
        val draft = mutableState.value
        val id = tripId ?: return
        if (!draft.canEdit) return

        val startDate = draft.startDate
        val endDate = draft.endDate
        if (draft.name.isBlank() || draft.destination.isBlank() ||
            startDate == null || endDate == null ||
            draft.startDateIsTooEarly(LocalDate.now()) || draft.datesOutOfOrder
        ) {
            mutableState.value = draft.copy(showValidation = true)
            return
        }

        val trip = Trip(id, draft.name.trim(), draft.destination.trim(), startDate, endDate)
        runWrite(TripFormStatus.Saving, TripFormStatus.SaveFailed) {
            if (isEditing) {
                if (repository.updateActiveTrip(trip)) TripFormStatus.Saved
                else TripFormStatus.Unavailable
            } else {
                repository.createTrip(trip)
                TripFormStatus.Saved
            }
        }
    }

    fun archive() {
        val id = tripId ?: return
        if (!isEditing || !mutableState.value.canEdit) return

        val archivedAt = Instant.now()
        runWrite(TripFormStatus.Archiving, TripFormStatus.ArchiveFailed) {
            if (repository.archiveTrip(id, archivedAt)) TripFormStatus.Archived
            else TripFormStatus.Unavailable
        }
    }

    private fun runWrite(
        inProgress: TripFormStatus,
        failure: TripFormStatus,
        operation: suspend () -> TripFormStatus,
    ) {
        val draft = mutableState.value
        mutableState.value = draft.copy(status = inProgress)
        viewModelScope.launch {
            val result = try {
                operation()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                failure
            }
            mutableState.value = draft.copy(status = result)
        }
    }

    private fun loadTrip() {
        viewModelScope.launch {
            val trip = try {
                tripId?.let { repository.getActiveTrip(it) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(status = TripFormStatus.LoadFailed)
                return@launch
            }
            if (trip == null) {
                mutableState.value = mutableState.value.copy(status = TripFormStatus.Unavailable)
                return@launch
            }

            storeDraft(
                TripFormUiState(
                    isEditing = true,
                    name = trip.name,
                    destination = trip.destination,
                    startDate = trip.startDate,
                    endDate = trip.endDate,
                ),
            )
        }
    }

    private fun updateDraft(transform: (TripFormUiState) -> TripFormUiState) {
        val current = mutableState.value
        if (!current.canEdit) return
        storeDraft(transform(current).copy(status = TripFormStatus.Editing))
    }

    private fun storeDraft(draft: TripFormUiState) {
        savedStateHandle[NAME] = draft.name
        savedStateHandle[DESTINATION] = draft.destination
        savedStateHandle[START_DAY] = draft.startDate?.toEpochDay()
        savedStateHandle[END_DAY] = draft.endDate?.toEpochDay()
        savedStateHandle[DRAFT_LOADED] = true
        mutableState.value = draft
    }

    private companion object {
        const val NEW_TRIP_ID = "trip_id"
        const val NAME = "name"
        const val DESTINATION = "destination"
        const val START_DAY = "start_day"
        const val END_DAY = "end_day"
        const val DRAFT_LOADED = "draft_loaded"
    }
}
