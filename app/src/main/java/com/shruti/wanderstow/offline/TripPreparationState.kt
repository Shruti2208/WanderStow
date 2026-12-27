package com.shruti.wanderstow.offline

import com.shruti.wanderstow.offline.data.PreparationCheckpoint
import com.shruti.wanderstow.offline.data.PreparationCheckpointStatus
import com.shruti.wanderstow.offline.data.PreparedPlaces
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.weather.data.CachedForecast

internal data class TripPreparationState(
    val status: TripPreparationStatus = TripPreparationStatus.Idle,
    val weatherDownloaded: Boolean = false,
    val placesDownloaded: Boolean = false,
) {
    val isRunning: Boolean
        get() = status == TripPreparationStatus.DownloadingWeather ||
            status == TripPreparationStatus.DownloadingPlaces || status == TripPreparationStatus.DownloadingMap ||
            status == TripPreparationStatus.Cancelling

    val canRetry: Boolean
        get() = status == TripPreparationStatus.Cancelled || status == TripPreparationStatus.Interrupted ||
            (status == TripPreparationStatus.Complete && !(weatherDownloaded && placesDownloaded))
}

internal data class TripPreparationSnapshot(
    private val live: Pair<Trip, TripPreparationState>?,
    private val saved: PreparationCheckpoint?,
) {
    fun forTrip(trip: Trip, forecast: CachedForecast?, places: PreparedPlaces?): TripPreparationState =
        live?.second?.takeIf { it.isRunning || live.first == trip }
            ?: saved?.takeIf { it.matches(trip) }?.recover(forecast, places)
            ?: TripPreparationState()
}

private fun PreparationCheckpoint.recover(
    forecast: CachedForecast?,
    places: PreparedPlaces?,
): TripPreparationState {
    val interrupted = status == PreparationCheckpointStatus.InProgress
    // A component can commit its cache just before the process stops, before progress is saved.
    val weatherSaved = weatherDownloaded || (interrupted && forecast?.updatedAt?.let { it >= startedAt } == true)
    val placesSaved = placesDownloaded || (interrupted && places?.destination == destination &&
        places.preparedAt >= startedAt)
    val recoveredStatus = when {
        interrupted && !(weatherSaved && placesSaved) -> TripPreparationStatus.Interrupted
        status == PreparationCheckpointStatus.Cancelled -> TripPreparationStatus.Cancelled
        else -> TripPreparationStatus.Complete
    }
    return TripPreparationState(recoveredStatus, weatherSaved, placesSaved)
}
