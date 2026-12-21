package com.shruti.wanderstow.offline.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.shruti.wanderstow.offline.data.PreparationCheckpointStatus
import com.shruti.wanderstow.trips.data.local.TripEntity

@Entity(
    tableName = "trip_preparation",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class PreparationCheckpointEntity(
    @PrimaryKey val tripId: String,
    val destination: String,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val attemptId: String,
    val startedAtMillis: Long,
    val weatherDownloaded: Boolean,
    val placesDownloaded: Boolean,
    val status: PreparationCheckpointStatus,
)
