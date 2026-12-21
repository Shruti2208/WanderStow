package com.shruti.wanderstow.weather.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
internal abstract class ForecastDao {
    @Query("SELECT * FROM trip_forecasts WHERE tripId = :tripId ORDER BY epochDay")
    abstract fun observeForTrip(tripId: String): Flow<List<ForecastEntity>>

    @Query("DELETE FROM trip_forecasts WHERE tripId = :tripId")
    protected abstract suspend fun deleteForTrip(tripId: String)

    @Insert
    protected abstract suspend fun insert(days: List<ForecastEntity>)

    @Transaction
    open suspend fun replace(tripId: String, days: List<ForecastEntity>) {
        // Keep the previous forecast if inserting the replacement fails.
        deleteForTrip(tripId)
        insert(days)
    }
}
