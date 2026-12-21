package com.shruti.wanderstow.places.amenity

import android.location.Location
import android.net.Uri
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.search.PlaceSearchResult
import java.io.IOException
import java.net.URL
import javax.inject.Inject
import javax.net.ssl.HttpsURLConnection
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal class OverpassAmenityDiscovery @Inject constructor() : AmenityDiscovery {
    override suspend fun findNear(destination: PlaceSearchResult): List<NearbyAmenity> =
        withContext(Dispatchers.IO) {
            require(destination.latitude in SavedPlace.latitudeRange && destination.longitude in SavedPlace.longitudeRange)
            val bounds = searchBounds(destination)
            // Bounding-box queries are cheaper on the server. Filter to the exact radius below.
            val query = """
                [out:json][timeout:10][bbox:$bounds];
                (
                    nwr["tourism"="camp_site"];
                    nwr["amenity"="parking"];
                    nwr["amenity"="toilets"];
                    nwr["amenity"="drinking_water"];
                    nwr["amenity"="shower"];
                );
                out center;
            """.trimIndent()
            val url = Uri.parse("https://maps.vk.com/osm/tools/overpass/api/interpreter").buildUpon()
                .appendQueryParameter("data", query)
                .build()
            val connection = URL(url.toString()).openConnection() as HttpsURLConnection
            try {
                connection.connectTimeout = 8_000
                connection.readTimeout = 15_000
                connection.setRequestProperty("User-Agent", "WanderStow Android")
                if (connection.responseCode != 200) throw IOException("Amenity search failed")
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                parseAmenities(JSONObject(body), destination)
            } finally {
                connection.disconnect()
            }
        }

    internal fun parseAmenities(response: JSONObject, destination: PlaceSearchResult): List<NearbyAmenity> {
        // Overpass can return a partial response with a runtime error and an HTTP 200.
        if (!response.optString("remark").isBlank()) throw IOException("Incomplete amenity response")
        val elements = response.getJSONArray("elements")
        val distances = FloatArray(1)
        return buildList {
            for (index in 0 until elements.length()) {
                val element = elements.getJSONObject(index)
                val tags = element.optJSONObject("tags") ?: continue
                if (tags.optString("access") in PRIVATE_ACCESS) continue
                val type = when (tags.optString("amenity")) {
                    "parking" -> AmenityType.Parking
                    "toilets" -> AmenityType.Toilets
                    "drinking_water" -> AmenityType.DrinkingWater
                    "shower" -> AmenityType.Shower
                    else -> if (tags.optString("tourism") == "camp_site") AmenityType.Campsite else continue
                }
                val point = element.optJSONObject("center") ?: element
                val lat = point.optDouble("lat")
                val lon = point.optDouble("lon")
                if (lat !in SavedPlace.latitudeRange || lon !in SavedPlace.longitudeRange) continue
                Location.distanceBetween(destination.latitude, destination.longitude, lat, lon, distances)
                if (distances[0] > RADIUS_METERS) continue
                val name = tags.optString("name").trim().takeIf { it.isNotEmpty() && !tags.isNull("name") }
                add(NearbyAmenity(type, name, lat, lon, distances[0]))
            }
        }.distinctBy { Triple(it.type, it.latitude, it.longitude) }
            .groupBy { it.type }
            .values.flatMap { matches -> matches.sortedBy { it.distanceMeters }.take(15) }
            .sortedBy { it.distanceMeters }
    }

    private fun searchBounds(destination: PlaceSearchResult): String {
        // Round outwards so the box always covers the circle, including near the poles.
        val south = floor((destination.latitude - LATITUDE_MARGIN) * 1000) / 1000
        val north = ceil((destination.latitude + LATITUDE_MARGIN) * 1000) / 1000
        val maxLatitude = maxOf(abs(south), abs(north))
        if (maxLatitude >= 90) return "${south.coerceAtLeast(-90.0)},-180,${north.coerceAtMost(90.0)},180"

        val longitudeMargin = LATITUDE_MARGIN / cos(Math.toRadians(maxLatitude))
        if (longitudeMargin >= 180) return "$south,-180,$north,180"

        val west = floor((destination.longitude - longitudeMargin) * 1000) / 1000
        val east = ceil((destination.longitude + longitudeMargin) * 1000) / 1000
        // Overpass accepts west > east for a box crossing the antimeridian.
        val wrappedWest = if (west < -180) west + 360 else west
        val wrappedEast = if (east > 180) east - 360 else east
        return "$south,$wrappedWest,$north,$wrappedEast"
    }

    private companion object {
        const val LATITUDE_MARGIN = 0.046
        val PRIVATE_ACCESS = setOf("private", "no")
        const val RADIUS_METERS = 5_000
    }
}
