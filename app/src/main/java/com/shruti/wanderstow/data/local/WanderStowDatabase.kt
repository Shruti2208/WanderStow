package com.shruti.wanderstow.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemDao
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemEntity
import com.shruti.wanderstow.journal.data.local.JournalNoteDao
import com.shruti.wanderstow.journal.data.local.JournalNoteEntity
import com.shruti.wanderstow.journal.data.local.JournalPhotoEntity
import com.shruti.wanderstow.journey.data.JourneyDao
import com.shruti.wanderstow.journey.data.JourneyEntity
import com.shruti.wanderstow.journey.data.JourneyPointEntity
import com.shruti.wanderstow.offline.data.local.DownloadedAmenityEntity
import com.shruti.wanderstow.offline.data.local.PlacesPackDao
import com.shruti.wanderstow.offline.data.local.PlacesPackEntity
import com.shruti.wanderstow.offline.data.local.PreparationCheckpointDao
import com.shruti.wanderstow.offline.data.local.PreparationCheckpointEntity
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
        PlacesPackEntity::class,
        DownloadedAmenityEntity::class,
        PreparationCheckpointEntity::class,
        JourneyEntity::class,
        JourneyPointEntity::class,
        JournalNoteEntity::class,
        JournalPhotoEntity::class,
    ],
    version = 14,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10),
        AutoMigration(from = 10, to = 11),
        AutoMigration(from = 11, to = 12),
        AutoMigration(from = 12, to = 13),
        AutoMigration(from = 13, to = 14),
    ],
)
internal abstract class WanderStowDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun itineraryItemDao(): ItineraryItemDao
    abstract fun packingListItemDao(): PackingListItemDao
    abstract fun savedPlaceDao(): SavedPlaceDao
    abstract fun forecastDao(): ForecastDao
    abstract fun placesPackDao(): PlacesPackDao
    abstract fun journalNoteDao(): JournalNoteDao
    abstract fun journeyDao(): JourneyDao
    abstract fun preparationCheckpointDao(): PreparationCheckpointDao
}
