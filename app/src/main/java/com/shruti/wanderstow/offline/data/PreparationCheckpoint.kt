package com.shruti.wanderstow.offline.data

import com.shruti.wanderstow.trips.Trip
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

internal data class PreparationCheckpoint(
    val tripId: UUID,
    val destination: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val attemptId: UUID,
    val startedAt: Instant,
    val weatherDownloaded: Boolean,
    val placesDownloaded: Boolean,
    val status: PreparationCheckpointStatus,
) {
    fun matches(trip: Trip): Boolean =
        trip.id == tripId && trip.destination == destination && trip.startDate == startDate && trip.endDate == endDate
}

internal enum class PreparationCheckpointStatus {
    InProgress,
    Cancelled,
    Complete,
}
