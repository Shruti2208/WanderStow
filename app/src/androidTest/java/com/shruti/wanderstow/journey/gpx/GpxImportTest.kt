package com.shruti.wanderstow.journey.gpx

import android.net.Uri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.journey.data.JourneyRepository
import com.shruti.wanderstow.journey.data.recordedSegments
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GpxImportTest {
    @Test
    fun savesSeparateTracksAndSegmentsWithoutReplacingAnUnfinishedJourney(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        val file = File.createTempFile("test-track-", ".gpx", context.cacheDir)
        try {
            val dao = database.journeyDao()
            val repo = JourneyRepository(dao)
            val unfinished = requireNotNull(dao.startOrResume(null, now = 1_000))
            file.writeText(FIXTURE)
            assertEquals(2, JourneyGpxImporter(context, repo).importFrom(Uri.fromFile(file)))
            assertEquals(unfinished.id, dao.observeLatest().first()?.journey?.id)
            assertEquals(unfinished.id, dao.startOrResume(unfinished.id, now = 2_000)?.id)

            val saved = dao.observeSavedJourneys().first()
            assertEquals(listOf("Second track", "First & leg"), saved.map { it.name })
            assertTrue(saved.all { it.imported })
            val first = requireNotNull(dao.observeSavedJourney(saved.last().id).first())
            val segments = first.points.recordedSegments()
            assertEquals(listOf(2, 1), segments.map { it.size })
            assertEquals(listOf(-3.02, -3.01, -2.95), segments.flatten().map { it.longitude })
            assertEquals(Instant.parse("2025-02-03T12:00:00.123Z").toEpochMilli(), segments[0][0].recordedAtMillis)
            assertEquals(456_789, segments[0][0].recordedAtSubMillisNanos)
            assertNull(segments[0][1].recordedAtMillis)
            assertEquals(Instant.parse("2025-02-03T16:00:00Z").toEpochMilli(), segments[1][0].recordedAtMillis)

            val exported = ByteArrayOutputStream().also { first.writeGpx(it) }
            val roundTrip = readGpx(exported.toByteArray().inputStream(), importedAtMillis = 10_000).single()
            assertEquals("First & leg", roundTrip.journey.name)
            assertEquals(segments.flatten().map { it.copy(journeyId = 0, id = 0) }, roundTrip.points)
        } finally {
            database.close()
            file.delete()
        }
    }

    @Test
    fun rejectsMalformedOrUnsupportedDocumentsBeforeSavingAnyTracks(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        val file = File.createTempFile("invalid-track-", ".gpx", context.cacheDir)
        try {
            val dao = database.journeyDao()
            val importer = JourneyGpxImporter(context, JourneyRepository(dao))
            val invalidDocuments = listOf(
                FIXTURE.replace("</gpx>", "<trk>"),
                FIXTURE.replace("54.46", "91.0"),
                "<gpx><wpt lat=\"54.46\" lon=\"-3.02\"/></gpx>",
                "<!DOCTYPE gpx [<!ENTITY name \"example\">]>$FIXTURE",
            )
            for (invalid in invalidDocuments) {
                file.writeText(invalid)
                val error = runCatching { importer.importFrom(Uri.fromFile(file)) }.exceptionOrNull()
                assertTrue(error is IOException)
                assertTrue(dao.observeSavedJourneys().first().isEmpty())
            }
        } finally {
            database.close()
            file.delete()
        }
    }

    private companion object {
        val FIXTURE = """
            <gpx xmlns="http://www.topografix.com/GPX/1/1" version="1.1" creator="test">
              <trk>
                <name>First &amp; leg</name>
                <trkseg>
                  <trkpt lat="54.46" lon="-3.02"><time>2025-02-03T13:00:00.123456789+01:00</time></trkpt>
                  <trkpt lat="54.47" lon="-3.01"><extensions><time>ignored</time></extensions></trkpt>
                </trkseg>
                <trkseg><trkpt lat="54.48" lon="-2.95"><time>2025-02-03T16:00:00Z</time></trkpt></trkseg>
              </trk>
              <trk><name>Second track</name><trkseg><trkpt lat="44.0" lon="-2.0"/></trkseg></trk>
            </gpx>
        """.trimIndent()
    }
}
