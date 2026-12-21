package com.shruti.wanderstow.weather

internal enum class TripWeatherStatus {
    Idle,
    Refreshing,
    DestinationNotFound,
    OutsideForecastWindow,
    Failed,
}
