package com.shruti.wanderstow.weather.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface WeatherRepositoryModule {
    @Binds
    fun bindWeatherRepository(implementation: WeatherRepositoryImpl): WeatherRepository
}
