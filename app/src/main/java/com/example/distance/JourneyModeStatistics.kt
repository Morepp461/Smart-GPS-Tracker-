package com.example.distance

import com.example.database.JourneyEntity
import com.example.database.JourneySegmentEntity
import com.example.database.LocationSampleEntity
import com.example.model.TransportMode

data class ModeJourneyMetrics(
    val countByMode: Map<TransportMode, Int>,
    val distanceByMode: Map<TransportMode, Double>
)

object JourneyModeStatistics {
    private const val MAX_ROUTE_GAP_MS = 30_000L

    /**
     * A completed journey contributes once to each active transport mode.
     * Distance is calculated from consecutive valid GPS samples only when
     * both samples belong to the same ACTIVE segment. Pauses, mode changes,
     * recovery boundaries and long GPS gaps are never bridged.
     *
     * Legacy journeys without segment records retain their stored primary
     * mode and distance. Multi-mode journeys without usable samples do not
     * receive an invented duration-based distance allocation.
     */
    fun calculate(
        journeys: List<JourneyEntity>,
        allSegments: List<JourneySegmentEntity>,
        allSamples: List<LocationSampleEntity>
    ): ModeJourneyMetrics {
        val countByMode = mutableMapOf<TransportMode, Int>()
        val distanceByMode = mutableMapOf<TransportMode, Double>()
        val samplesByJourney = allSamples
            .asSequence()
            .filter { it.isValid }
            .groupBy { it.journeyId }
            .mapValues { (_, samples) -> samples.sortedBy { it.timestampMs } }
        val segmentsByJourney = allSegments.groupBy { it.journeyId }

        journeys.forEach journeyLoop@{ journey ->
            val journeySegments = segmentsByJourney[journey.id].orEmpty()
            val activeSegments = journeySegments
                .filter { it.segmentType == "ACTIVE" }
                .sortedBy { it.startTimestampMs }

            if (activeSegments.isEmpty()) {
                countByMode[journey.transportMode] =
                    (countByMode[journey.transportMode] ?: 0) + 1
                distanceByMode[journey.transportMode] =
                    (distanceByMode[journey.transportMode] ?: 0.0) + journey.totalDistanceMeters
                return@journeyLoop
            }

            activeSegments.map { it.transportMode }.distinct().forEach { mode ->
                countByMode[mode] = (countByMode[mode] ?: 0) + 1
            }

            val journeySamples = samplesByJourney[journey.id].orEmpty()

            if (journeySamples.size < 2) {
                val onlyMode = activeSegments.map { it.transportMode }.distinct().singleOrNull()
                if (onlyMode != null) {
                    distanceByMode[onlyMode] =
                        (distanceByMode[onlyMode] ?: 0.0) + journey.totalDistanceMeters
                }
                return@journeyLoop
            }

            journeySamples.zipWithNext().forEach pairLoop@{ (previous, current) ->
                val deltaMs = current.timestampMs - previous.timestampMs
                if (deltaMs <= 0L || deltaMs > MAX_ROUTE_GAP_MS) return@pairLoop
                val crossesPause = journeySegments.any { segment ->
                    (segment.segmentType == "PAUSED_MANUAL" || segment.segmentType == "PAUSED_AUTO") &&
                        segment.startTimestampMs < current.timestampMs &&
                        (segment.endTimestampMs ?: Long.MAX_VALUE) > previous.timestampMs
                }
                if (crossesPause) return@pairLoop

                // Choosing the latest matching segment handles a boundary sample
                // shared by adjacent segments: the next pair belongs to the new one.
                val segment = activeSegments.lastOrNull { candidate ->
                    previous.timestampMs >= candidate.startTimestampMs &&
                        current.timestampMs <=
                        (candidate.endTimestampMs ?: Long.MAX_VALUE)
                } ?: return@pairLoop

                val distanceMeters = DistanceCalculator.haversineDistanceMeters(
                    previous.latitude,
                    previous.longitude,
                    current.latitude,
                    current.longitude
                )
                if (!distanceMeters.isFinite() || distanceMeters <= 0.0) return@pairLoop

                distanceByMode[segment.transportMode] =
                    (distanceByMode[segment.transportMode] ?: 0.0) + distanceMeters
            }
        }

        return ModeJourneyMetrics(
            countByMode = countByMode,
            distanceByMode = distanceByMode
        )
    }
}
