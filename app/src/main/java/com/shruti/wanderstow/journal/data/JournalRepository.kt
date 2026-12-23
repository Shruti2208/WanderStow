package com.shruti.wanderstow.journal.data

import com.shruti.wanderstow.journal.JournalNote
import com.shruti.wanderstow.journal.data.local.JournalNoteDao
import com.shruti.wanderstow.journal.data.local.JournalNoteEntity
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
internal class JournalRepository @Inject constructor(
    private val notes: JournalNoteDao,
    private val photoStore: JournalPhotoStore,
) {
    private val saveLock = Mutex()
    private var checkedForOrphans = false

    fun observeNotes(tripId: UUID): Flow<List<JournalNote>> =
        notes.observeForTrip(tripId.toString())
            .onStart { withContext(Dispatchers.IO) { saveLock.withLock { cleanOrphans() } } }
            .map { rows ->
                rows.map { (note, photos) ->
                    JournalNote(
                        note.id,
                        note.body,
                        Instant.ofEpochMilli(note.createdAtMillis),
                        note.locationTag,
                        photos.sortedBy { it.position }.map { UUID.fromString(it.id) },
                    )
                }
            }

    suspend fun addNote(
        tripId: UUID,
        body: String,
        createdAt: Instant,
        locationTag: String? = null,
        draftPhotoIds: List<UUID> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        val trimmed = body.trim()
        require(trimmed.isNotEmpty() || draftPhotoIds.isNotEmpty())
        val tag = locationTag?.trim()?.ifEmpty { null }
        saveLock.withLock {
            cleanOrphans()
            val savedPhotoIds = draftPhotoIds.map { UUID.randomUUID() }
            var committed = false
            try {
                draftPhotoIds.zip(savedPhotoIds).forEach { (draftId, savedId) ->
                    ensureActive()
                    photoStore.copyToSaved(draftId, savedId)
                }
                ensureActive()
                withContext(NonCancellable) {
                    notes.insert(
                        JournalNoteEntity(tripId.toString(), trimmed, createdAt.toEpochMilli(), locationTag = tag),
                        savedPhotoIds.map(UUID::toString),
                    )
                    committed = true
                    photoStore.discardDrafts(draftPhotoIds)
                }
            } finally {
                if (!committed) savedPhotoIds.forEach(photoStore::deleteSaved)
            }
        }
    }

    private suspend fun cleanOrphans() {
        if (checkedForOrphans) return
        photoStore.deleteUnreferencedSaved(notes.savedPhotoIds().toSet())
        checkedForOrphans = true
    }
}
