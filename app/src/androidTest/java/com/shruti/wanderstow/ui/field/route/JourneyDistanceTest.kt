package com.shruti.wanderstow.ui.field.route

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shruti.wanderstow.journey.data.JourneyPointEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JourneyDistanceTest {
    @Test
    fun addsConsecutiveLegsWithoutCrossingSegmentGaps() {
        val points = listOf(
            fix(id = 6, segment = 2, longitude = 5.003),
            fix(id = 2, segment = 0, longitude = 0.001),
            fix(id = 5, segment = 2, longitude = 5.0),
            fix(id = 3, segment = 0, longitude = 0.0),
            fix(id = 1, segment = 0, longitude = 0.0),
            fix(id = 7, segment = 4, longitude = 9.0),
        )

        // At the equator the out-and-back and resumed legs total 0.005 degrees.
        assertEquals(556.597, points.toRoute().distanceMeters(), 0.1)
    }

    @Test
    fun emptySinglePointAndStationarySegmentsContributeZeroDistance() {
        val point = RouteCoordinate(latitude = 54.46, longitude = -3.02)
        assertEquals(0.0, emptyList<List<RouteCoordinate>>().distanceMeters(), 0.0)
        assertEquals(0.0, listOf(emptyList(), listOf(point), listOf(point, point)).distanceMeters(), 0.0)
    }

    private fun fix(id: Long, segment: Int, longitude: Double) = JourneyPointEntity(
        journeyId = 1,
        segment = segment,
        recordedAtMillis = 1_000,
        latitude = 0.0,
        longitude = longitude,
        id = id,
    )
}
