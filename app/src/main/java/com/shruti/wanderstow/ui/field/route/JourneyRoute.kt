package com.shruti.wanderstow.ui.field.route

import android.location.Location
import com.shruti.wanderstow.journey.data.JourneyPointEntity
import com.shruti.wanderstow.journey.data.recordedSegments
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

internal const val LATEST_ROUTE_POINT = "latest-route-point"

internal data class RouteCoordinate(val latitude: Double, val longitude: Double)

internal fun List<JourneyPointEntity>.toRoute(): List<List<RouteCoordinate>> =
    recordedSegments().map { segment ->
        segment.map { RouteCoordinate(it.latitude, it.longitude) }
    }

internal fun List<List<RouteCoordinate>>.toGeoJson(): FeatureCollection {
    val features = buildList {
        val segments = this@toGeoJson.filter { it.isNotEmpty() }
        segments.forEachIndexed { index, segment ->
            val points = segment.map { Point.fromLngLat(it.longitude, it.latitude) }
            if (points.size > 1) add(Feature.fromGeometry(LineString.fromLngLats(points)))
            if (index == segments.lastIndex) {
                add(Feature.fromGeometry(points.last()).apply { addBooleanProperty(LATEST_ROUTE_POINT, true) })
            } else if (points.size == 1) {
                add(Feature.fromGeometry(points.single()))
            }
        }
    }
    return FeatureCollection.fromFeatures(features)
}

internal fun List<List<RouteCoordinate>>.distanceMeters(): Double {
    val leg = FloatArray(1)
    var total = 0.0
    for (segment in this) {
        for (index in 1 until segment.size) {
            val from = segment[index - 1]
            val to = segment[index]
            Location.distanceBetween(from.latitude, from.longitude, to.latitude, to.longitude, leg)
            total += leg[0]
        }
    }
    return total
}
