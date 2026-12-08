package com.example.gpx

import kotlin.math.*

data class RouteMatch(
    val nearestDistanceMeters: Double,
    val progressFraction: Double,
    val nearestSegmentIndex: Int
)

object RouteMatcher {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    /** Finds the nearest point on any route segment, not merely the nearest GPX vertex. */
    fun match(latitude: Double, longitude: Double, route: List<GpxPoint>): RouteMatch? {
        if (route.size < 2 || latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
        var bestDistance = Double.POSITIVE_INFINITY
        var bestIndex = -1
        var bestProgress = 0.0
        val segmentLengths = DoubleArray(route.size - 1) { i -> distance(route[i], route[i + 1]) }
        val totalLength = segmentLengths.sum().takeIf { it > 0.0 } ?: return null
        var traversed = 0.0

        for (i in 0 until route.lastIndex) {
            val a = project(route[i], latitude, longitude)
            val b = project(route[i + 1], latitude, longitude)
            val px = -a.first
            val py = -a.second
            val dx = b.first - a.first
            val dy = b.second - a.second
            val denom = dx * dx + dy * dy
            val t = if (denom == 0.0) 0.0 else ((px * dx + py * dy) / denom).coerceIn(0.0, 1.0)
            val nearestX = a.first + t * dx
            val nearestY = a.second + t * dy
            val d = hypot(nearestX, nearestY)
            if (d < bestDistance) {
                bestDistance = d
                bestIndex = i
                bestProgress = (traversed + segmentLengths[i] * t) / totalLength
            }
            traversed += segmentLengths[i]
        }
        return RouteMatch(bestDistance, bestProgress.coerceIn(0.0, 1.0), bestIndex)
    }


    /** Matches independent GPX track segments without inventing a line across segment gaps. */
    fun matchSegments(
        latitude: Double,
        longitude: Double,
        segments: List<List<GpxPoint>>
    ): RouteMatch? {
        val usable = segments.filter { it.size >= 2 }
        if (usable.isEmpty()) return null
        val lengths = usable.map { segment ->
            segment.zipWithNext().sumOf { (a, b) -> distance(a, b) }
        }
        val totalLength = lengths.sum().takeIf { it > 0.0 } ?: return null
        var precedingLength = 0.0
        var best: RouteMatch? = null
        usable.forEachIndexed { index, segment ->
            val local = match(latitude, longitude, segment)
            if (local != null && (best == null || local.nearestDistanceMeters < best!!.nearestDistanceMeters)) {
                best = RouteMatch(
                    nearestDistanceMeters = local.nearestDistanceMeters,
                    progressFraction = ((precedingLength + local.progressFraction * lengths[index]) / totalLength).coerceIn(0.0, 1.0),
                    nearestSegmentIndex = index
                )
            }
            precedingLength += lengths[index]
        }
        return best
    }

    fun distance(a: GpxPoint, b: GpxPoint): Double {
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    private fun project(point: GpxPoint, latitude: Double, longitude: Double): Pair<Double, Double> {
        val lat0 = Math.toRadians(latitude)
        val x = Math.toRadians(point.longitude - longitude) * cos(lat0) * EARTH_RADIUS_METERS
        val y = Math.toRadians(point.latitude - latitude) * EARTH_RADIUS_METERS
        return x to y
    }
}
