package com.shruti.wanderstow.journal.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex

@Singleton
internal class JournalPhotoStore @Inject constructor(@ApplicationContext context: Context) {
    val saveLock = Mutex()

    private val resolver = context.contentResolver
    private val drafts = File(context.cacheDir, "journal-photo-drafts")
    private val saved = File(context.filesDir, "journal-photos")

    suspend fun importDraft(uri: Uri): UUID {
        val id = UUID.randomUUID()
        val destination = drafts.photoFile(id)
        try {
            withContext(Dispatchers.IO) {
                val source = resolver.openInputStream(uri) ?: throw IOException("Photo could not be opened")
                source.use { input ->
                    destination.parentFile?.mkdirs()
                    destination.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var bytes = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            bytes += read
                            if (bytes > MAX_PHOTO_BYTES) throw IOException("Photo exceeds the attachment size limit")
                            output.write(buffer, 0, read)
                        }
                    }
                }
                val preview = decodePreview(destination) ?: throw IOException("Photo could not be decoded")
                preview.recycle()
            }
            return id
        } catch (error: Exception) {
            withContext(NonCancellable + Dispatchers.IO) { destination.delete() }
            throw error
        }
    }

    // Called under the journal repository's save lock on the I/O dispatcher.
    fun copyToSaved(draftId: UUID, savedId: UUID) {
        drafts.photoFile(draftId).copyTo(saved.photoFile(savedId))
    }

    fun savedPhotoFile(id: UUID): File = saved.photoFile(id)

    fun isReadablePhoto(file: File): Boolean {
        val preview = decodePreview(file) ?: return false
        preview.recycle()
        return true
    }

    fun deleteSaved(id: UUID) {
        saved.photoFile(id).delete()
    }

    fun deleteUnreferencedSaved(knownIds: Set<String>) {
        saved.listFiles()?.forEach { file ->
            if (file.isFile && file.extension == "photo" && file.nameWithoutExtension !in knownIds) {
                file.delete()
            }
        }
    }

    suspend fun discardDrafts(ids: List<UUID>) = withContext(Dispatchers.IO) {
        ids.forEach { drafts.photoFile(it).delete() }
    }

    suspend fun loadPreview(id: UUID, draft: Boolean): Bitmap? = withContext(Dispatchers.IO) {
        decodePreview((if (draft) drafts else saved).photoFile(id))
    }

    private fun File.photoFile(id: UUID): File = File(this, "$id.photo")

    private fun decodePreview(file: File): Bitmap? {
        if (!file.isFile) return null
        return if (Build.VERSION.SDK_INT >= 28) {
            try {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                    val longestSide = maxOf(info.size.width, info.size.height)
                    val sampleSize = ((longestSide.toLong() + PREVIEW_PIXELS - 1) / PREVIEW_PIXELS).toInt()
                    decoder.setTargetSampleSize(sampleSize.coerceAtLeast(1))
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } catch (_: IOException) {
                null
            }
        } else {
            decodeLegacyPreview(file)
        }
    }

    private fun decodeLegacyPreview(file: File): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, options)
        val longestSide = maxOf(options.outWidth, options.outHeight)
        if (longestSide <= 0) return null
        options.inSampleSize = 1
        while (longestSide / options.inSampleSize > PREVIEW_PIXELS) {
            options.inSampleSize *= 2
        }
        options.inJustDecodeBounds = false
        val bitmap = BitmapFactory.decodeFile(file.path, options) ?: return null
        val orientation = try {
            ExifInterface(file.path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } catch (_: IOException) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
        }
        if (matrix.isIdentity) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }

    private companion object {
        const val MAX_PHOTO_BYTES = 25L * 1024 * 1024
        const val PREVIEW_PIXELS = 1_024
    }
}
