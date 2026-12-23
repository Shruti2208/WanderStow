package com.shruti.wanderstow.journey.gpx

import android.util.Xml
import com.shruti.wanderstow.journey.data.JourneyWithPoints
import com.shruti.wanderstow.journey.data.recordedSegments
import java.io.OutputStream
import java.math.BigDecimal
import java.time.Instant
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal const val GPX_MIME_TYPE = "application/gpx+xml"
internal const val GPX_NAMESPACE = "http://www.topografix.com/GPX/1/1"

internal suspend fun JourneyWithPoints.writeGpx(output: OutputStream) {
    val context = currentCoroutineContext()
    val xml = Xml.newSerializer()
    xml.setOutput(output, Charsets.UTF_8.name())
    xml.startDocument(Charsets.UTF_8.name(), null)
    xml.setPrefix("", GPX_NAMESPACE)
    xml.startTag(GPX_NAMESPACE, "gpx")
        .attribute(null, "version", "1.1")
        .attribute(null, "creator", "WanderStow")

    xml.startTag(GPX_NAMESPACE, "metadata")
    xml.startTag(GPX_NAMESPACE, "time").text(Instant.ofEpochMilli(journey.startedAtMillis).toString())
        .endTag(GPX_NAMESPACE, "time")
    xml.endTag(GPX_NAMESPACE, "metadata")

    xml.startTag(GPX_NAMESPACE, "trk")
    xml.startTag(GPX_NAMESPACE, "name").text(journey.name ?: "WanderStow journey ${journey.id}")
        .endTag(GPX_NAMESPACE, "name")
    for (segment in points.recordedSegments()) {
        xml.startTag(GPX_NAMESPACE, "trkseg")
        for (point in segment) {
            context.ensureActive()
            // GPX represents the antimeridian as -180 and its coordinates are XML decimals.
            val longitude = if (point.longitude == 180.0) -180.0 else point.longitude
            xml.startTag(GPX_NAMESPACE, "trkpt")
                .attribute(null, "lat", BigDecimal.valueOf(point.latitude).stripTrailingZeros().toPlainString())
                .attribute(null, "lon", BigDecimal.valueOf(longitude).stripTrailingZeros().toPlainString())
            point.recordedAtMillis?.let { millis ->
                val time = Instant.ofEpochMilli(millis).plusNanos(point.recordedAtSubMillisNanos.toLong())
                xml.startTag(GPX_NAMESPACE, "time").text(time.toString()).endTag(GPX_NAMESPACE, "time")
            }
            xml.endTag(GPX_NAMESPACE, "trkpt")
        }
        xml.endTag(GPX_NAMESPACE, "trkseg")
    }
    xml.endTag(GPX_NAMESPACE, "trk")
    xml.endTag(GPX_NAMESPACE, "gpx")
    xml.endDocument()
}
