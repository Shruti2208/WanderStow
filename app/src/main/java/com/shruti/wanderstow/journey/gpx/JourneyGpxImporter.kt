package com.shruti.wanderstow.journey.gpx

import android.content.Context
import android.net.Uri
import com.shruti.wanderstow.journey.data.JourneyRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class JourneyGpxImporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: JourneyRepository,
) {
    suspend fun importFrom(source: Uri): Int = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(source)
            ?: throw IOException("Could not open GPX document")
        val tracks = input.use { readGpx(it, Instant.now().toEpochMilli()) }
        repository.importJourneys(tracks)
        tracks.size
    }
}
