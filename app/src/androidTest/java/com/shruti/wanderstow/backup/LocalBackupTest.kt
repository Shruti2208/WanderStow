package com.shruti.wanderstow.backup

import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.core.net.toUri
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.journal.data.JournalPhotoStore
import com.shruti.wanderstow.journey.JourneyRecorder
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalBackupTest {
    @Test
    fun restoresPhotosAndRelatedRowsAndRejectsIncompleteBackups() = runBlocking {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val workspace = kotlin.io.path.createTempDirectory(targetContext.cacheDir.toPath(), "backup-test").toFile()
        val context = object : ContextWrapper(targetContext) {
            override fun getCacheDir(): File = workspace
            override fun getFilesDir(): File = workspace
        }
        val photos = JournalPhotoStore(context)
        val recorder = JourneyRecorder(context)
        val source = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        val target = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        val archive = File.createTempFile("wanderstow", ".zip", context.cacheDir)
        val incomplete = File.createTempFile("wanderstow-incomplete", ".zip", context.cacheDir)
        val tripId = UUID.randomUUID()
        val photoId = UUID.randomUUID()
        try {
            val sourceDb = source.openHelper.writableDatabase
            sourceDb.execSQL(
                "INSERT INTO trips (id, name, destination, start_date_epoch_day, end_date_epoch_day, archived_at_nano) VALUES (?, 'Test trip', 'Grasmere', 21000, 21001, 0)",
                arrayOf(tripId.toString()),
            )
            sourceDb.execSQL(
                "INSERT INTO packing_list_items (id, trip_id, name, quantity, is_packed) VALUES (?, ?, 'Tent', 1, 1)",
                arrayOf(UUID.randomUUID().toString(), tripId.toString()),
            )
            sourceDb.execSQL(
                "INSERT INTO journal_notes (id, trip_id, body, created_at_millis) VALUES (1, ?, 'Test note', 42)",
                arrayOf(tripId.toString()),
            )
            sourceDb.execSQL(
                "INSERT INTO journal_photos (id, note_id, position) VALUES (?, 1, 0)",
                arrayOf(photoId.toString()),
            )
            val originalPhoto = photos.savedPhotoFile(photoId)
            originalPhoto.parentFile?.mkdirs()
            val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            originalPhoto.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            val photoBytes = originalPhoto.readBytes()

            LocalBackupRepository(context, source, photos, recorder).export(archive.toUri())
            val restore = LocalBackupRepository(context, target, photos, recorder)
            restore.restore(archive.toUri())

            val targetDb = target.openHelper.writableDatabase
            targetDb.query("SELECT name, is_packed FROM packing_list_items").use {
                assertTrue(it.moveToFirst())
                assertEquals("Tent", it.getString(0))
                assertEquals(1, it.getInt(1))
            }
            val restoredId = targetDb.query("SELECT id FROM journal_photos").use {
                assertTrue(it.moveToFirst())
                UUID.fromString(it.getString(0))
            }
            assertTrue(photos.savedPhotoFile(restoredId).readBytes().contentEquals(photoBytes))

            ZipFile(archive).use { input ->
                ZipOutputStream(incomplete.outputStream()).use { output ->
                    input.entries().asSequence().filterNot { it.name.startsWith("photos/") }.forEach { entry ->
                        output.putNextEntry(ZipEntry(entry.name))
                        input.getInputStream(entry).use { it.copyTo(output) }
                        output.closeEntry()
                    }
                }
            }
            targetDb.execSQL("UPDATE trips SET name = 'Keep local changes'")
            val error = runCatching { restore.restore(incomplete.toUri()) }.exceptionOrNull()
            assertTrue(error is IOException)
            targetDb.query("SELECT name FROM trips").use {
                assertTrue(it.moveToFirst())
                assertEquals("Keep local changes", it.getString(0))
            }
            assertTrue(photos.savedPhotoFile(restoredId).readBytes().contentEquals(photoBytes))

            restore.restore(archive.toUri())
            targetDb.query("SELECT name FROM trips").use {
                assertTrue(it.moveToFirst())
                assertEquals("Test trip", it.getString(0))
                assertTrue(!it.moveToNext())
            }
        } finally {
            source.close()
            target.close()
            workspace.deleteRecursively()
        }
        Unit
    }
}
