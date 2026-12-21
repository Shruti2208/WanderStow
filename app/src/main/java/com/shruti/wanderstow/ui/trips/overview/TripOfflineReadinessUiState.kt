package com.shruti.wanderstow.ui.trips.overview

import com.shruti.wanderstow.offline.data.PreparedPlaces
import com.shruti.wanderstow.ui.trips.Readiness
import java.time.Duration
import java.time.Instant

internal data class TripOfflineReadinessUiState(
    val weather: Readiness = Readiness.NotSaved,
    val places: Readiness = Readiness.NotSaved,
)

internal fun PreparedPlaces.readiness(destination: String, now: Instant): Readiness =
    if (this.destination != destination || Duration.between(preparedAt, now) >= Duration.ofDays(7)) {
        Readiness.Stale
    } else {
        Readiness.Ready
    }
