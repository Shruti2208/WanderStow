package com.shruti.wanderstow.ui.field

import com.shruti.wanderstow.journey.data.JourneyPointEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

class JourneyRouteTest {
    @Test
    fun drawsSeparateLinesPerSegmentAndShowsSinglePointSegments() {
        val first = fix(id = 1, segment = 0)
        val beforePause = fix(id = 2, segment = 0)
        val afterResume = fix(id = 3, segment = 1)
        val beforeInterruption = fix(id = 4, segment = 1)
        val afterRecovery = fix(id = 5, segment = 3)
        val features = listOf(afterRecovery, beforePause, beforeInterruption, first, afterResume)
            .toRoute()
            .toGeoJson()
            .features().orEmpty()
            .map { it.geometry() }

        assertEquals(
            listOf(
                listOf(first.coordinate(), beforePause.coordinate()),
                listOf(afterResume.coordinate(), beforeInterruption.coordinate()),
            ),
            features.filterIsInstance<LineString>().map { it.coordinates() },
        )
        assertEquals(
            listOf(first, beforePause, afterResume, beforeInterruption, afterRecovery).map { it.coordinate() },
            features.filterIsInstance<Point>(),
        )
    }

    private fun fix(id: Long, segment: Int) = JourneyPointEntity(
        journeyId = 1,
        segment = segment,
        recordedAtMillis = 1_000,
        latitude = 54.4 + id / 100.0,
        longitude = -3.2 + id / 100.0,
        id = id,
    )

    private fun JourneyPointEntity.coordinate(): Point = Point.fromLngLat(longitude, latitude)
}
