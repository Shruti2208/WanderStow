package com.shruti.wanderstow.itinerary.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface ItineraryItemRepositoryModule {
    @Binds
    @Singleton
    fun bindItineraryItemRepository(
        implementation: ItineraryItemRepositoryImpl,
    ): ItineraryItemRepository
}
