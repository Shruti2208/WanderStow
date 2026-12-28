package com.shruti.wanderstow.backup

import android.util.JsonReader
import android.util.JsonWriter
import java.io.File
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.CheckedInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive

internal const val MAX_ARCHIVE_BYTES = 1024L * 1024 * 1024
internal const val MAX_PHOTO_BYTES = 25L * 1024 * 1024
private const val MAX_TABLE_BYTES = 32L * 1024 * 1024
private const val VERSION_ENTRY = "version"
private const val VERSION = "1"

internal class UnsupportedBackupVersion : IOException()

internal class BackupWriter(file: File, private val job: Job?) : AutoCloseable {
    private val zip = ZipOutputStream(file.outputStream().buffered())
    private var total = 0L

    fun writeVersion() = entry(VERSION_ENTRY, 16) { it.write(VERSION.encodeToByteArray()) }

    fun writeRows(table: String, write: (JsonWriter) -> Unit) {
        entry("$table.json", MAX_TABLE_BYTES) { stream ->
            val buffered = stream.writer().buffered()
            write(JsonWriter(buffered))
            buffered.flush()
        }
    }

    fun writePhoto(id: String, file: File) {
        entry("photos/$id.photo", MAX_PHOTO_BYTES) { output ->
            file.inputStream().use { it.copyBackupBytes(output, MAX_PHOTO_BYTES, job) }
        }
    }

    private fun entry(name: String, limit: Long, write: (OutputStream) -> Unit) {
        zip.putNextEntry(ZipEntry(name))
        var bytes = 0L
        val limited = object : FilterOutputStream(zip) {
            override fun write(value: Int) {
                write(byteArrayOf(value.toByte()), 0, 1)
            }

            override fun write(buffer: ByteArray, offset: Int, length: Int) {
                bytes += length
                total += length
                if (bytes > limit || total > MAX_ARCHIVE_BYTES) throw IOException("Backup is too large")
                out.write(buffer, offset, length)
            }
        }
        write(limited)
        zip.closeEntry()
    }

    override fun close() = zip.close()
}

internal class BackupReader(file: File, private val job: Job?) : AutoCloseable {
    private val zip = ZipFile(file)
    private val entries = zip.entries().asSequence().toList().associateBy(ZipEntry::getName)

    fun validateVersion() {
        if (entries.size != zip.size() || entries.values.sumOf { it.size } > MAX_ARCHIVE_BYTES) {
            throw IOException("Invalid backup archive")
        }
        read(VERSION_ENTRY, 16) { input ->
            if (input.readBytes().decodeToString() != VERSION) throw UnsupportedBackupVersion()
        }
    }

    fun readRows(table: String, readRows: (JsonReader) -> Unit) {
        read("$table.json", MAX_TABLE_BYTES) { input -> readRows(JsonReader(input.reader().buffered())) }
    }

    fun readPhotos(ids: List<String>, extract: (String, InputStream) -> Unit) {
        val expected = setOf(VERSION_ENTRY) + backupTables.map { "$it.json" } +
            ids.map { "photos/$it.photo" }
        if (entries.keys != expected) throw IOException("Missing or unexpected backup files")
        ids.forEach { id -> read("photos/$id.photo", MAX_PHOTO_BYTES) { extract(id, it) } }
    }

    private fun read(name: String, limit: Long, readEntry: (InputStream) -> Unit) {
        job?.ensureActive()
        val entry = entries[name]?.takeIf { it.size in 1..limit } ?: throw IOException("Invalid backup entry")
        val checksum = CRC32()
        zip.getInputStream(entry).use { raw ->
            // Bound the actual decompressed size even if the ZIP directory is inaccurate.
            val input = object : CheckedInputStream(raw, checksum) {
                private var bytes = 0L

                override fun read(): Int {
                    val value = super.read()
                    if (value != -1) count(1)
                    return value
                }

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    val count = super.read(buffer, offset, length)
                    if (count > 0) count(count)
                    return count
                }

                private fun count(count: Int) {
                    job?.ensureActive()
                    bytes += count
                    if (bytes > entry.size) throw IOException("Invalid backup entry size")
                }
            }
            readEntry(input)
            if (input.read() != -1 || checksum.value != entry.crc) throw IOException("Damaged backup entry")
        }
    }

    override fun close() = zip.close()
}

internal fun InputStream.copyBackupBytes(output: OutputStream, limit: Long, job: Job?) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var bytes = 0L
    while (true) {
        job?.ensureActive()
        val read = read(buffer)
        if (read == -1) return
        bytes += read
        if (bytes > limit) throw IOException("Backup is too large")
        output.write(buffer, 0, read)
    }
}
