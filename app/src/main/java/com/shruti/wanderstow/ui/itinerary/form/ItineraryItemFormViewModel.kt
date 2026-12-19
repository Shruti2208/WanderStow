package com.shruti.wanderstow.ui.itinerary.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepository
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.ui.itinerary.ITINERARY_ITEM_ID_ARGUMENT
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
internal class ItineraryItemFormViewModel @Inject constructor(
    private val repository: ItineraryItemRepository,
    private val tripRepository: TripRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { argument ->
        runCatching { UUID.fromString(argument) }.getOrNull()
    }
    private val editArgument = savedStateHandle.get<String>(ITINERARY_ITEM_ID_ARGUMENT)
    private val itemId = if (editArgument != null) {
        runCatching { UUID.fromString(editArgument) }.getOrNull()
    } else {
        savedStateHandle.get<String>(DRAFT_ITEM_ID)?.let(UUID::fromString)
            ?: UUID.randomUUID().also { savedStateHandle[DRAFT_ITEM_ID] = it.toString() }
    }

    private val mutableState = MutableStateFlow(
        ItineraryItemFormUiState(
            isEditing = editArgument != null,
            title = savedStateHandle.get<String>(TITLE).orEmpty(),
            date = savedStateHandle.get<Long>(DATE)?.let(LocalDate::ofEpochDay),
            notes = savedStateHandle.get<String>(NOTES).orEmpty(),
            status = if (tripId == null || itemId == null) ItineraryItemFormStatus.Unavailable
            else ItineraryItemFormStatus.Loading,
        ),
    )
    val uiState = mutableState.asStateFlow()

    init {
        if (mutableState.value.status == ItineraryItemFormStatus.Loading) loadForm()
    }

    fun retryLoad() {
        if (mutableState.value.status != ItineraryItemFormStatus.LoadFailed) return
        mutableState.value = mutableState.value.copy(status = ItineraryItemFormStatus.Loading)
        loadForm()
    }

    fun setTitle(title: String) = updateDraft { it.copy(title = title) }

    fun setDate(date: LocalDate) = updateDraft { it.copy(date = date) }

    fun setNotes(notes: String) = updateDraft { it.copy(notes = notes) }

    fun save() {
        val trip = tripId ?: return
        val item = itemId ?: return
        val draft = mutableState.value
        if (!draft.canEdit) return

        val date = draft.date
        val title = draft.title.trim()
        if (title.isBlank() || date == null || draft.dateOutsideTrip) {
            mutableState.value = draft.copy(showValidation = true)
            return
        }

        val notes = draft.notes.trim().ifBlank { null }
        runWrite(ItineraryItemFormStatus.Saving, ItineraryItemFormStatus.SaveFailed) {
            if (draft.isEditing) {
                if (repository.updateItem(item, trip, date, title, notes)) ItineraryItemFormStatus.Saved
                else ItineraryItemFormStatus.Unavailable
            } else {
                repository.appendItem(item, trip, date, title, notes)
                ItineraryItemFormStatus.Saved
            }
        }
    }

    fun delete() {
        val trip = tripId ?: return
        val item = itemId ?: return
        val draft = mutableState.value
        if (!draft.isEditing || !draft.canEdit) return

        runWrite(ItineraryItemFormStatus.Deleting, ItineraryItemFormStatus.DeleteFailed) {
            if (repository.deleteItem(trip, item)) ItineraryItemFormStatus.Deleted
            else ItineraryItemFormStatus.Unavailable
        }
    }

    private fun runWrite(
        inProgress: ItineraryItemFormStatus,
        failure: ItineraryItemFormStatus,
        operation: suspend () -> ItineraryItemFormStatus,
    ) {
        val draft = mutableState.value
        mutableState.value = draft.copy(status = inProgress)
        viewModelScope.launch {
            val status = try {
                operation()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                failure
            }
            mutableState.value = draft.copy(status = status)
        }
    }

    private fun loadForm() {
        val trip = tripId ?: return
        val item = itemId ?: return
        viewModelScope.launch {
            val draft = mutableState.value
            try {
                val selectedTrip = tripRepository.getActiveTrip(trip)
                val saved = if (draft.isEditing) repository.getItem(trip, item) else null
                if (selectedTrip == null || (draft.isEditing && saved == null)) {
                    mutableState.value = draft.copy(status = ItineraryItemFormStatus.Unavailable)
                    return@launch
                }

                val loaded = draft.copy(
                    tripDates = selectedTrip.startDate..selectedTrip.endDate,
                    status = ItineraryItemFormStatus.Editing,
                )
                if (saved != null && savedStateHandle.get<Boolean>(DRAFT_LOADED) != true) {
                    storeDraft(loaded.copy(title = saved.title, date = saved.date, notes = saved.notes.orEmpty()))
                    savedStateHandle[DRAFT_LOADED] = true
                } else {
                    mutableState.value = loaded
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.value = draft.copy(status = ItineraryItemFormStatus.LoadFailed)
            }
        }
    }

    private fun updateDraft(transform: (ItineraryItemFormUiState) -> ItineraryItemFormUiState) {
        val current = mutableState.value
        if (!current.canEdit) return
        storeDraft(transform(current).copy(status = ItineraryItemFormStatus.Editing))
    }

    private fun storeDraft(draft: ItineraryItemFormUiState) {
        savedStateHandle[TITLE] = draft.title
        savedStateHandle[DATE] = draft.date?.toEpochDay()
        savedStateHandle[NOTES] = draft.notes
        mutableState.value = draft
    }

    private companion object {
        const val DRAFT_ITEM_ID = "item_id"
        const val DRAFT_LOADED = "draft_loaded"
        const val TITLE = "title"
        const val DATE = "date"
        const val NOTES = "notes"
    }
}
