package com.shruti.wanderstow.ui.trips.readiness

import com.shruti.wanderstow.maps.GrasmereRegion
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.offline.data.PreparedPlaces
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.weather.data.CachedForecast
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

internal data class TripOfflineReadinessUiState(
    val weather: Readiness = Readiness.NotSaved,
    val places: Readiness = Readiness.NotSaved,
    val destinationCoverage: MapCoverage = MapCoverage.Unknown,
    val savedPlacesOutsideMap: Int? = null,
) {
    fun isReady(mapStatus: OfflineMapStatus): Boolean =
        weather == Readiness.Ready && places == Readiness.Ready && mapStatus == OfflineMapStatus.Ready &&
            destinationCoverage == MapCoverage.Inside && savedPlacesOutsideMap == 0
}

internal enum class MapCoverage {
    Inside,
    Outside,
    Unknown,
}

internal fun tripOfflineReadiness(
    trip: Trip,
    forecast: CachedForecast?,
    preparedPlaces: PreparedPlaces?,
    savedPlaces: List<SavedPlace>?,
    now: Instant,
): TripOfflineReadinessUiState {
    val relevantForecast = forecast?.forTrip(trip)
    val preparedDestination = preparedPlaces?.takeIf { it.destination == trip.destination }
    val latitude = preparedDestination?.destinationLatitude
    val longitude = preparedDestination?.destinationLongitude
    val coverage = when {
        latitude != null && longitude != null ->
            if (GrasmereRegion.contains(latitude, longitude)) MapCoverage.Inside else MapCoverage.Outside
        else -> MapCoverage.Unknown
    }
    val weatherReadiness = when {
        forecast == null -> Readiness.NotSaved
        relevantForecast == null || relevantForecast.isStale(now) -> Readiness.Stale
        relevantForecast.days.distinctBy { it.date }.size < ChronoUnit.DAYS.between(trip.startDate, trip.endDate) + 1 ->
            Readiness.Partial
        else -> Readiness.Ready
    }
    return TripOfflineReadinessUiState(
        weather = weatherReadiness,
        places = preparedPlaces?.readiness(trip.destination, now) ?: Readiness.NotSaved,
        destinationCoverage = coverage,
        savedPlacesOutsideMap = savedPlaces?.count { !GrasmereRegion.contains(it.latitude, it.longitude) },
    )
}

internal fun CachedForecast.forTrip(trip: Trip): CachedForecast? =
    takeIf { destination == trip.destination }
        ?.let { saved -> saved.copy(days = saved.days.filter { it.date in trip.startDate..trip.endDate }) }
        ?.takeIf { it.days.isNotEmpty() }

internal fun CachedForecast.isStale(now: Instant): Boolean =
    Duration.between(updatedAt, now) >= Duration.ofHours(6)

private fun PreparedPlaces.readiness(destination: String, now: Instant): Readiness =
    if (this.destination != destination || Duration.between(preparedAt, now) >= Duration.ofDays(7)) {
        Readiness.Stale
    } else {
        Readiness.Ready
    }
