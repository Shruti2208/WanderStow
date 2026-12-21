package com.shruti.wanderstow.trips.cover

import android.content.Context
import android.graphics.BitmapFactory
import android.util.AtomicFile
import android.util.LruCache
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONException

internal class TripCoverRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
    private val source: OpenverseTripCoverSource,
) : TripCoverRepository {
    private val directory = File(context.cacheDir, "openverse-trip-covers")
    private val loaded = LruCache<String, TripCover>(6)
    private val retryAfter = LruCache<String, Long>(32)
    private val access = Mutex()

    override suspend fun load(destination: String): TripCover? = withContext(Dispatchers.IO) {
        val place = destination.trim().replace(Regex("\\s+"), " ")
        if (place.isEmpty()) return@withContext null
        val key = place.lowercase(Locale.ROOT)
        access.withLock {
            loaded.get(key)?.let { return@withLock it }
            val file = AtomicFile(File(directory, key.fileName()))
            val cached = read(file)?.decode()
            if (cached != null) {
                file.baseFile.setLastModified(System.currentTimeMillis())
                loaded.put(key, cached)
                return@withLock cached
            }

            val now = System.currentTimeMillis()
            if ((retryAfter.get(key) ?: 0L) > now) return@withLock null
            val downloaded = try {
                source.fetch(place)
            } catch (_: IOException) {
                retryAfter.put(key, now + NETWORK_RETRY_DELAY)
                return@withLock null
            } catch (_: JSONException) {
                retryAfter.put(key, now + NETWORK_RETRY_DELAY)
                return@withLock null
            }
            currentCoroutineContext().ensureActive()
            val cover = downloaded?.decode()
            if (downloaded != null && cover != null) {
                write(file, downloaded)
                loaded.put(key, cover)
            } else {
                retryAfter.put(key, now + NO_PHOTO_RETRY_DELAY)
            }
            cover
        }
    }

    private fun RemoteTripCover.decode(): TripCover? =
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { TripCover(it, credit) }

    private fun read(file: AtomicFile): RemoteTripCover? = try {
        DataInputStream(file.openRead()).use { input ->
            val credit = TripCoverCredit(
                input.readUTF(), input.readUTF(), input.readUTF(), input.readUTF(), input.readUTF(),
            )
            val size = input.readInt()
            if (size !in 1..MAX_IMAGE_BYTES) throw IOException("Invalid cached photo size")
            val bytes = ByteArray(size).also(input::readFully)
            RemoteTripCover(bytes, credit)
        }
    } catch (_: IOException) {
        null
    }

    private fun write(file: AtomicFile, cover: RemoteTripCover) {
        directory.mkdirs()
        val stream = try {
            file.startWrite()
        } catch (_: IOException) {
            return
        }
        try {
            val output = DataOutputStream(stream)
            with(cover.credit) {
                listOf(title, creator, sourceUrl, licence, licenceUrl).forEach(output::writeUTF)
            }
            output.writeInt(cover.bytes.size)
            output.write(cover.bytes)
            file.finishWrite(stream)
            directory.listFiles()?.sortedByDescending { it.lastModified() }
                ?.drop(MAX_FILES)?.forEach { it.delete() }
        } catch (_: IOException) {
            file.failWrite(stream)
        }
    }

    private fun String.fileName(): String = MessageDigest.getInstance("SHA-256")
        .digest(encodeToByteArray()).joinToString("") { "%02x".format(it) }

    private companion object {
        const val MAX_IMAGE_BYTES = 2_000_000
        const val MAX_FILES = 32
        const val NETWORK_RETRY_DELAY = 60_000L
        const val NO_PHOTO_RETRY_DELAY = 60 * 60_000L
    }
}
