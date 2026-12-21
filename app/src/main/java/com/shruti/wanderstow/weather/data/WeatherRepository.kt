package com.shruti.wanderstow.weather.data

import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.weather.DailyForecast
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

internal interface WeatherRepository {
    fun observeForecast(tripId: UUID): Flow<CachedForecast?>
    suspend fun refresh(trip: Trip): ForecastRefreshResult
}

internal data class CachedForecast(
    val destination: String,
    val resolvedPlace: String,
    val updatedAt: Instant,
    val days: List<DailyForecast>,
)

internal enum class ForecastRefreshResult {
    Updated,
    DestinationNotFound,
    OutsideForecastWindow,
}
