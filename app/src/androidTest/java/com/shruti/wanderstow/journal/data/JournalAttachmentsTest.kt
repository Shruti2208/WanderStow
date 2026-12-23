package com.shruti.wanderstow.journal.data

import android.database.sqlite.SQLiteConstraintException
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JournalAttachmentsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun savesPhotoOnlyEntryAndTagAfterSourceRemovalAndDatabaseReopen() = runBlocking {
        JournalTestFiles(context).use { files ->
            val databaseName = "journal-test-${UUID.randomUUID()}.db"
            val tripId = UUID.randomUUID()
            val day = LocalDate.of(2027, 7, 17)
            val timestamp = Instant.parse("2027-07-17T08:00:00Z")
            val red = createPhoto(files.context.cacheDir, Color.RED)
            val blue = createPhoto(files.context.cacheDir, Color.BLUE)
            try {
                val firstDatabase = Room.databaseBuilder(context, WanderStowDatabase::class.java, databaseName).build()
                try {
                    val store = JournalPhotoStore(files.context)
                    val repository = JournalRepository(firstDatabase.journalNoteDao(), store)
                    firstDatabase.tripDao().insert(Trip(tripId, "Lake District", "Grasmere", day, day).toEntity())
                    val first = store.importDraft(Uri.fromFile(red))
                    val second = store.importDraft(Uri.fromFile(blue))
                    assertTrue(red.delete())
                    assertTrue(blue.delete())

                    repository.addNote(tripId, " ", timestamp, "  Easedale Tarn  ", listOf(first, second))
                    assertNull(store.loadPreview(first, draft = true))
                    assertNull(store.loadPreview(second, draft = true))
                } finally {
                    firstDatabase.close()
                }

                val reopened = Room.databaseBuilder(context, WanderStowDatabase::class.java, databaseName).build()
                try {
                    val store = JournalPhotoStore(files.context)
                    val repository = JournalRepository(reopened.journalNoteDao(), store)
                    val note = repository.observeNotes(tripId).first().single()
                    assertEquals("", note.body)
                    assertEquals(timestamp, note.createdAt)
                    assertEquals("Easedale Tarn", note.locationTag)
                    assertEquals(listOf(Color.RED, Color.BLUE), note.photoIds.map { id ->
                        requireNotNull(store.loadPreview(id, draft = false)).let { bitmap ->
                            bitmap.getPixel(0, 0).also { bitmap.recycle() }
                        }
                    })
                    assertTrue(repository.observeNotes(UUID.randomUUID()).first().isEmpty())
                } finally {
                    reopened.close()
                }
            } finally {
                context.deleteDatabase(databaseName)
            }
        }
    }

    @Test
    fun unreadableImportAndFailedSaveLeaveNoUnreferencedPermanentPhotos() = runBlocking {
        JournalTestFiles(context).use { files ->
            val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
            try {
                val store = JournalPhotoStore(files.context)
                val repository = JournalRepository(database.journalNoteDao(), store)
                val invalid = File(files.context.cacheDir, "not-an-image").apply { writeText("invalid image") }
                try {
                    store.importDraft(Uri.fromFile(invalid))
                    fail("Invalid image was accepted")
                } catch (_: IOException) {
                    assertFalse(File(files.context.cacheDir, "journal-photo-drafts").listFiles().orEmpty().any())
                }

                val photo = createPhoto(files.context.cacheDir, Color.RED)
                val draft = store.importDraft(Uri.fromFile(photo))
                try {
                    repository.addNote(UUID.randomUUID(), "", Instant.EPOCH, draftPhotoIds = listOf(draft))
                    fail("Entry for an unknown trip was accepted")
                } catch (_: SQLiteConstraintException) {
                    assertTrue(File(files.context.filesDir, "journal-photos").listFiles().orEmpty().isEmpty())
                    assertNotNull(store.loadPreview(draft, draft = true)?.also { it.recycle() })
                }
                store.discardDrafts(listOf(draft))
                assertNull(store.loadPreview(draft, draft = true))
            } finally {
                database.close()
            }
        }
    }
}

internal fun createPhoto(directory: File, color: Int): File =
    File.createTempFile("journal-source-", ".png", directory).also { file ->
        val bitmap = Bitmap.createBitmap(24, 18, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(color)
            file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
    }
