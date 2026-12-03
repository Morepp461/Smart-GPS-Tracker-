package com.example

import com.example.database.JourneySegmentEntity
import com.example.distance.DistanceCalculator
import com.example.model.TransportMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SegmentCaloriesTest {
    @Test
    fun `calories use each active mode and ignore paused segments`() {
        val start = 1_700_000_000_000L
        val segments = listOf(
            JourneySegmentEntity(
                journeyId = 1L,
                segmentType = "ACTIVE",
                transportMode = TransportMode.WALKING,
                startTimestampMs = start,
                endTimestampMs = start + 300_000L
            ),
            JourneySegmentEntity(
                journeyId = 1L,
                segmentType = "PAUSED_MANUAL",
                transportMode = TransportMode.BUS,
                startTimestampMs = start + 300_000L,
                endTimestampMs = start + 600_000L
            ),
            JourneySegmentEntity(
                journeyId = 1L,
                segmentType = "ACTIVE",
                transportMode = TransportMode.BUS,
                startTimestampMs = start + 600_000L,
                endTimestampMs = start + 900_000L
            )
        )

        val result = DistanceCalculator.estimateCaloriesBySegments(
            segments = segments,
            movingTimeMs = 600_000L,
            distanceMeters = 2_000.0,
            asOfTimestampMs = start + 900_000L
        )
        val expected = (
            TransportMode.WALKING.metValue * 70.0 * (300_000.0 / 600_000.0) / 3_600_000.0 +
            TransportMode.BUS.metValue * 70.0 * (300_000.0 / 600_000.0) / 3_600_000.0
        ) * 600_000.0
        assertTrue(result > 0.0)
        assertEquals(expected, result, 0.0001)
    }

    @Test
    fun `calories are unavailable when no active segment exists`() {
        val start = 1_700_000_000_000L
        val paused = JourneySegmentEntity(
            journeyId = 1L,
            segmentType = "PAUSED_MANUAL",
            transportMode = TransportMode.WALKING,
            startTimestampMs = start,
            endTimestampMs = start + 300_000L
        )
        assertEquals(
            0.0,
            DistanceCalculator.estimateCaloriesBySegments(
                segments = listOf(paused),
                movingTimeMs = 120_000L,
                distanceMeters = 1_000.0,
                asOfTimestampMs = start + 300_000L
            ),
            0.0
        )
    }
}
