package com.shruti.wanderstow.ui.field.route

import org.junit.Assert.assertEquals
import org.junit.Test
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

class JourneyRouteFeaturesTest {
    @Test
    fun preservesSegmentGapsAndMarksOnlyTheLatestFix() {
        val first = RouteCoordinate(54.46, -3.02)
        val second = RouteCoordinate(54.461, -3.02)
        val isolated = RouteCoordinate(54.465, -3.025)
        val resumed = RouteCoordinate(54.47, -3.03)
        val latest = RouteCoordinate(54.471, -3.03)
        val route = listOf(listOf(first, second), listOf(isolated), listOf(resumed, latest), emptyList())
        val features = checkNotNull(route.toGeoJson().features())

        assertEquals(
            listOf(listOf(first, second), listOf(resumed, latest)),
            features.mapNotNull { it.geometry() as? LineString }.map { line ->
                line.coordinates().map { RouteCoordinate(it.latitude(), it.longitude()) }
            },
        )
        val latestPoint = features.single { it.hasProperty(LATEST_ROUTE_POINT) }.geometry() as Point
        assertEquals(Point.fromLngLat(latest.longitude, latest.latitude), latestPoint)
        assertEquals(
            listOf(Point.fromLngLat(isolated.longitude, isolated.latitude)),
            features.filterNot { it.hasProperty(LATEST_ROUTE_POINT) }.mapNotNull { it.geometry() as? Point },
        )
    }

    @Test
    fun singleFixIsShownAsTheLatestPositionBeforeThereIsARouteLine() {
        val coordinate = RouteCoordinate(54.46, -3.02)
        val feature = checkNotNull(listOf(listOf(coordinate)).toGeoJson().features()).single()

        assertEquals(true, feature.getBooleanProperty(LATEST_ROUTE_POINT))
        assertEquals(Point.fromLngLat(coordinate.longitude, coordinate.latitude), feature.geometry())
    }
}
