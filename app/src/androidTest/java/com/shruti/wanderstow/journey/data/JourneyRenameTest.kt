package com.shruti.wanderstow.journey.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.journey.gpx.readGpx
import com.shruti.wanderstow.journey.gpx.writeGpx
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JourneyRenameTest {
    @Test
    fun renamesBothKindsOfSavedJourneyAndUsesTheNewNameInGpx(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        try {
            val dao = database.journeyDao()
            val repository = JourneyRepository(dao)
            val recording = requireNotNull(dao.startOrResume(null, now = 1_000))
            dao.savePoint(point(recording.id), elapsed = 300)
            dao.stop(recording.id, elapsed = 300, endedAt = 1_300)
            val unfinished = requireNotNull(dao.startOrResume(null, now = 2_000))
            repository.importJourneys(listOf(JourneyWithPoints(
                JourneyEntity(startedAtMillis = 500, endedAtMillis = 3_300, imported = true, name = "Imported"),
                listOf(point(0)),
            )))
            val imported = repository.savedJourneys.first().single { it.imported }

            assertFalse(repository.renameSavedJourney(unfinished.id, "Pending"))
            assertNull(repository.latest.first()?.journey?.name)
            assertFalse(repository.renameSavedJourney(recording.id, "  "))
            assertTrue(repository.renameSavedJourney(recording.id, "  Lake loop  "))
            assertTrue(repository.renameSavedJourney(imported.id, "Ridge & woods"))
            assertEquals(listOf("Ridge & woods", "Lake loop"), repository.savedJourneys.first().map { it.name })

            val saved = requireNotNull(repository.observeSavedJourney(imported.id).first())
            assertEquals("Ridge & woods", saved.journey.name)
            assertEquals(point(imported.id), saved.points.single().copy(id = 0))
            val bytes = ByteArrayOutputStream().also { saved.writeGpx(it) }.toByteArray()
            assertEquals("Ridge & woods", readGpx(bytes.inputStream(), importedAtMillis = 4_000).single().journey.name)
        } finally {
            database.close()
        }
    }

    private fun point(journeyId: Long) =
        JourneyPointEntity(journeyId, segment = 0, recordedAtMillis = 1_000, latitude = 54.46, longitude = -3.02)
}
