package com.shruti.wanderstow.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemDao
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemEntity
import com.shruti.wanderstow.trips.data.local.TripDao
import com.shruti.wanderstow.trips.data.local.TripEntity

@Database(
    entities = [TripEntity::class, ItineraryItemEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
internal abstract class WanderStowDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun itineraryItemDao(): ItineraryItemDao
}
