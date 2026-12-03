package com.example.distance

import com.example.database.JourneyEntity
import com.example.database.JourneySegmentEntity
import com.example.model.TransportMode

data class ModeJourneyMetrics(
    val countByMode: Map<TransportMode, Int>,
    val distanceByMode: Map<TransportMode, Double>
)

object JourneyModeStatistics {
    /**
     * A completed journey contributes once to each mode it actually used.
     * Its distance is apportioned across active segments by segment duration.
     * Legacy journeys without segments fall back to their stored primary mode.
     */
    fun calculate(
        journeys: List<JourneyEntity>,
        allSegments: List<JourneySegmentEntity>
    ): ModeJourneyMetrics {
        val countByMode = mutableMapOf<TransportMode, Int>()
        val distanceByMode = mutableMapOf<TransportMode, Double>()

        journeys.forEach { journey ->
            val activeSegments = allSegments.filter {
                it.journeyId == journey.id && it.segmentType == "ACTIVE"
            }
            if (activeSegments.isEmpty()) {
                countByMode[journey.transportMode] = (countByMode[journey.transportMode] ?: 0) + 1
                distanceByMode[journey.transportMode] =
                    (distanceByMode[journey.transportMode] ?: 0.0) + journey.totalDistanceMeters
                return@forEach
            }

            val durationsByMode = activeSegments.groupBy { it.transportMode }.mapValues { (_, segments) ->
                segments.sumOf { segment ->
                    ((segment.endTimestampMs ?: journey.endTimestampMs ?: journey.lastUpdatedAtMs) -
                        segment.startTimestampMs).coerceAtLeast(0L)
                }
            }
            val totalDuration = durationsByMode.values.sum()
            if (totalDuration <= 0L) {
                countByMode[journey.transportMode] = (countByMode[journey.transportMode] ?: 0) + 1
                distanceByMode[journey.transportMode] =
                    (distanceByMode[journey.transportMode] ?: 0.0) + journey.totalDistanceMeters
                return@forEach
            }

            durationsByMode.forEach { (mode, durationMs) ->
                countByMode[mode] = (countByMode[mode] ?: 0) + 1
                val apportionedDistance = journey.totalDistanceMeters *
                    durationMs.toDouble() / totalDuration.toDouble()
                distanceByMode[mode] = (distanceByMode[mode] ?: 0.0) + apportionedDistance
            }
        }

        return ModeJourneyMetrics(countByMode = countByMode, distanceByMode = distanceByMode)
    }
}
