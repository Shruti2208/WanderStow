package com.shruti.wanderstow.packing.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface PackingListItemRepositoryModule {
    @Binds
    @Singleton
    fun bindPackingListItemRepository(
        implementation: PackingListItemRepositoryImpl,
    ): PackingListItemRepository
}
