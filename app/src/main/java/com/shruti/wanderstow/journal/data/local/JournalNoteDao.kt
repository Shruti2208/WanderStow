package com.shruti.wanderstow.journal.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
internal abstract class JournalNoteDao {
    @Transaction
    @Query(
        """
        SELECT * FROM journal_notes
        WHERE trip_id = :tripId
        ORDER BY created_at_millis DESC, id DESC
        """,
    )
    abstract fun observeForTrip(tripId: String): Flow<List<JournalNoteWithPhotos>>

    @Query("SELECT id FROM journal_photos")
    abstract suspend fun savedPhotoIds(): List<String>

    @Insert
    protected abstract suspend fun insertNote(note: JournalNoteEntity): Long

    @Insert
    protected abstract suspend fun insertPhotos(photos: List<JournalPhotoEntity>)

    @Transaction
    open suspend fun insert(note: JournalNoteEntity, photoIds: List<String>) {
        val noteId = insertNote(note)
        insertPhotos(photoIds.mapIndexed { position, id -> JournalPhotoEntity(id, noteId, position) })
    }
}
