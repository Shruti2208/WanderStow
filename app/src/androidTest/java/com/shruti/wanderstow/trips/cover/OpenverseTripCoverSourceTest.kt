package com.shruti.wanderstow.trips.cover

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OpenverseTripCoverSourceTest {
    private val source = OpenverseTripCoverSource()

    @Test
    fun searchesFlickrLandscapesByDestinationWithoutCredentials() {
        val url = Uri.parse(source.searchUrl("Grasmere, Cumbria"))
        assertEquals("api.openverse.org", url.host)
        assertEquals("Grasmere, Cumbria landscape", url.getQueryParameter("q"))
        assertEquals("wide", url.getQueryParameter("aspect_ratio"))
        assertEquals("flickr", url.getQueryParameter("source"))
        assertEquals("by,by-sa,cc0,pdm", url.getQueryParameter("license"))
    }

    @Test
    fun picksARelevantLandscapeAndPreservesItsLicenceAndCredit() {
        val photo = """
            {"width":1024,"height":720,"source":"flickr","title":"Wales mountains","creator":"Taylor",
             "license":"by","license_version":"2.0",
             "license_url":"https://creativecommons.org/licenses/by/2.0/",
             "foreign_landing_url":"https://www.flickr.com/photos/example/2",
             "url":"https://live.staticflickr.com/123/2_example_b.jpg"}
        """.trimIndent()
        val choices = JSONObject("""
            {"results":[
                ${photo.replace("Wales mountains", "New South Wales town").replace("Taylor", "Different creator")
                    .replace("\"license\":\"by\"", "\"license\":\"by-nc\"")},
                ${photo.replace("Wales mountains", "A beach in Cornwall")},
                ${photo.replace("live.staticflickr.com", "example.org")},
                $photo
            ]}
        """.trimIndent())

        assertEquals(
            OpenversePhoto(
                "https://live.staticflickr.com/123/2_example_b.jpg",
                TripCoverCredit(
                    "Wales mountains", "Taylor", "https://www.flickr.com/photos/example/2",
                    "CC BY 2.0", "https://creativecommons.org/licenses/by/2.0/",
                ),
            ),
            source.pickLandscape(choices, "Wales"),
        )
        assertNull(source.pickLandscape(choices, "Grasmere"))
    }
}
