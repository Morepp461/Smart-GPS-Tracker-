package com.example

import com.example.database.JourneyEntity
import com.example.database.JourneySegmentEntity
import com.example.distance.JourneyModeStatistics
import com.example.model.JourneyStatus
import com.example.model.TransportMode
import org.junit.Assert.assertEquals
import org.junit.Test

class JourneyModeStatisticsTest {
    @Test
    fun `distance is apportioned by active segment duration and paused segments are ignored`() {
        val start = 1_700_000_000_000L
        val journey = JourneyEntity(
            id = 7L,
            name = "Mixed commute",
            transportMode = TransportMode.WALKING,
            startTimestampMs = start,
            endTimestampMs = start + 1_800_000L,
            status = JourneyStatus.COMPLETED,
            totalDistanceMeters = 3_000.0
        )
        val segments = listOf(
            JourneySegmentEntity(1L, 7L, "ACTIVE", TransportMode.WALKING, null, start, start + 600_000L),
            JourneySegmentEntity(2L, 7L, "PAUSED_MANUAL", TransportMode.BUS, null, start + 600_000L, start + 900_000L),
            JourneySegmentEntity(3L, 7L, "ACTIVE", TransportMode.BUS, null, start + 900_000L, start + 2_100_000L)
        )

        val result = JourneyModeStatistics.calculate(listOf(journey), segments)

        assertEquals(1, result.countByMode[TransportMode.WALKING])
        assertEquals(1, result.countByMode[TransportMode.BUS])
        assertEquals(1_000.0, result.distanceByMode[TransportMode.WALKING]!!, 0.001)
        assertEquals(2_000.0, result.distanceByMode[TransportMode.BUS]!!, 0.001)
    }
}
