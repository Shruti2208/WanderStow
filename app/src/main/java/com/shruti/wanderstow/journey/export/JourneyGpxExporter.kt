package com.shruti.wanderstow.journey.export

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import com.shruti.wanderstow.journey.data.JourneyRepository
import com.shruti.wanderstow.journey.data.JourneyWithPoints
import com.shruti.wanderstow.journey.gpx.writeGpx
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

internal class JourneyGpxExporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: JourneyRepository,
) {
    suspend fun export(journeyId: Long, destination: Uri) {
        val resolver = context.contentResolver
        var written = false
        try {
            val saved = loadJourney(journeyId)

            withContext(Dispatchers.IO) {
                val output = resolver.openOutputStream(destination)
                    ?: throw IOException("Could not open GPX document")
                output.use { saved.writeGpx(it) }
                written = true
            }
        } finally {
            if (!written) {
                // The picker created this document for the export. Some providers cannot delete it.
                withContext(NonCancellable + Dispatchers.IO) {
                    runCatching { DocumentsContract.deleteDocument(resolver, destination) }
                }
            }
        }
    }

    suspend fun prepareShare(journeyId: Long): Uri {
        val saved = loadJourney(journeyId)
        return withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, "shared-journey-gpx")
            if (!directory.mkdirs() && !directory.isDirectory) throw IOException("Could not create GPX cache")

            // Recipients may open the file after the chooser closes. Only prune older copies.
            val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1)
            directory.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }

            val file = File.createTempFile("journey-", ".gpx", directory)
            var ready = false
            try {
                file.outputStream().buffered().use { saved.writeGpx(it) }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.journey-gpx",
                    file,
                    saved.shareFileName(),
                )
                ready = true
                uri
            } finally {
                if (!ready) file.delete()
            }
        }
    }

    private suspend fun loadJourney(id: Long): JourneyWithPoints {
        val saved = repository.observeSavedJourney(id).first()
        if (saved == null || saved.points.isEmpty()) throw IOException("No saved journey points")
        return saved
    }
}

private val unsafeFileNameChars = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

private fun JourneyWithPoints.shareFileName(): String {
    val title = journey.name?.replace(unsafeFileNameChars, "_")?.trim(' ', '.')
    return if (!title.isNullOrEmpty() && title.toByteArray(Charsets.UTF_8).size <= 240) "$title.gpx"
    else "wanderstow-journey-${journey.id}.gpx"
}
