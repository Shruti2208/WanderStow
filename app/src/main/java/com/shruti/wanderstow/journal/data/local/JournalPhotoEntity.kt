package com.shruti.wanderstow.journal.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "journal_photos",
    foreignKeys = [
        ForeignKey(
            entity = JournalNoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("note_id")],
)
internal data class JournalPhotoEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "note_id") val noteId: Long,
    val position: Int,
)

internal data class JournalNoteWithPhotos(
    @Embedded val note: JournalNoteEntity,
    @Relation(parentColumn = "id", entityColumn = "note_id") val photos: List<JournalPhotoEntity>,
)
