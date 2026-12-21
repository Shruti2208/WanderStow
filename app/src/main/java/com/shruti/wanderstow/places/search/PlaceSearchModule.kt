package com.shruti.wanderstow.places.search

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface PlaceSearchModule {
    @Binds
    fun bindPlaceSearch(implementation: AndroidPlaceSearch): PlaceSearch
}
