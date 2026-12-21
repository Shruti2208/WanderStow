package com.shruti.wanderstow.offline.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.shruti.wanderstow.offline.data.PreparationCheckpointStatus
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PreparationCheckpointDao {
    @Query("SELECT * FROM trip_preparation WHERE tripId = :tripId")
    fun observe(tripId: String): Flow<PreparationCheckpointEntity?>

    @Upsert
    suspend fun start(checkpoint: PreparationCheckpointEntity)

    @Query(
        """
        UPDATE trip_preparation SET weatherDownloaded = :weatherDownloaded,
            placesDownloaded = :placesDownloaded, status = :status
        WHERE tripId = :tripId AND attemptId = :attemptId
        """,
    )
    suspend fun saveProgress(
        tripId: String,
        attemptId: String,
        weatherDownloaded: Boolean,
        placesDownloaded: Boolean,
        status: PreparationCheckpointStatus,
    ): Int
}
