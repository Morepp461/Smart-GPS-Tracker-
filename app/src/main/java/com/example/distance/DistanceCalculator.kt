package com.example.distance

import com.example.database.LocationSampleEntity
import com.example.database.JourneySegmentEntity
import com.example.model.TransportMode
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class ElevationStats(
    val minMeters: Double,
    val maxMeters: Double,
    val gainMeters: Double
)

object DistanceCalculator {
    private const val EARTH_RADIUS_METERS = 6_371_008.8

    fun haversineDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2).pow(2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2).pow(2)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_METERS * c
    }

    fun calculateSpeedKmh(distanceMeters: Double, deltaTimeMs: Long): Double {
        if (deltaTimeMs <= 0L || distanceMeters < 0.0) return 0.0
        val hours = deltaTimeMs / 3_600_000.0
        val km = distanceMeters / 1000.0
        return if (hours > 0.0) km / hours else 0.0
    }

    fun calculateAverageSpeedKmh(distanceMeters: Double, durationMs: Long): Double {
        if (durationMs <= 1000L || distanceMeters <= 0.0) return 0.0
        val hours = durationMs / 3_600_000.0
        return (distanceMeters / 1000.0) / hours
    }

    fun estimateCaloriesKcal(
        mode: TransportMode,
        movingTimeMs: Long,
        distanceMeters: Double,
        assumedWeightKg: Double = 70.0
    ): Double {
        if (movingTimeMs <= 0L || distanceMeters <= 5.0) return 0.0
        val hours = movingTimeMs / 3_600_000.0
        return (mode.metValue * assumedWeightKg * hours).coerceAtLeast(0.0)
    }

    /**
     * Estimates energy by active transport segment. Moving time is distributed
     * across active segments by their recorded duration; paused segments are excluded.
     * This is an estimate, not a measured calorie value.
     */
    fun estimateCaloriesBySegments(
        segments: List<JourneySegmentEntity>,
        movingTimeMs: Long,
        distanceMeters: Double,
        asOfTimestampMs: Long,
        assumedWeightKg: Double = 70.0
    ): Double {
        if (movingTimeMs <= 0L || distanceMeters <= 5.0 || assumedWeightKg <= 0.0) return 0.0

        val activeSegments = segments.filter { it.segmentType == "ACTIVE" }
        val durations = activeSegments.map { segment ->
            ((segment.endTimestampMs ?: asOfTimestampMs) - segment.startTimestampMs).coerceAtLeast(0L)
        }
        val totalActiveDuration = durations.sum()
        if (totalActiveDuration <= 0L) return 0.0

        return activeSegments.zip(durations).sumOf { (segment, segmentDurationMs) ->
            val allocatedMovingMs = movingTimeMs.toDouble() *
                segmentDurationMs.toDouble() / totalActiveDuration.toDouble()
            segment.transportMode.metValue * assumedWeightKg *
                (allocatedMovingMs / 3_600_000.0)
        }.coerceAtLeast(0.0)
    }

    fun computeElevationStats(samples: List<LocationSampleEntity>): ElevationStats? {
        val altitudes = samples.filter { sample ->
            sample.isValid &&
                sample.altitudeMeters != null &&
                (sample.verticalAccuracyMeters == null || sample.verticalAccuracyMeters <= 45f)
        }.mapNotNull { it.altitudeMeters }

        if (altitudes.size < 2) return null

        var minAlt = altitudes.first()
        var maxAlt = altitudes.first()
        var gain = 0.0
        var lastReference = altitudes.first()

        for (i in 1 until altitudes.size) {
            val alt = altitudes[i]
            if (alt < minAlt) minAlt = alt
            if (alt > maxAlt) maxAlt = alt
            val diff = alt - lastReference
            if (diff >= 2.5) {
                gain += diff
                lastReference = alt
            } else if (diff <= -2.5) {
                lastReference = alt
            }
        }
        return ElevationStats(minMeters = minAlt, maxMeters = maxAlt, gainMeters = gain)
    }
}
