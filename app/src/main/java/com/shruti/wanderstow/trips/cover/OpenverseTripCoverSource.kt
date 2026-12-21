package com.shruti.wanderstow.trips.cover

import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import java.util.Locale
import javax.inject.Inject
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONObject

internal class OpenverseTripCoverSource @Inject constructor() {
    suspend fun fetch(destination: String): RemoteTripCover? {
        val response = JSONObject(read(searchUrl(destination)).decodeToString())
        val photo = pickLandscape(response, destination) ?: return null
        currentCoroutineContext().ensureActive()
        return RemoteTripCover(read(photo.imageUrl), photo.credit)
    }

    internal fun searchUrl(destination: String): String = Uri.parse("https://api.openverse.org/v1/images/").buildUpon()
        .appendQueryParameter("q", "$destination landscape")
        .appendQueryParameter("source", "flickr")
        .appendQueryParameter("aspect_ratio", "wide")
        .appendQueryParameter("license", "by,by-sa,cc0,pdm")
        .appendQueryParameter("page_size", "8")
        .build()
        .toString()

    internal fun pickLandscape(response: JSONObject, destination: String): OpenversePhoto? {
        val photos = response.getJSONArray("results")
        val place = destination.substringBefore(',').trim()
        if (place.isEmpty()) return null
        val placeMatch = Regex("\\b${Regex.escape(place)}\\b", RegexOption.IGNORE_CASE)
        for (index in 0 until photos.length()) {
            val photo = photos.optJSONObject(index) ?: continue
            val width = photo.optInt("width")
            val height = photo.optInt("height")
            if (width < 600 || height < 300 || width <= height || photo.optString("source") != "flickr") continue
            val title = photo.optString("title")
            val tags = photo.optJSONArray("tags")
            val annotatedPlace = tags != null && (0 until tags.length()).any {
                placeMatch.containsMatchIn(tags.optJSONObject(it)?.optString("name").orEmpty())
            }
            // A broad search can also return photos from places with a similar name.
            if (!placeMatch.containsMatchIn(title) && !annotatedPlace) continue

            val imageUrl = photo.optString("url")
            if (!isHttpsHost(imageUrl, "live.staticflickr.com")) continue
            val sourceUrl = photo.optString("foreign_landing_url").replaceFirst("http://", "https://")
            if (!isHttpsHost(sourceUrl, "www.flickr.com") && !isHttpsHost(sourceUrl, "flickr.com")) continue

            val creator = photo.optString("creator").trim()
            if (creator.isEmpty() || photo.isNull("creator")) continue
            val licence = photo.optString("license")
            val version = photo.optString("license_version")
            val licenceUrl = photo.optString("license_url").replaceFirst("http://", "https://")
            if (licence !in REUSABLE_LICENCES || !isHttpsHost(licenceUrl, "creativecommons.org")) continue
            val label = when (licence) {
                "cc0" -> "CC0"
                "pdm" -> "Public Domain Mark"
                else -> "CC ${licence.uppercase(Locale.ROOT)} $version".trim()
            }

            return OpenversePhoto(imageUrl, TripCoverCredit(title, creator, sourceUrl, label, licenceUrl))
        }
        return null
    }

    private fun isHttpsHost(url: String, host: String): Boolean =
        Uri.parse(url).let { it.scheme == "https" && it.host == host }

    private fun read(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 6_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("User-Agent", "WanderStow/1.0 (https://github.com/Shruti2208/WanderStow)")
            if (connection.responseCode != 200) throw IOException("Openverse photo request failed")

            return connection.inputStream.use { stream ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8_192)
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    if (output.size() + count > MAX_RESPONSE_BYTES) throw IOException("Openverse response too large")
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val MAX_RESPONSE_BYTES = 2_000_000
        val REUSABLE_LICENCES = setOf("by", "by-sa", "cc0", "pdm")
    }
}

internal data class OpenversePhoto(val imageUrl: String, val credit: TripCoverCredit)
internal data class RemoteTripCover(val bytes: ByteArray, val credit: TripCoverCredit)
