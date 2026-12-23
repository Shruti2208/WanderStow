package com.shruti.wanderstow.journey.data

import java.time.Instant
import javax.inject.Inject

internal class JourneyRepository @Inject constructor(private val dao: JourneyDao) {
    val latest = dao.observeLatest()
    val savedJourneys = dao.observeSavedJourneys()

    fun observeSavedJourney(id: Long) = dao.observeSavedJourney(id)

    suspend fun renameSavedJourney(id: Long, input: String): Boolean {
        val name = normalizedJourneyName(input) ?: return false
        return dao.renameSavedJourney(id, name) == 1
    }

    suspend fun deleteSavedJourney(id: Long) = dao.deleteSavedJourney(id) == 1

    suspend fun loadSavedJourneyPoints() = dao.loadSavedJourneyPoints()

    suspend fun importJourneys(journeys: List<JourneyWithPoints>) = dao.insertImportedJourneys(journeys)

    suspend fun startOrResume(id: Long?) = dao.startOrResume(id, Instant.now().toEpochMilli())

    suspend fun savePoint(point: JourneyPointEntity, elapsed: Long) = dao.savePoint(point, elapsed)

    suspend fun checkpoint(id: Long, elapsed: Long) = dao.checkpoint(id, elapsed)

    suspend fun finishInterrupted(id: Long) = dao.finish(id, Instant.now().toEpochMilli())

    suspend fun stop(id: Long, elapsed: Long) = dao.stop(id, elapsed, Instant.now().toEpochMilli())
}
