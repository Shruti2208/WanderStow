package com.shruti.wanderstow.offline.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
internal abstract class PlacesPackDao {
    @Transaction
    @Query("SELECT * FROM places_packs WHERE tripId = :tripId")
    abstract fun observe(tripId: String): Flow<PlacesPackSnapshot?>

    @Upsert
    protected abstract suspend fun save(pack: PlacesPackEntity)

    @Query("DELETE FROM downloaded_amenities WHERE tripId = :tripId")
    protected abstract suspend fun deleteAmenities(tripId: String)

    @Insert
    protected abstract suspend fun insertAmenities(amenities: List<DownloadedAmenityEntity>)

    @Transaction
    open suspend fun replace(pack: PlacesPackEntity, amenities: List<DownloadedAmenityEntity>) {
        // Readers see the new timestamp and its matching results together, even for an empty successful lookup.
        save(pack)
        deleteAmenities(pack.tripId)
        insertAmenities(amenities)
    }
}
