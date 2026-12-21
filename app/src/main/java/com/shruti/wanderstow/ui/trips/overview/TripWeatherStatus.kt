package com.shruti.wanderstow.ui.trips.overview

internal enum class TripWeatherStatus {
    Idle,
    Refreshing,
    DestinationNotFound,
    OutsideForecastWindow,
    Failed,
}
