package com.shruti.wanderstow.offline

internal enum class TripPreparationStatus {
    Idle,
    DownloadingWeather,
    DownloadingPlaces,
    DownloadingMap,
    Cancelling,
    Cancelled,
    Interrupted,
    Complete,
}
