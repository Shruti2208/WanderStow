package com.shruti.wanderstow.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemDao
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemEntity
import com.shruti.wanderstow.packing.data.local.PackingListItemDao
import com.shruti.wanderstow.packing.data.local.PackingListItemEntity
import com.shruti.wanderstow.places.data.local.SavedPlaceDao
import com.shruti.wanderstow.places.data.local.SavedPlaceEntity
import com.shruti.wanderstow.trips.data.local.TripDao
import com.shruti.wanderstow.trips.data.local.TripEntity
import com.shruti.wanderstow.weather.data.local.ForecastDao
import com.shruti.wanderstow.weather.data.local.ForecastEntity

@Database(
    entities = [
        TripEntity::class,
        ItineraryItemEntity::class,
        PackingListItemEntity::class,
        SavedPlaceEntity::class,
        ForecastEntity::class,
    ],
    version = 6,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
    ],
)
internal abstract class WanderStowDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun itineraryItemDao(): ItineraryItemDao
    abstract fun packingListItemDao(): PackingListItemDao
    abstract fun savedPlaceDao(): SavedPlaceDao
    abstract fun forecastDao(): ForecastDao
}
