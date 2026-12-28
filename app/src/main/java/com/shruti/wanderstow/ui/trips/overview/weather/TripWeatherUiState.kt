package com.shruti.wanderstow.ui.trips.overview.weather

import com.shruti.wanderstow.ui.trips.readiness.isStale
import com.shruti.wanderstow.weather.TripWeatherStatus
import com.shruti.wanderstow.weather.data.CachedForecast
import java.time.Instant

internal data class TripWeatherUiState(
    val forecast: CachedForecast? = null,
    val status: TripWeatherStatus = TripWeatherStatus.Idle,
) {
    fun isStale(now: Instant): Boolean = forecast?.isStale(now) == true
}
