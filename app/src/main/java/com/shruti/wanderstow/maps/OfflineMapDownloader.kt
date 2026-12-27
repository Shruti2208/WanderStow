package com.shruti.wanderstow.maps

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.StateFlow

internal interface OfflineMapDownloader {
    val status: StateFlow<OfflineMapStatus>
    suspend fun downloadForTrip()
}

@Module
@InstallIn(SingletonComponent::class)
internal interface OfflineMapDownloadModule {
    @Binds
    fun bindDownloader(repository: OfflineMapRepository): OfflineMapDownloader
}
