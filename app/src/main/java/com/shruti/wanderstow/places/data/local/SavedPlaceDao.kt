package com.shruti.wanderstow.places.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface SavedPlaceDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(place: SavedPlaceEntity): Long

    @Query("SELECT * FROM saved_places WHERE trip_id = :tripId AND id = :id")
    suspend fun findForTrip(tripId: String, id: String): SavedPlaceEntity?

    @Query(
        """
        UPDATE saved_places
        SET name = :name, latitude = :latitude, longitude = :longitude
        WHERE trip_id = :tripId AND id = :id
        """,
    )
    suspend fun updateForTrip(tripId: String, id: String, name: String, latitude: Double, longitude: Double): Int

    @Query("DELETE FROM saved_places WHERE trip_id = :tripId AND id = :id")
    suspend fun deleteForTrip(tripId: String, id: String): Int

    @Query(
        """
        SELECT * FROM saved_places
        WHERE trip_id = :tripId
        ORDER BY name COLLATE NOCASE ASC, id ASC
        """,
    )
    fun observePlacesForTrip(tripId: String): Flow<List<SavedPlaceEntity>>
}
