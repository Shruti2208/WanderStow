package com.shruti.wanderstow.journey.export

import android.content.Intent
import android.provider.OpenableColumns
import androidx.core.content.IntentCompat
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.journey.data.JourneyEntity
import com.shruti.wanderstow.journey.data.JourneyPointEntity
import com.shruti.wanderstow.journey.data.JourneyRepository
import com.shruti.wanderstow.journey.data.JourneyWithPoints
import com.shruti.wanderstow.journey.gpx.GPX_MIME_TYPE
import com.shruti.wanderstow.journey.gpx.readGpx
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JourneyGpxShareTest {
    @Test
    fun sharesAnImportedTrackUsingAReadableGpxAttachment(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        try {
            val repository = JourneyRepository(database.journeyDao())
            val points = listOf(
                JourneyPointEntity(0, 0, 1_010, 54.46, -3.02, recordedAtSubMillisNanos = 456_789),
                JourneyPointEntity(0, 0, null, 54.47, -3.01),
                JourneyPointEntity(0, 1, 5_000, 54.48, -2.95),
            )
            val imported = JourneyEntity(
                startedAtMillis = 1_010, endedAtMillis = 10_000, imported = true, name = "Trail / river & woods",
            )
            repository.importJourneys(listOf(JourneyWithPoints(imported, points)))
            val journeyId = repository.savedJourneys.first().single().id

            val attachment = JourneyGpxExporter(context, repository).prepareShare(journeyId)
            try {
                val chooser = attachment.gpxShareChooser()
                val send = requireNotNull(IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java))
                assertEquals(Intent.ACTION_CHOOSER, chooser.action)
                assertEquals(Intent.ACTION_SEND, send.action)
                assertEquals(GPX_MIME_TYPE, send.type)
                assertEquals(attachment, IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, android.net.Uri::class.java))
                assertEquals(attachment, send.clipData?.getItemAt(0)?.uri)
                assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
                assertEquals(0, send.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                assertEquals("content", attachment.scheme)

                val resolver = context.contentResolver
                val title = resolver.query(attachment, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                assertEquals("Trail _ river & woods.gpx", title)
                val input = requireNotNull(resolver.openInputStream(attachment))
                val shared = input.use { readGpx(it, importedAtMillis = 20_000).single() }
                assertEquals(imported.name, shared.journey.name)
                assertEquals(points, shared.points)
            } finally {
                context.contentResolver.delete(attachment, null, null)
            }
        } finally {
            database.close()
        }
    }
}
