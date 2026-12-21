package com.shruti.wanderstow.places.amenity

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface AmenityDiscoveryModule {
    @Binds
    fun bindAmenityDiscovery(implementation: OverpassAmenityDiscovery): AmenityDiscovery
}
