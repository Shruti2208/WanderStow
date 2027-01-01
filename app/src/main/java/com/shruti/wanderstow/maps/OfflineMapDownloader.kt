package com.shruti.wanderstow.maps

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import kotlinx.coroutines.flow.Flow

internal interface OfflineMapDownloader {
    fun observe(trip: Trip): Flow<OfflineMapState>
    suspend fun downloadForTrip(trip: Trip, destination: PlaceSearchResult? = null)
}

@Module
@InstallIn(SingletonComponent::class)
internal interface OfflineMapDownloadModule {
    @Binds
    fun bindDownloader(repository: OfflineMapRepository): OfflineMapDownloader
}
