package com.shruti.wanderstow.packing.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PackingListItemDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: PackingListItemEntity): Long

    @Query("SELECT * FROM packing_list_items WHERE trip_id = :tripId AND id = :id")
    suspend fun findForTrip(tripId: String, id: String): PackingListItemEntity?

    @Query(
        """
        UPDATE packing_list_items
        SET name = :name, quantity = :quantity
        WHERE trip_id = :tripId AND id = :id
        """,
    )
    suspend fun updateForTrip(tripId: String, id: String, name: String, quantity: Int): Int

    @Query("DELETE FROM packing_list_items WHERE trip_id = :tripId AND id = :id")
    suspend fun deleteForTrip(tripId: String, id: String): Int

    @Query("UPDATE packing_list_items SET is_packed = :isPacked WHERE trip_id = :tripId AND id = :id")
    suspend fun setPackedForTrip(tripId: String, id: String, isPacked: Boolean): Int

    @Query(
        """
        SELECT * FROM packing_list_items
        WHERE trip_id = :tripId
        ORDER BY name COLLATE NOCASE ASC, id ASC
        """,
    )
    fun observeItemsForTrip(tripId: String): Flow<List<PackingListItemEntity>>
}
