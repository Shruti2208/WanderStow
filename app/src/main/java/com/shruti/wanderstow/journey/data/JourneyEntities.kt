package com.shruti.wanderstow.journey.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "journeys")
internal data class JourneyEntity(
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null,
    val elapsedMillis: Long = 0,
    val segment: Int = 0,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(defaultValue = "0") val imported: Boolean = false,
    val name: String? = null,
)

@Entity(
    tableName = "journey_points",
    foreignKeys = [
        ForeignKey(
            entity = JourneyEntity::class,
            parentColumns = ["id"],
            childColumns = ["journeyId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("journeyId")],
)
internal data class JourneyPointEntity(
    val journeyId: Long,
    val segment: Int,
    val recordedAtMillis: Long?,
    val latitude: Double,
    val longitude: Double,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(defaultValue = "0") val recordedAtSubMillisNanos: Int = 0,
)

internal data class JourneyWithPoints(
    @Embedded val journey: JourneyEntity,
    @Relation(parentColumn = "id", entityColumn = "journeyId")
    val points: List<JourneyPointEntity>,
)

internal data class SavedJourneySummary(
    val id: Long,
    val startedAtMillis: Long,
    val elapsedMillis: Long,
    val endedAtMillis: Long,
    val imported: Boolean = false,
    val name: String? = null,
)

internal fun List<JourneyPointEntity>.recordedSegments(): List<List<JourneyPointEntity>> =
    sortedBy { it.id }.groupBy { it.segment }.values.toList()
