package com.shruti.wanderstow.offline.data

import com.shruti.wanderstow.offline.data.local.PreparationCheckpointDao
import com.shruti.wanderstow.offline.data.local.PreparationCheckpointEntity
import com.shruti.wanderstow.trips.Trip
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class PreparationCheckpointRepository @Inject constructor(private val checkpoints: PreparationCheckpointDao) {
    fun observe(tripId: UUID): Flow<PreparationCheckpoint?> = checkpoints.observe(tripId.toString()).map { checkpoint ->
        checkpoint?.let {
            PreparationCheckpoint(
                tripId = UUID.fromString(it.tripId),
                destination = it.destination,
                startDate = LocalDate.ofEpochDay(it.startEpochDay),
                endDate = LocalDate.ofEpochDay(it.endEpochDay),
                attemptId = UUID.fromString(it.attemptId),
                startedAt = Instant.ofEpochMilli(it.startedAtMillis),
                weatherDownloaded = it.weatherDownloaded,
                placesDownloaded = it.placesDownloaded,
                status = it.status,
            )
        }
    }

    suspend fun start(trip: Trip, weatherDownloaded: Boolean, placesDownloaded: Boolean): UUID {
        val attemptId = UUID.randomUUID()
        checkpoints.start(
            PreparationCheckpointEntity(
                trip.id.toString(), trip.destination, trip.startDate.toEpochDay(), trip.endDate.toEpochDay(),
                attemptId.toString(), Instant.now().toEpochMilli(), weatherDownloaded, placesDownloaded,
                PreparationCheckpointStatus.InProgress,
            ),
        )
        return attemptId
    }

    suspend fun saveProgress(
        tripId: UUID,
        attemptId: UUID,
        weatherDownloaded: Boolean,
        placesDownloaded: Boolean,
        status: PreparationCheckpointStatus,
    ) {
        // A cancelled or superseded screen can only update the attempt it started.
        val written = checkpoints.saveProgress(
            tripId.toString(), attemptId.toString(), weatherDownloaded, placesDownloaded, status,
        )
        check(written == 1) { "Preparation attempt is no longer current" }
    }
}
