package com.shruti.wanderstow.trips.cover

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface TripCoverRepositoryModule {
    @Binds
    @Singleton
    fun bindTripCoverRepository(implementation: TripCoverRepositoryImpl): TripCoverRepository
}
