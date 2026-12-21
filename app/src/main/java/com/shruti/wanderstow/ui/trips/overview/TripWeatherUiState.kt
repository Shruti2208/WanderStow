package com.shruti.wanderstow.ui.trips.overview

import com.shruti.wanderstow.weather.TripWeatherStatus
import com.shruti.wanderstow.weather.data.CachedForecast
import java.time.Duration
import java.time.Instant

internal data class TripWeatherUiState(
    val forecast: CachedForecast? = null,
    val status: TripWeatherStatus = TripWeatherStatus.Idle,
) {
    fun isStale(now: Instant): Boolean =
        forecast != null && Duration.between(forecast.updatedAt, now) >= Duration.ofHours(6)
}
