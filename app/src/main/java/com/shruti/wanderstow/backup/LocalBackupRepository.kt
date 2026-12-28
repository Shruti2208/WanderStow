package com.shruti.wanderstow.backup

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.journal.data.JournalPhotoStore
import com.shruti.wanderstow.journey.JourneyRecorder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class RecordingInProgress : IOException()

@Singleton
internal class LocalBackupRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: WanderStowDatabase,
    private val photoStore: JournalPhotoStore,
    private val recorder: JourneyRecorder,
) {
    private val operations = Mutex()

    suspend fun export(destination: Uri) = withWorkspace { workspace, job ->
        val archive = File(workspace, "backup.zip")
        photoStore.saveLock.withLock {
            database.runInTransaction {
                val db = database.openHelper.writableDatabase
                BackupWriter(archive, job).use { backup ->
                    backup.writeVersion()
                    backupTables.forEach { table ->
                        backup.writeRows(table) { writeTable(db, table, it, job) }
                    }
                    db.photoIds().forEach { id -> backup.writePhoto(id, photoStore.savedPhotoFile(UUID.fromString(id))) }
                }
            }
        }
        if (archive.length() > MAX_ARCHIVE_BYTES) throw IOException("Backup is too large")
        val output = context.contentResolver.openOutputStream(destination, "wt")
            ?: throw IOException("Backup destination is unavailable")
        output.use { archive.inputStream().use { input -> input.copyBackupBytes(it, MAX_ARCHIVE_BYTES, job) } }
    }

    suspend fun restore(source: Uri) = withWorkspace { workspace, job ->
        checkRecording()
        val archive = File(workspace, "backup.zip")
        val input = context.contentResolver.openInputStream(source)
            ?: throw IOException("Backup file is unavailable")
        input.use { archive.outputStream().use { output -> it.copyBackupBytes(output, MAX_ARCHIVE_BYTES, job) } }

        // Validate in a separate Room database so failed imports never invalidate live queries.
        val staging = Room.databaseBuilder(context, WanderStowDatabase::class.java, File(workspace, "staged.db").path)
            .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
            .build()
        try {
            val staged = staging.openHelper.writableDatabase
            BackupReader(archive, job).use { backup ->
                backup.validateVersion()
                staging.runInTransaction {
                    backupTables.forEach { table ->
                        backup.readRows(table) { readTable(staged, table, it, job) }
                    }
                    staged.validateValues()
                }
                backup.readPhotos(staged.photoIds()) { id, photo ->
                    val file = File(workspace, "$id.photo")
                    file.outputStream().use { photo.copyBackupBytes(it, MAX_PHOTO_BYTES, job) }
                    if (!photoStore.isReadablePhoto(file)) throw IOException("Invalid journal photo")
                }
            }
            archive.delete()
            photoStore.saveLock.withLock { replaceData(staged, workspace, job) }
        } finally {
            staging.close()
        }
    }

    private fun replaceData(staged: SupportSQLiteDatabase, workspace: File, job: Job?) {
        // Give imported photos fresh names so a failed or interrupted restore cannot overwrite
        // photos referenced by the live database. Orphan files are reclaimed on journal access.
        val photos = staged.photoIds().associateWith { UUID.randomUUID() }
        var committed = false
        try {
            photos.forEach { (old, new) ->
                val target = photoStore.savedPhotoFile(new)
                target.parentFile?.mkdirs()
                target.outputStream().use { output ->
                    File(workspace, "$old.photo").inputStream().use { input ->
                        input.copyBackupBytes(output, MAX_PHOTO_BYTES, job)
                    }
                    output.fd.sync()
                }
                staged.execSQL("UPDATE journal_photos SET id = ? WHERE id = ?", arrayOf(new.toString(), old))
            }
            database.runInTransaction {
                checkRecording()
                val live = database.openHelper.writableDatabase
                live.execSQL("DELETE FROM trip_preparation")
                backupTables.asReversed().forEach { live.execSQL("DELETE FROM $it") }
                backupTables.forEach { copyTable(staged, live, it, job) }
                job?.ensureActive()
            }
            committed = true
            photoStore.deleteUnreferencedSaved(photos.values.mapTo(mutableSetOf(), UUID::toString))
        } finally {
            if (!committed) photos.values.forEach(photoStore::deleteSaved)
        }
    }

    private fun checkRecording() {
        val runtime = recorder.runtime.value
        if (runtime.active != null || runtime.busy) throw RecordingInProgress()
    }

    private suspend fun withWorkspace(action: suspend (File, Job?) -> Unit) = withContext(Dispatchers.IO) {
        operations.withLock {
            val workspace = File(context.cacheDir, "local-backup")
            if (!workspace.deleteRecursively() || !workspace.mkdirs()) {
                throw IOException("Could not create backup workspace")
            }
            try {
                ensureActive()
                action(workspace, coroutineContext[Job])
            } finally {
                workspace.deleteRecursively()
            }
        }
    }
}

private fun SupportSQLiteDatabase.photoIds(): List<String> =
    query("SELECT id FROM journal_photos").use { rows ->
        buildList {
            while (rows.moveToNext()) {
                val id = rows.getString(0)
                if (UUID.fromString(id).toString() != id) throw IOException("Invalid journal photo ID")
                add(id)
            }
        }
    }

private fun SupportSQLiteDatabase.validateValues() {
    listOf("trips", "itinerary_items", "packing_list_items", "saved_places").forEach { table ->
        query("SELECT id FROM $table").use { rows ->
            while (rows.moveToNext()) {
                val id = rows.getString(0)
                if (UUID.fromString(id).toString() != id) throw IOException("Invalid record ID")
            }
        }
    }
    query("SELECT start_date_epoch_day, end_date_epoch_day, archived_at_epoch_second, archived_at_nano FROM trips")
        .use { rows ->
            while (rows.moveToNext()) {
                val start = LocalDate.ofEpochDay(rows.getLong(0))
                val end = LocalDate.ofEpochDay(rows.getLong(1))
                if (end < start) throw IOException("Invalid trip dates")
                if (!rows.isNull(2)) Instant.ofEpochSecond(rows.getLong(2), rows.getLong(3))
            }
        }
    listOf("SELECT date_epoch_day FROM itinerary_items", "SELECT epochDay FROM trip_forecasts").forEach { sql ->
        query(sql).use { rows -> while (rows.moveToNext()) LocalDate.ofEpochDay(rows.getLong(0)) }
    }
    query("PRAGMA foreign_key_check").use { rows ->
        if (rows.moveToFirst()) throw IOException("Backup contains orphan records")
    }
}
