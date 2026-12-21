package com.shruti.wanderstow.places.amenity

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shruti.wanderstow.places.search.PlaceSearchResult
import java.io.IOException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OverpassAmenityDiscoveryTest {
    private val discovery = OverpassAmenityDiscovery()
    private val destination = PlaceSearchResult("Grasmere", null, 54.46051, -3.02217)

    @Test
    fun parsesPointAndAreaAmenitiesInDistanceOrder() {
        val response = JSONObject("""
            {"elements":[
                {"type":"way","center":{"lat":54.467,"lon":-3.023},"tags":{"tourism":"camp_site","name":"Meadow"}},
                {"type":"node","lat":54.462,"lon":-3.022,"tags":{"amenity":"toilets"}},
                {"type":"relation","center":{"lat":54.464,"lon":-3.022},"tags":{"amenity":"parking"}},
                {"type":"node","lat":54.460,"lon":-3.022,"tags":{"amenity":"parking","access":"private"}},
                {"type":"node","lat":57.0,"lon":-3.022,"tags":{"amenity":"parking"}},
                {"type":"way","tags":{"amenity":"drinking_water"}}
            ]}
        """.trimIndent())

        val results = discovery.parseAmenities(response, destination)
        assertEquals(listOf(AmenityType.Toilets, AmenityType.Parking, AmenityType.Campsite), results.map { it.type })
        assertNull(results.first().name)
        assertEquals("Meadow", results.last().name)
    }

    @Test(expected = IOException::class)
    fun rejectsPartialResultsFromTheProvider() {
        discovery.parseAmenities(JSONObject("""{"elements":[],"remark":"runtime error: timed out"}"""), destination)
    }
}
