package com.shruti.wanderstow.ui.trips.readiness

import com.shruti.wanderstow.maps.OfflineMapState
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
    val mapStatus: OfflineMapStatus? = null,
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
    map: OfflineMapState? = null,
): TripOfflineReadinessUiState {
    val relevantForecast = forecast?.forTrip(trip)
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
    ).let {
        if (map == null) it else it.withMap(map, savedPlaces, preparedPlaces?.takeIf { pack ->
            pack.destination == trip.destination
        })
    }
}

internal fun TripOfflineReadinessUiState.withMap(
    map: OfflineMapState,
    places: List<SavedPlace>?,
    destination: PreparedPlaces?,
): TripOfflineReadinessUiState {
    val latitude = destination?.destinationLatitude
    val longitude = destination?.destinationLongitude
    val region = map.region ?: return copy(mapStatus = map.status)
    val outside = latitude != null && longitude != null && !region.contains(latitude, longitude)
    return copy(
        mapStatus = map.status,
        destinationCoverage = if (outside) MapCoverage.Outside else MapCoverage.Inside,
        savedPlacesOutsideMap = places?.count { !region.contains(it.latitude, it.longitude) },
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
