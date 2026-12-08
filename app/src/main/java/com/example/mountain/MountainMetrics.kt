package com.example.mountain

import kotlin.math.abs

data class AltitudeSample(
    val timestampMs: Long,
    val altitudeMeters: Double?,
    val verticalAccuracyMeters: Float?
)

data class ElevationSummary(
    val filteredAltitudeMeters: Double?,
    val minimumAltitudeMeters: Double?,
    val maximumAltitudeMeters: Double?,
    val gainMeters: Double,
    val lossMeters: Double,
    val verticalSpeedMetersPerHour: Double?
)

object MountainMetrics {
    /**
     * Filters altitude independently of raw GPS samples. A point with poor vertical
     * accuracy is ignored; gain/loss use a deadband to suppress stationary GPS jitter.
     */
    fun summarize(
        samples: List<AltitudeSample>,
        maxVerticalAccuracyMeters: Float = 20f,
        deadbandMeters: Double = 2.5
    ): ElevationSummary {
        val usable = samples.asSequence()
            .filter { it.altitudeMeters?.isFinite() == true }
            .filter { it.verticalAccuracyMeters == null || it.verticalAccuracyMeters <= maxVerticalAccuracyMeters }
            .sortedBy { it.timestampMs }
            .toList()
        if (usable.isEmpty()) return ElevationSummary(null, null, null, 0.0, 0.0, null)

        var filtered = usable.first().altitudeMeters!!
        var anchor = filtered
        var gain = 0.0
        var loss = 0.0
        var latestDelta = 0.0
        var latestSeconds = 0.0
        val filteredValues = mutableListOf<Double>(filtered)

        usable.drop(1).forEachIndexed { index, sample ->
            val previousSample = usable[index]
            val raw = sample.altitudeMeters!!
            // Conservative low-pass filter: 35% new sample, 65% prior filtered value.
            filtered += (raw - filtered) * 0.35
            val delta = filtered - anchor
            if (abs(delta) >= deadbandMeters) {
                if (delta > 0) gain += delta else loss += -delta
                anchor = filtered
                latestDelta = delta
                latestSeconds = ((sample.timestampMs - previousSample.timestampMs) / 1000.0).coerceAtLeast(0.0)
            }
            filteredValues += filtered
        }

        val firstTime = usable.first().timestampMs
        val lastTime = usable.last().timestampMs
        val verticalSpeed = if (latestSeconds > 0.0) latestDelta / latestSeconds * 3600.0 else null
        return ElevationSummary(
            filteredAltitudeMeters = filtered,
            minimumAltitudeMeters = filteredValues.minOrNull(),
            maximumAltitudeMeters = filteredValues.maxOrNull(),
            gainMeters = gain,
            lossMeters = loss,
            verticalSpeedMetersPerHour = verticalSpeed?.takeIf { it.isFinite() && lastTime >= firstTime }
        )
    }
}
