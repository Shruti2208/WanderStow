package com.shruti.wanderstow.ui.places.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.ui.places.SAVED_PLACE_ID_ARGUMENT
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
internal class SavedPlaceFormViewModel @Inject constructor(
    private val repository: SavedPlaceRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { argument ->
        runCatching { UUID.fromString(argument) }.getOrNull()
    }
    private val editArgument = savedStateHandle.get<String>(SAVED_PLACE_ID_ARGUMENT)
    private val placeId = if (editArgument != null) {
        runCatching { UUID.fromString(editArgument) }.getOrNull()
    } else {
        savedStateHandle.get<String>(DRAFT_PLACE_ID)?.let(UUID::fromString)
            ?: UUID.randomUUID().also { savedStateHandle[DRAFT_PLACE_ID] = it.toString() }
    }

    private val mutableState = MutableStateFlow(
        SavedPlaceFormUiState(
            isEditing = editArgument != null,
            name = savedStateHandle.get<String>(NAME).orEmpty(),
            latitudeInput = savedStateHandle.get<String>(LATITUDE).orEmpty(),
            longitudeInput = savedStateHandle.get<String>(LONGITUDE).orEmpty(),
            status = when {
                tripId == null || placeId == null -> SavedPlaceFormStatus.Unavailable
                editArgument != null -> SavedPlaceFormStatus.Loading
                else -> SavedPlaceFormStatus.Editing
            },
        ),
    )
    val uiState = mutableState.asStateFlow()

    init {
        if (mutableState.value.status == SavedPlaceFormStatus.Loading) loadPlace()
    }

    fun retryLoad() {
        if (mutableState.value.status != SavedPlaceFormStatus.LoadFailed) return
        mutableState.value = mutableState.value.copy(status = SavedPlaceFormStatus.Loading)
        loadPlace()
    }

    fun setName(name: String) = updateDraft { it.copy(name = name) }

    fun setLatitude(latitude: String) = updateDraft { it.copy(latitudeInput = latitude) }

    fun setLongitude(longitude: String) = updateDraft { it.copy(longitudeInput = longitude) }

    fun save() {
        val trip = tripId ?: return
        val id = placeId ?: return
        val draft = mutableState.value
        if (!draft.canEdit) return

        val name = draft.name.trim()
        val latitude = draft.latitude
        val longitude = draft.longitude
        if (name.isBlank() || latitude == null || longitude == null) {
            mutableState.value = draft.copy(showValidation = true)
            return
        }

        val place = SavedPlace(id = id, tripId = trip, name = name, latitude = latitude, longitude = longitude)
        runWrite(SavedPlaceFormStatus.Saving, SavedPlaceFormStatus.SaveFailed) {
            if (draft.isEditing) {
                if (repository.updatePlace(place)) SavedPlaceFormStatus.Saved else SavedPlaceFormStatus.Unavailable
            } else {
                repository.createPlace(place)
                SavedPlaceFormStatus.Saved
            }
        }
    }

    fun delete() {
        val trip = tripId ?: return
        val id = placeId ?: return
        val draft = mutableState.value
        if (!draft.isEditing || !draft.canEdit) return
        runWrite(SavedPlaceFormStatus.Deleting, SavedPlaceFormStatus.DeleteFailed) {
            if (repository.deletePlace(trip, id)) SavedPlaceFormStatus.Deleted else SavedPlaceFormStatus.Unavailable
        }
    }

    private fun runWrite(
        inProgress: SavedPlaceFormStatus,
        failure: SavedPlaceFormStatus,
        operation: suspend () -> SavedPlaceFormStatus,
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

    private fun loadPlace() {
        val trip = tripId ?: return
        val id = placeId ?: return
        viewModelScope.launch {
            val draft = mutableState.value
            val place = try {
                repository.getPlace(trip, id)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.value = draft.copy(status = SavedPlaceFormStatus.LoadFailed)
                return@launch
            }
            if (place == null) {
                mutableState.value = draft.copy(status = SavedPlaceFormStatus.Unavailable)
                return@launch
            }

            val ready = draft.copy(status = SavedPlaceFormStatus.Editing)
            if (savedStateHandle.get<Boolean>(DRAFT_LOADED) != true) {
                storeDraft(
                    ready.copy(
                        name = place.name,
                        latitudeInput = place.latitude.toBigDecimal().toPlainString(),
                        longitudeInput = place.longitude.toBigDecimal().toPlainString(),
                    ),
                )
                savedStateHandle[DRAFT_LOADED] = true
            } else {
                mutableState.value = ready
            }
        }
    }

    private fun updateDraft(transform: (SavedPlaceFormUiState) -> SavedPlaceFormUiState) {
        val current = mutableState.value
        if (!current.canEdit) return
        storeDraft(transform(current).copy(status = SavedPlaceFormStatus.Editing))
    }

    private fun storeDraft(draft: SavedPlaceFormUiState) {
        savedStateHandle[NAME] = draft.name
        savedStateHandle[LATITUDE] = draft.latitudeInput
        savedStateHandle[LONGITUDE] = draft.longitudeInput
        mutableState.value = draft
    }

    private companion object {
        const val DRAFT_PLACE_ID = "place_id"
        const val DRAFT_LOADED = "draft_loaded"
        const val NAME = "name"
        const val LATITUDE = "latitude"
        const val LONGITUDE = "longitude"
    }
}
