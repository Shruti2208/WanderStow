package com.shruti.wanderstow.trips.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface TripDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(trip: TripEntity): Long

    @Query(
        """
        UPDATE trips
        SET archived_at_epoch_second = :epochSecond, archived_at_nano = :nano
        WHERE id = :id AND archived_at_epoch_second IS NULL
        """,
    )
    suspend fun archiveActiveTrip(id: String, epochSecond: Long, nano: Int): Int

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun findById(id: String): TripEntity?

    @Query("SELECT * FROM trips WHERE id = :id AND archived_at_epoch_second IS NULL")
    fun observeActiveTrip(id: String): Flow<TripEntity?>

    @Query(
        """
        UPDATE trips
        SET name = :name, destination = :destination,
            start_date_epoch_day = :startDateEpochDay, end_date_epoch_day = :endDateEpochDay
        WHERE id = :id AND archived_at_epoch_second IS NULL
        """,
    )
    suspend fun updateActiveTrip(
        id: String,
        name: String,
        destination: String,
        startDateEpochDay: Long,
        endDateEpochDay: Long,
    ): Int

    @Query(
        """
        SELECT * FROM trips
        WHERE archived_at_epoch_second IS NULL
        ORDER BY start_date_epoch_day ASC, id ASC
        """,
    )
    fun observeActiveTrips(): Flow<List<TripEntity>>

    @Query(
        """
        SELECT * FROM trips
        WHERE archived_at_epoch_second IS NOT NULL
        ORDER BY archived_at_epoch_second DESC, archived_at_nano DESC, id ASC
        """,
    )
    fun observeArchivedTrips(): Flow<List<TripEntity>>

    @Query(
        """
        SELECT * FROM trips
        ORDER BY (archived_at_epoch_second IS NOT NULL),
            CASE WHEN archived_at_epoch_second IS NULL THEN start_date_epoch_day END,
            archived_at_epoch_second DESC, archived_at_nano DESC, id
        """,
    )
    fun observeTrips(): Flow<List<TripEntity>>
}
