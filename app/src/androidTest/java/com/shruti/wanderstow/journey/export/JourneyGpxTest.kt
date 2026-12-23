package com.shruti.wanderstow.journey.export

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shruti.wanderstow.journey.data.JourneyEntity
import com.shruti.wanderstow.journey.data.JourneyPointEntity
import com.shruti.wanderstow.journey.data.JourneyWithPoints
import com.shruti.wanderstow.journey.gpx.writeGpx
import java.io.ByteArrayOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.w3c.dom.Element

@RunWith(AndroidJUnit4::class)
class JourneyGpxTest {
    @Test
    fun exportsOrderedTimedPointsInSeparateTrackSegments(): Unit = runBlocking {
        val first = point(id = 1, segment = 0, time = 1_001, latitude = 0.0000001, longitude = -3.02)
        val beforePause = point(id = 2, segment = 0, time = 9_100, latitude = 54.46, longitude = -3.01)
        val afterResume = point(id = 3, segment = 2, time = 15_300, latitude = 54.47, longitude = -2.9)
        val afterRecovery = point(id = 4, segment = 3, time = 31_400, latitude = 54.48, longitude = 180.0)
        val journey = JourneyWithPoints(
            JourneyEntity(id = 7, startedAtMillis = 1_000, endedAtMillis = 32_000),
            listOf(afterRecovery, beforePause, first, afterResume),
        )
        val output = ByteArrayOutputStream()
        journey.writeGpx(output)

        val document = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(output.toByteArray().inputStream())
        val root = document.documentElement
        assertEquals("gpx", root.localName)
        assertEquals("http://www.topografix.com/GPX/1/1", root.namespaceURI)
        assertEquals("1.1", root.getAttribute("version"))
        assertEquals("WanderStow", root.getAttribute("creator"))
        assertEquals("1970-01-01T00:00:01Z", root.gpxElements("metadata").single().gpxElements("time").single().textContent)

        val track = root.gpxElements("trk").single()
        val segments = track.gpxElements("trkseg").map { segment ->
            segment.gpxElements("trkpt").map { point ->
                Triple(
                    point.getAttribute("lat"),
                    point.getAttribute("lon"),
                    point.gpxElements("time").single().textContent,
                )
            }
        }

        assertEquals(
            listOf(
                listOf(
                    Triple("0.0000001", "-3.02", "1970-01-01T00:00:01.001Z"),
                    Triple("54.46", "-3.01", "1970-01-01T00:00:09.100Z"),
                ),
                listOf(Triple("54.47", "-2.9", "1970-01-01T00:00:15.300Z")),
                listOf(Triple("54.48", "-180", "1970-01-01T00:00:31.400Z")),
            ),
            segments,
        )
    }

    private fun point(id: Long, segment: Int, time: Long, latitude: Double, longitude: Double) =
        JourneyPointEntity(
            id = id,
            journeyId = 7,
            segment = segment,
            recordedAtMillis = time,
            latitude = latitude,
            longitude = longitude,
        )

    private fun Element.gpxElements(name: String): List<Element> {
        val children = getElementsByTagNameNS(namespaceURI, name)
        return List(children.length) { children.item(it) as Element }
    }
}
