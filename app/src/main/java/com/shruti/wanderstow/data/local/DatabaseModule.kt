package com.shruti.wanderstow.data.local

import android.content.Context
import androidx.room.Room
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemDao
import com.shruti.wanderstow.journal.data.local.JournalNoteDao
import com.shruti.wanderstow.journey.data.JourneyDao
import com.shruti.wanderstow.offline.data.local.PlacesPackDao
import com.shruti.wanderstow.offline.data.local.PreparationCheckpointDao
import com.shruti.wanderstow.packing.data.local.PackingListItemDao
import com.shruti.wanderstow.places.data.local.SavedPlaceDao
import com.shruti.wanderstow.trips.data.local.TripDao
import com.shruti.wanderstow.weather.data.local.ForecastDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WanderStowDatabase =
        Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()

    @Provides
    fun provideTripDao(database: WanderStowDatabase): TripDao = database.tripDao()

    @Provides
    fun provideItineraryItemDao(database: WanderStowDatabase): ItineraryItemDao =
        database.itineraryItemDao()

    @Provides
    fun providePackingListItemDao(database: WanderStowDatabase): PackingListItemDao =
        database.packingListItemDao()

    @Provides
    fun provideSavedPlaceDao(database: WanderStowDatabase): SavedPlaceDao = database.savedPlaceDao()

    @Provides
    fun provideForecastDao(database: WanderStowDatabase): ForecastDao = database.forecastDao()

    @Provides
    fun providePlacesPackDao(database: WanderStowDatabase): PlacesPackDao = database.placesPackDao()

    @Provides
    fun provideJournalNoteDao(database: WanderStowDatabase): JournalNoteDao = database.journalNoteDao()

    @Provides
    fun provideJourneyDao(database: WanderStowDatabase): JourneyDao = database.journeyDao()

    @Provides
    fun providePreparationCheckpointDao(database: WanderStowDatabase): PreparationCheckpointDao =
        database.preparationCheckpointDao()
}
