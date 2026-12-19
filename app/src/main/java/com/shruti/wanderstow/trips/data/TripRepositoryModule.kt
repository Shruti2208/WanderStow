package com.shruti.wanderstow.trips.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface TripRepositoryModule {
    @Binds
    @Singleton
    fun bindTripRepository(implementation: TripRepositoryImpl): TripRepository
}
