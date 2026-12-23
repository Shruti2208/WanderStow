package com.shruti.wanderstow.journey.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JourneyDeleteTest {
    @Test
    fun deletesSavedRecordingsAndImportsWithTheirPointsAndKeepsAnUnfinishedJourney(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        try {
            val dao = database.journeyDao()
            val repository = JourneyRepository(dao)
            val earlier = requireNotNull(dao.startOrResume(null, now = 1_000))
            dao.savePoint(point(earlier.id), elapsed = 300)
            dao.stop(earlier.id, elapsed = 300, endedAt = 1_300)

            val recording = requireNotNull(dao.startOrResume(null, now = 2_000))
            dao.savePoint(point(recording.id), elapsed = 300)
            dao.stop(recording.id, elapsed = 300, endedAt = 2_300)

            val unfinished = requireNotNull(dao.startOrResume(null, now = 3_000))
            dao.savePoint(point(unfinished.id), elapsed = 300)
            repository.importJourneys(listOf(JourneyWithPoints(
                JourneyEntity(startedAtMillis = 500, endedAtMillis = 3_300, imported = true),
                listOf(point(0)),
            )))
            val imported = repository.savedJourneys.first().single { it.imported }

            assertFalse(repository.deleteSavedJourney(unfinished.id))
            assertTrue(repository.deleteSavedJourney(imported.id))
            assertTrue(repository.deleteSavedJourney(recording.id))
            assertFalse(repository.deleteSavedJourney(recording.id))

            assertNull(repository.observeSavedJourney(recording.id).first())
            assertNull(repository.observeSavedJourney(imported.id).first())
            assertEquals(listOf(earlier.id), repository.savedJourneys.first().map { it.id })
            assertEquals(unfinished.id, repository.latest.first()?.journey?.id)
            val remainingPointOwners = database.openHelper.readableDatabase
                .query("SELECT journeyId FROM journey_points ORDER BY id").use { cursor ->
                    buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) }
                }
            assertEquals(listOf(earlier.id, unfinished.id), remainingPointOwners)
        } finally {
            database.close()
        }
    }

    private fun point(journeyId: Long) =
        JourneyPointEntity(journeyId, segment = 0, recordedAtMillis = 1_000, latitude = 54.46, longitude = -3.02)
}
