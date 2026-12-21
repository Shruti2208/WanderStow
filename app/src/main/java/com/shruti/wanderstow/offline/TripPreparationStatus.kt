package com.shruti.wanderstow.offline

internal enum class TripPreparationStatus {
    Idle,
    DownloadingWeather,
    DownloadingPlaces,
    Cancelling,
    Cancelled,
    Interrupted,
    Complete,
}
