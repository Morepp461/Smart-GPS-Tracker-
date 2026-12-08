package com.example.gpx

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.format.DateTimeParseException

/**
 * Defensive GPX 1.0/1.1 reader. It never resolves external entities and imposes
 * explicit point and file-size limits to avoid unbounded work on imported files.
 */
class GpxParser(
    private val maxPoints: Int = 500_000,
    private val maxBytes: Long = 40L * 1024L * 1024L
) {
    fun parse(input: InputStream): GpxDocument {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= maxBytes) { "GPX file exceeds the 40 MB import limit." }
            output.write(buffer, 0, read)
        }
        val bytes = output.toByteArray()

        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        runCatching { parser.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { parser.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        parser.setInput(bytes.inputStream(), "UTF-8")

        var version = ""
        var creator: String? = null
        val waypoints = mutableListOf<GpxPoint>()
        val routes = mutableListOf<GpxRoute>()
        val tracks = mutableListOf<GpxTrack>()
        var currentPoint: PointBuilder? = null
        var currentRouteName: String? = null
        var currentRoutePoints: MutableList<GpxPoint>? = null
        var currentTrackName: String? = null
        var currentTrackSegments = mutableListOf<GpxSegment>()
        var currentSegmentPoints: MutableList<GpxPoint>? = null
        var pointKind: String? = null
        var textTarget: String? = null
        val text = StringBuilder()
        var count = 0

        fun finishPoint() {
            val point = currentPoint?.build() ?: return
            count++
            require(count <= maxPoints) { "GPX contains too many points (limit: $maxPoints)." }
            when (pointKind) {
                "wpt" -> waypoints += point
                "rtept" -> currentRoutePoints?.add(point)
                "trkpt" -> currentSegmentPoints?.add(point)
            }
            currentPoint = null
            pointKind = null
        }

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.DOCDECL -> error("GPX document types and external entities are not allowed.")
                XmlPullParser.START_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "gpx" -> {
                            version = parser.getAttributeValue(null, "version").orEmpty()
                            creator = parser.getAttributeValue(null, "creator")
                        }
                        "wpt", "rtept", "trkpt" -> {
                            val lat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull()
                            val lon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull()
                            require(lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                                "GPX contains an invalid coordinate."
                            }
                            currentPoint = PointBuilder(lat, lon)
                            pointKind = tag
                        }
                        "rte" -> currentRoutePoints = mutableListOf()
                        "trk" -> {
                            currentTrackName = null
                            currentTrackSegments = mutableListOf()
                        }
                        "trkseg" -> currentSegmentPoints = mutableListOf()
                        "ele", "time", "name", "desc" -> {
                            if (currentPoint != null || tag == "name" && (currentRoutePoints != null || currentTrackName == null)) {
                                textTarget = tag
                                text.setLength(0)
                            }
                        }
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> if (textTarget != null) text.append(parser.text)
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.substringAfter(':')
                    when (tag) {
                        "ele", "time", "name", "desc" -> {
                            val value = text.toString().trim()
                            if (currentPoint != null) {
                                when (textTarget) {
                                    "ele" -> currentPoint?.elevation = value.toDoubleOrNull()
                                    "time" -> currentPoint?.timestamp = parseTimestamp(value)
                                    "name" -> currentPoint?.name = value.ifBlank { null }
                                    "desc" -> currentPoint?.description = value.ifBlank { null }
                                }
                            } else if (tag == "name" && value.isNotBlank()) {
                                if (currentRoutePoints != null) currentRouteName = value
                                else if (currentTrackSegments.isNotEmpty() || currentTrackName == null) currentTrackName = value
                            }
                            textTarget = null
                            text.setLength(0)
                        }
                        "wpt", "rtept", "trkpt" -> finishPoint()
                        "rte" -> {
                            routes += GpxRoute(currentRouteName, currentRoutePoints.orEmpty().toList())
                            currentRouteName = null
                            currentRoutePoints = null
                        }
                        "trkseg" -> {
                            currentTrackSegments += GpxSegment(currentSegmentPoints.orEmpty().toList())
                            currentSegmentPoints = null
                        }
                        "trk" -> {
                            tracks += GpxTrack(currentTrackName, currentTrackSegments.toList())
                            currentTrackName = null
                            currentTrackSegments = mutableListOf()
                        }
                    }
                }
            }
            event = parser.next()
        }

        require(version == "1.0" || version == "1.1") { "Only GPX 1.0 and GPX 1.1 are supported." }
        require(waypoints.isNotEmpty() || routes.any { it.points.isNotEmpty() } || tracks.any { it.points.isNotEmpty() }) {
            "GPX file does not contain any route or track points."
        }
        return GpxDocument(version, creator, waypoints, routes, tracks)
    }

    private fun parseTimestamp(value: String): Long? = try {
        Instant.parse(value).toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }

    private data class PointBuilder(
        val latitude: Double,
        val longitude: Double,
        var elevation: Double? = null,
        var timestamp: Long? = null,
        var name: String? = null,
        var description: String? = null
    ) {
        fun build() = GpxPoint(latitude, longitude, elevation, timestamp, name, description)
    }
}
