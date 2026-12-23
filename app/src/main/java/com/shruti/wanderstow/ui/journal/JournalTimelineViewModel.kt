package com.shruti.wanderstow.ui.journal

import android.database.SQLException
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.journal.data.JournalPhotoStore
import com.shruti.wanderstow.journal.data.JournalRepository
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val DRAFT_KEY = "journalNoteDraft"
private const val BODY_KEY = "body"
private const val LOCATION_KEY = "location"
private const val PHOTOS_KEY = "photos"

@HiltViewModel
internal class JournalTimelineViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val journal: JournalRepository,
    private val photos: JournalPhotoStore,
    trips: TripRepository,
) : ViewModel() {
    private val tripId = UUID.fromString(requireNotNull(savedState.get<String>(TRIP_ID_ARGUMENT)))
    private val mutableComposer = MutableStateFlow(
        when (val restored = savedState.get<Any>(DRAFT_KEY)) {
            is Bundle -> JournalComposerUiState(
                body = restored.getString(BODY_KEY).orEmpty(),
                locationTag = restored.getString(LOCATION_KEY).orEmpty(),
                photoIds = restored.getStringArrayList(PHOTOS_KEY).orEmpty().map(UUID::fromString),
            )
            is String -> JournalComposerUiState(body = restored)
            else -> null
        },
    )
    val composer = mutableComposer.asStateFlow()

    val uiState: StateFlow<JournalTimelineUiState> =
        combine(trips.tripLists, journal.observeNotes(tripId)) { lists, notes ->
            val trip = lists.active.firstOrNull { it.id == tripId }
                ?: lists.archived.firstOrNull { it.id == tripId }
            if (trip == null) JournalTimelineUiState.Unavailable
            else JournalTimelineUiState.Content(trip, notes)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JournalTimelineUiState.Loading)

    fun openComposer() {
        if (uiState.value is JournalTimelineUiState.Content && composer.value == null) {
            updateComposer(JournalComposerUiState())
        }
    }

    fun changeBody(body: String) {
        val current = composer.value ?: return
        if (!current.busy) updateComposer(current.copy(body = body, status = JournalComposerStatus.Idle))
    }

    fun changeLocationTag(locationTag: String) {
        val current = composer.value ?: return
        if (!current.busy) updateComposer(current.copy(locationTag = locationTag, status = JournalComposerStatus.Idle))
    }

    fun addPhoto(uri: Uri?) {
        val current = composer.value ?: return
        if (uri == null || current.busy || current.photoIds.size >= MAX_JOURNAL_PHOTOS) return
        updateComposer(current.copy(status = JournalComposerStatus.Importing))
        viewModelScope.launch {
            val id = try {
                photos.importDraft(uri)
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            }
            updateComposer(
                if (id == null) current.copy(status = JournalComposerStatus.ImportFailed)
                else current.copy(photoIds = current.photoIds + id, status = JournalComposerStatus.Idle),
            )
        }
    }

    fun removePhoto(id: UUID) {
        val current = composer.value ?: return
        if (current.busy || id !in current.photoIds) return
        updateComposer(current.copy(photoIds = current.photoIds - id, status = JournalComposerStatus.Idle))
        viewModelScope.launch { photos.discardDrafts(listOf(id)) }
    }

    fun closeComposer() {
        val current = composer.value ?: return
        if (current.busy) return
        updateComposer(null)
        viewModelScope.launch { photos.discardDrafts(current.photoIds) }
    }

    fun saveNote() {
        val current = composer.value ?: return
        if (!current.canSave || uiState.value !is JournalTimelineUiState.Content) return
        updateComposer(current.copy(status = JournalComposerStatus.Saving))

        viewModelScope.launch {
            try {
                journal.addNote(tripId, current.body, Instant.now(), current.locationTag, current.photoIds)
                updateComposer(null)
            } catch (_: SQLException) {
                updateComposer(current.copy(status = JournalComposerStatus.SaveFailed))
            } catch (_: IOException) {
                updateComposer(current.copy(status = JournalComposerStatus.SaveFailed))
            }
        }
    }

    suspend fun loadPhoto(id: UUID, draft: Boolean): Bitmap? = photos.loadPreview(id, draft)

    private fun updateComposer(value: JournalComposerUiState?) {
        mutableComposer.value = value
        savedState[DRAFT_KEY] = value?.let { draft ->
            Bundle().apply {
                putString(BODY_KEY, draft.body)
                putString(LOCATION_KEY, draft.locationTag)
                putStringArrayList(PHOTOS_KEY, ArrayList(draft.photoIds.map(UUID::toString)))
            }
        }
    }
}
