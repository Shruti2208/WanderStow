package com.shruti.wanderstow.journal.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shruti.wanderstow.trips.data.local.TripEntity

@Entity(
    tableName = "journal_notes",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["trip_id", "created_at_millis"])],
)
internal data class JournalNoteEntity(
    @ColumnInfo(name = "trip_id") val tripId: String,
    val body: String,
    @ColumnInfo(name = "created_at_millis") val createdAtMillis: Long,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "location_tag") val locationTag: String? = null,
)
