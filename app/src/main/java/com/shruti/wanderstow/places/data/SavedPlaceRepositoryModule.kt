package com.shruti.wanderstow.places.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface SavedPlaceRepositoryModule {
    @Binds
    @Singleton
    fun bindSavedPlaceRepository(implementation: SavedPlaceRepositoryImpl): SavedPlaceRepository
}
