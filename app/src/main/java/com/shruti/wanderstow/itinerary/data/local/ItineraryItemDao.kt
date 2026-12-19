package com.shruti.wanderstow.itinerary.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
internal abstract class ItineraryItemDao {
    @Insert
    abstract suspend fun insert(item: ItineraryItemEntity)

    @Query("SELECT * FROM itinerary_items WHERE id = :id")
    protected abstract suspend fun findById(id: String): ItineraryItemEntity?

    @Query("SELECT * FROM itinerary_items WHERE id = :id AND trip_id = :tripId")
    abstract suspend fun findForTrip(tripId: String, id: String): ItineraryItemEntity?

    @Query(
        """
        DELETE FROM itinerary_items
        WHERE id = :id AND trip_id = :tripId
          AND EXISTS (
              SELECT 1 FROM trips WHERE id = :tripId AND archived_at_epoch_second IS NULL
          )
        """,
    )
    abstract suspend fun deleteForTrip(tripId: String, id: String): Int

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM trips
            WHERE id = :tripId
              AND archived_at_epoch_second IS NULL
              AND :dateEpochDay BETWEEN start_date_epoch_day AND end_date_epoch_day
        )
        """,
    )
    protected abstract suspend fun canScheduleItem(tripId: String, dateEpochDay: Long): Boolean

    @Update
    protected abstract suspend fun update(item: ItineraryItemEntity): Int

    @Query(
        "SELECT MAX(position) FROM itinerary_items WHERE trip_id = :tripId AND date_epoch_day = :dateEpochDay",
    )
    protected abstract suspend fun lastPosition(tripId: String, dateEpochDay: Long): Int?

    @Transaction
    open suspend fun append(item: ItineraryItemEntity) {
        val saved = findById(item.id)
        if (saved != null) {
            check(saved == item.copy(position = saved.position)) { "A different itinerary item already uses this ID." }
            return
        }

        requireTripDate(item)
        insert(item.copy(position = nextPosition(item)))
    }

    @Transaction
    open suspend fun updateForTrip(item: ItineraryItemEntity): Boolean {
        val saved = findForTrip(item.tripId, item.id) ?: return false
        requireTripDate(item)
        val position = if (saved.dateEpochDay == item.dateEpochDay) saved.position else nextPosition(item)
        return update(item.copy(position = position)) == 1
    }

    @Query(
        """
        SELECT * FROM itinerary_items
        WHERE trip_id = :tripId AND date_epoch_day = :dateEpochDay
          AND EXISTS (
              SELECT 1 FROM trips WHERE id = :tripId AND archived_at_epoch_second IS NULL
          )
        ORDER BY position ASC, id ASC
        """,
    )
    protected abstract suspend fun itemsForDay(tripId: String, dateEpochDay: Long): List<ItineraryItemEntity>

    @Transaction
    open suspend fun moveItemBefore(tripId: String, dateEpochDay: Long, id: String, beforeId: String): Boolean {
        val items = itemsForDay(tripId, dateEpochDay).toMutableList()
        val index = items.indexOfFirst { it.id == id }
        // Use the visible neighbor as a precondition so a stale tap cannot undo a completed move.
        if (index <= 0 || items[index - 1].id != beforeId) return false

        val moved = items[index]
        items[index] = items[index - 1]
        items[index - 1] = moved
        items.forEachIndexed { position, item ->
            if (position != item.position) {
                check(update(item.copy(position = position)) == 1) { "The itinerary item could not be reordered." }
            }
        }
        return true
    }

    private suspend fun requireTripDate(item: ItineraryItemEntity) {
        require(canScheduleItem(item.tripId, item.dateEpochDay)) {
            "The item date must be within the active trip's dates."
        }
    }

    private suspend fun nextPosition(item: ItineraryItemEntity): Int {
        val last = lastPosition(item.tripId, item.dateEpochDay) ?: -1
        check(last < Int.MAX_VALUE) { "No itinerary positions remain for this date." }
        return last + 1
    }

    @Query(
        """
        SELECT * FROM itinerary_items
        WHERE trip_id = :tripId
        ORDER BY date_epoch_day ASC, position ASC, id ASC
        """,
    )
    abstract fun observeItemsForTrip(tripId: String): Flow<List<ItineraryItemEntity>>
}
