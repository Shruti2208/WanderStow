package com.shruti.wanderstow.journey.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JourneyRecoveryTest {
    @Test
    fun reopeningDatabaseRecoversPointsAndElapsedTimeAndResumesInANewSegment(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "journey-recovery-${UUID.randomUUID()}.db"
        suspend fun <T> withDatabase(block: suspend (WanderStowDatabase) -> T): T {
            val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, name).build()
            return try {
                block(database)
            } finally {
                database.close()
            }
        }

        try {
            val firstPoint = withDatabase { database ->
                val dao = database.journeyDao()
                val journey = requireNotNull(dao.startOrResume(null, now = 1_000))
                val point = JourneyPointEntity(journey.id, journey.segment, 1_500, 54.46, -3.02)
                dao.savePoint(point, elapsed = 500)
                requireNotNull(dao.observeLatest().first()).points.single()
            }

            withDatabase { database ->
                val dao = database.journeyDao()
                val recovered = requireNotNull(dao.observeLatest().first())
                assertNull(recovered.journey.endedAtMillis)
                assertEquals(500L, recovered.journey.elapsedMillis)
                assertEquals(listOf(firstPoint), recovered.points)
                assertNull(dao.startOrResume(null, now = 10_000))

                val resumed = requireNotNull(dao.startOrResume(recovered.journey.id, now = 10_000))
                assertEquals(firstPoint.segment + 1, resumed.segment)
                val laterPoint = firstPoint.copy(
                    id = 0,
                    segment = resumed.segment,
                    recordedAtMillis = 10_500,
                    latitude = 54.47,
                )
                dao.savePoint(laterPoint, elapsed = 1_000)
                dao.stop(resumed.id, elapsed = 1_500, endedAt = 11_000)

                val saved = requireNotNull(dao.observeLatest().first())
                assertEquals(11_000L, saved.journey.endedAtMillis)
                assertEquals(1_500L, saved.journey.elapsedMillis)
                val points = saved.points.sortedBy { it.id }
                assertEquals(2, points.size)
                assertEquals(firstPoint, points.first())
                assertEquals(laterPoint, points.last().copy(id = 0))
                val next = requireNotNull(dao.startOrResume(null, now = 12_000))
                assertNotEquals(resumed.id, next.id)
                assertEquals(emptyList<JourneyPointEntity>(), dao.observeLatest().first()?.points)
                val historical = requireNotNull(dao.observeSavedJourney(resumed.id).first())
                assertEquals(points, historical.points.sortedBy { it.id })
                assertNull(dao.observeSavedJourney(next.id).first())
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun savedJourneysAreNewestFirstAndExcludeUnfinishedRecordings(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        try {
            val dao = database.journeyDao()
            val earlier = requireNotNull(dao.startOrResume(null, now = 1_000))
            dao.savePoint(JourneyPointEntity(earlier.id, earlier.segment, 1_500, 54.46, -3.02), elapsed = 500)
            dao.stop(earlier.id, elapsed = 2_000, endedAt = 3_000)

            val later = requireNotNull(dao.startOrResume(null, now = 4_000))
            dao.stop(later.id, elapsed = 2_000, endedAt = 6_000)

            val unfinished = requireNotNull(dao.startOrResume(null, now = 7_000))
            dao.savePoint(JourneyPointEntity(unfinished.id, unfinished.segment, 7_500, 54.45, -3.01), elapsed = 500)
            assertEquals(listOf(earlier.id), dao.loadSavedJourneyPoints().map { it.journeyId })
            assertEquals(
                listOf(
                    SavedJourneySummary(later.id, later.startedAtMillis, 2_000, endedAtMillis = 6_000),
                    SavedJourneySummary(earlier.id, earlier.startedAtMillis, 2_000, endedAtMillis = 3_000),
                ),
                dao.observeSavedJourneys().first(),
            )
            assertEquals(earlier.id, dao.observeSavedJourney(earlier.id).first()?.points?.single()?.journeyId)
            assertEquals(emptyList<JourneyPointEntity>(), dao.observeSavedJourney(later.id).first()?.points)
            assertNull(dao.observeSavedJourney(unfinished.id).first())
            assertNull(dao.observeSavedJourney(unfinished.id + 1).first())
            assertEquals(unfinished.id, dao.observeLatest().first()?.journey?.id)

            dao.finish(unfinished.id, endedAt = 8_000)
            assertEquals(setOf(earlier.id, unfinished.id), dao.loadSavedJourneyPoints().map { it.journeyId }.toSet())
            assertEquals(
                listOf(unfinished.id, later.id, earlier.id),
                dao.observeSavedJourneys().first().map { it.id },
            )
        } finally {
            database.close()
        }
    }
}
