package com.shruti.wanderstow.ui.packing.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.packing.data.PackingListItemRepository
import com.shruti.wanderstow.ui.packing.PACKING_ITEM_ID_ARGUMENT
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
internal class PackingItemFormViewModel @Inject constructor(
    private val repository: PackingListItemRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val tripId = savedStateHandle.get<String>(TRIP_ID_ARGUMENT)?.let { argument ->
        runCatching { UUID.fromString(argument) }.getOrNull()
    }
    private val editArgument = savedStateHandle.get<String>(PACKING_ITEM_ID_ARGUMENT)
    private val itemId = if (editArgument != null) {
        runCatching { UUID.fromString(editArgument) }.getOrNull()
    } else {
        savedStateHandle.get<String>(DRAFT_ITEM_ID)?.let(UUID::fromString)
            ?: UUID.randomUUID().also { savedStateHandle[DRAFT_ITEM_ID] = it.toString() }
    }

    private val mutableState = MutableStateFlow(
        PackingItemFormUiState(
            isEditing = editArgument != null,
            name = savedStateHandle.get<String>(NAME).orEmpty(),
            quantityInput = savedStateHandle.get<String>(QUANTITY) ?: "1",
            status = when {
                tripId == null || itemId == null -> PackingItemFormStatus.Unavailable
                editArgument != null -> PackingItemFormStatus.Loading
                else -> PackingItemFormStatus.Editing
            },
        ),
    )
    val uiState = mutableState.asStateFlow()

    init {
        if (mutableState.value.status == PackingItemFormStatus.Loading) loadItem()
    }

    fun retryLoad() {
        if (mutableState.value.status != PackingItemFormStatus.LoadFailed) return
        mutableState.value = mutableState.value.copy(status = PackingItemFormStatus.Loading)
        loadItem()
    }

    fun setName(name: String) = updateDraft { it.copy(name = name) }

    fun setQuantity(quantity: String) = updateDraft { it.copy(quantityInput = quantity) }

    fun save() {
        val trip = tripId ?: return
        val id = itemId ?: return
        val draft = mutableState.value
        if (!draft.canEdit) return

        val name = draft.name.trim()
        val quantity = draft.quantity
        if (name.isBlank() || quantity == null) {
            mutableState.value = draft.copy(showValidation = true)
            return
        }

        runWrite(PackingItemFormStatus.Saving, PackingItemFormStatus.SaveFailed) {
            if (draft.isEditing) {
                if (repository.updateItem(trip, id, name, quantity)) PackingItemFormStatus.Saved
                else PackingItemFormStatus.Unavailable
            } else {
                repository.createItem(PackingListItem(id, trip, name, quantity))
                PackingItemFormStatus.Saved
            }
        }
    }

    fun delete() {
        val trip = tripId ?: return
        val id = itemId ?: return
        val draft = mutableState.value
        if (!draft.isEditing || !draft.canEdit) return

        runWrite(PackingItemFormStatus.Deleting, PackingItemFormStatus.DeleteFailed) {
            if (repository.deleteItem(trip, id)) PackingItemFormStatus.Deleted
            else PackingItemFormStatus.Unavailable
        }
    }

    private fun runWrite(
        inProgress: PackingItemFormStatus,
        failure: PackingItemFormStatus,
        operation: suspend () -> PackingItemFormStatus,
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

    private fun loadItem() {
        val trip = tripId ?: return
        val id = itemId ?: return
        viewModelScope.launch {
            val draft = mutableState.value
            val item = try {
                repository.getItem(trip, id)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.value = draft.copy(status = PackingItemFormStatus.LoadFailed)
                return@launch
            }
            if (item == null) {
                mutableState.value = draft.copy(status = PackingItemFormStatus.Unavailable)
                return@launch
            }

            val ready = draft.copy(status = PackingItemFormStatus.Editing)
            if (savedStateHandle.get<Boolean>(DRAFT_LOADED) != true) {
                storeDraft(ready.copy(name = item.name, quantityInput = item.quantity.toString()))
                savedStateHandle[DRAFT_LOADED] = true
            } else {
                mutableState.value = ready
            }
        }
    }

    private fun updateDraft(transform: (PackingItemFormUiState) -> PackingItemFormUiState) {
        val current = mutableState.value
        if (!current.canEdit) return
        storeDraft(transform(current).copy(status = PackingItemFormStatus.Editing))
    }

    private fun storeDraft(draft: PackingItemFormUiState) {
        savedStateHandle[NAME] = draft.name
        savedStateHandle[QUANTITY] = draft.quantityInput
        mutableState.value = draft
    }

    private companion object {
        const val DRAFT_ITEM_ID = "item_id"
        const val DRAFT_LOADED = "draft_loaded"
        const val NAME = "name"
        const val QUANTITY = "quantity"
    }
}
