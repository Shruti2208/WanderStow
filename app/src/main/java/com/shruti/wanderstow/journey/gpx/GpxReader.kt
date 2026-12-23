package com.shruti.wanderstow.journey.gpx

import android.util.Xml
import com.shruti.wanderstow.journey.data.JourneyEntity
import com.shruti.wanderstow.journey.data.JourneyPointEntity
import com.shruti.wanderstow.journey.data.JourneyWithPoints
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.time.DateTimeException
import java.time.OffsetDateTime
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

internal suspend fun readGpx(input: InputStream, importedAtMillis: Long): List<JourneyWithPoints> {
    try {
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            setInput(LimitedGpxInput(input), null)
        }
        return GpxReader(parser, currentCoroutineContext(), importedAtMillis).read()
    } catch (error: XmlPullParserException) {
        throw IOException("Invalid GPX XML", error)
    } catch (error: DateTimeException) {
        throw IOException("Invalid GPX timestamp", error)
    } catch (error: ArithmeticException) {
        throw IOException("GPX timestamp out of range", error)
    }
}

private class GpxReader(
    private val xml: XmlPullParser,
    private val context: CoroutineContext,
    private val importedAtMillis: Long,
) {
    private var namespace = ""
    private var pointCount = 0

    fun read(): List<JourneyWithPoints> {
        while (advance() != XmlPullParser.START_TAG) {
            if (xml.eventType == XmlPullParser.END_DOCUMENT) throw IOException("Missing GPX root")
        }
        namespace = xml.namespace.orEmpty()
        if (!at("gpx") || namespace !in GPX_NAMESPACES) throw IOException("Expected a GPX document")
        val tracks = buildList {
            children {
                if (at("trk")) readTrack()?.let { add(it) } else skipElement()
            }
        }
        while (advance() != XmlPullParser.END_DOCUMENT) {
            if (xml.eventType == XmlPullParser.START_TAG) throw IOException("Unexpected XML root")
        }
        if (tracks.isEmpty()) throw IOException("GPX contains no track points")
        return tracks
    }

    private fun readTrack(): JourneyWithPoints? {
        var name: String? = null
        var segment = 0
        var startedAt: Long? = null
        var elapsed = 0L
        val points = buildList {
            children {
                when {
                    at("name") -> name = xml.nextText().trim().take(200).ifBlank { null }
                    at("trkseg") -> {
                        var firstTime: Long? = null
                        var lastTime: Long? = null
                        children {
                            if (at("trkpt")) {
                                if (++pointCount > MAX_POINTS) throw IOException("Too many GPX points")
                                val point = readPoint(segment)
                                point.recordedAtMillis?.let { time ->
                                    if (startedAt == null) startedAt = time
                                    if (firstTime == null) firstTime = time
                                    lastTime = time
                                }
                                add(point)
                            } else {
                                skipElement()
                            }
                        }
                        val first = firstTime
                        val last = lastTime
                        if (first != null && last != null && last > first) {
                            elapsed = Math.addExact(elapsed, Math.subtractExact(last, first))
                        }
                        segment++
                    }
                    else -> skipElement()
                }
            }
        }
        if (points.isEmpty()) return null
        return JourneyWithPoints(
            JourneyEntity(
                startedAtMillis = startedAt ?: importedAtMillis,
                endedAtMillis = importedAtMillis,
                elapsedMillis = elapsed,
                imported = true,
                name = name,
            ),
            points,
        )
    }

    private fun readPoint(segment: Int): JourneyPointEntity {
        val latitude = xml.getAttributeValue(null, "lat")?.toDoubleOrNull()
        val longitude = xml.getAttributeValue(null, "lon")?.toDoubleOrNull()
        if (latitude == null || latitude !in -90.0..90.0 || longitude == null || longitude !in -180.0..180.0) {
            throw IOException("Invalid GPX coordinates")
        }
        var timeMillis: Long? = null
        var subMillisNanos = 0
        children {
            if (at("time")) {
                val time = OffsetDateTime.parse(xml.nextText().trim()).toInstant()
                timeMillis = time.toEpochMilli()
                subMillisNanos = time.nano % 1_000_000
            } else {
                skipElement()
            }
        }
        return JourneyPointEntity(
            journeyId = 0,
            segment = segment,
            recordedAtMillis = timeMillis,
            latitude = latitude,
            longitude = longitude,
            recordedAtSubMillisNanos = subMillisNanos,
        )
    }

    private fun at(name: String) = xml.name == name && xml.namespace.orEmpty() == namespace

    private inline fun children(readChild: () -> Unit) {
        while (true) {
            when (advance()) {
                XmlPullParser.START_TAG -> readChild()
                XmlPullParser.END_TAG -> return
                XmlPullParser.END_DOCUMENT -> throw IOException("Incomplete GPX element")
            }
        }
    }

    private fun skipElement() {
        val depth = xml.depth
        do {
            val event = advance()
            if (event == XmlPullParser.END_DOCUMENT) throw IOException("Incomplete GPX element")
        } while (event != XmlPullParser.END_TAG || xml.depth != depth)
    }

    private fun advance(): Int {
        context.ensureActive()
        val event = xml.nextToken()
        if (event == XmlPullParser.DOCDECL) throw IOException("GPX document types are unsupported")
        return event
    }
}

private val GPX_NAMESPACES = setOf("", "http://www.topografix.com/GPX/1/0", GPX_NAMESPACE)
private const val MAX_POINTS = 250_000
private const val MAX_BYTES = 64L * 1024 * 1024

private class LimitedGpxInput(input: InputStream) : FilterInputStream(input) {
    private var remaining = MAX_BYTES

    override fun read(): Int = super.read().also { if (it >= 0) consume(1) }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        super.read(buffer, offset, minOf(length, (remaining + 1).toInt()))
            .also { if (it > 0) consume(it) }

    private fun consume(bytes: Int) {
        remaining -= bytes
        if (remaining < 0) throw IOException("GPX file is too large")
    }
}
