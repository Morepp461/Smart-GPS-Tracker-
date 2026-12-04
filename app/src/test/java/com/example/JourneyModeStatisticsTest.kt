package com.example

import com.example.database.JourneyEntity
import com.example.database.JourneySegmentEntity
import com.example.database.LocationSampleEntity
import com.example.distance.DistanceCalculator
import com.example.distance.JourneyModeStatistics
import com.example.model.JourneyStatus
import com.example.model.TransportMode
import org.junit.Assert.assertEquals
import org.junit.Test

class JourneyModeStatisticsTest {
    @Test
    fun `distance uses valid GPS pairs within each active mode segment and excludes pauses`() {
        val start = 1_700_000_000_000L
        val journey = JourneyEntity(
            id = 7L,
            name = "Mixed commute",
            transportMode = TransportMode.WALKING,
            startTimestampMs = start,
            endTimestampMs = start + 40_000L,
            status = JourneyStatus.COMPLETED,
            totalDistanceMeters = 111.0
        )
        val segments = listOf(
            JourneySegmentEntity(
                1L, 7L, "ACTIVE", TransportMode.WALKING, null,
                start, start + 10_000L
            ),
            JourneySegmentEntity(
                2L, 7L, "PAUSED_MANUAL", TransportMode.WALKING, null,
                start + 10_000L, start + 20_000L
            ),
            JourneySegmentEntity(
                3L, 7L, "ACTIVE", TransportMode.BUS, null,
                start + 20_000L, start + 40_000L
            )
        )
        val samples = listOf(
            sample(1L, start, 0.0),
            sample(2L, start + 10_000L, 0.0001),
            // The next pair crosses the manual pause and must not be counted.
            sample(3L, start + 20_000L, 0.0001),
            sample(4L, start + 30_000L, 0.001)
        )

        val result = JourneyModeStatistics.calculate(listOf(journey), segments, samples)
        val walkingDistance = DistanceCalculator.haversineDistanceMeters(0.0, 0.0, 0.0001, 0.0)
        val busDistance = DistanceCalculator.haversineDistanceMeters(0.0001, 0.0, 0.001, 0.0)

        assertEquals(1, result.countByMode[TransportMode.WALKING])
        assertEquals(1, result.countByMode[TransportMode.BUS])
        assertEquals(walkingDistance, result.distanceByMode[TransportMode.WALKING]!!, 0.001)
        assertEquals(busDistance, result.distanceByMode[TransportMode.BUS]!!, 0.001)
    }

    @Test
    fun `long GPS gaps are not included in mode distance`() {
        val start = 1_700_000_000_000L
        val journey = JourneyEntity(
            id = 8L,
            name = "GPS gap",
            transportMode = TransportMode.CAR,
            startTimestampMs = start,
            endTimestampMs = start + 90_000L,
            status = JourneyStatus.COMPLETED,
            totalDistanceMeters = 500.0
        )
        val segments = listOf(
            JourneySegmentEntity(
                1L, 8L, "ACTIVE", TransportMode.CAR, null,
                start, start + 90_000L
            )
        )
        val samples = listOf(
            sample(1L, start, 0.0, journeyId = 8L),
            sample(2L, start + 45_000L, 0.005, journeyId = 8L)
        )

        val result = JourneyModeStatistics.calculate(listOf(journey), segments, samples)

        assertEquals(1, result.countByMode[TransportMode.CAR])
        assertEquals(null, result.distanceByMode[TransportMode.CAR])
    }

    @Test
    fun `recovery boundary does not bridge samples across adjacent active segments`() {
        val start = 1_700_000_000_000L
        val journey = JourneyEntity(
            id = 10L,
            name = "Recovered journey",
            transportMode = TransportMode.WALKING,
            startTimestampMs = start,
            endTimestampMs = start + 30_000L,
            status = JourneyStatus.COMPLETED,
            totalDistanceMeters = 100.0
        )
        val segments = listOf(
            JourneySegmentEntity(
                1L, 10L, "ACTIVE", TransportMode.WALKING, null,
                start, start + 10_000L
            ),
            // Same-mode adjacent ACTIVE segment represents a recovered session.
            JourneySegmentEntity(
                2L, 10L, "ACTIVE", TransportMode.WALKING, null,
                start + 10_000L, start + 30_000L
            )
        )
        val samples = listOf(
            sample(1L, start, 0.0, journeyId = 10L),
            sample(2L, start + 20_000L, 0.001, journeyId = 10L)
        )

        val result = JourneyModeStatistics.calculate(listOf(journey), segments, samples)

        assertEquals(1, result.countByMode[TransportMode.WALKING])
        assertEquals(null, result.distanceByMode[TransportMode.WALKING])
    }

    @Test
    fun `pause segments from another journey do not remove this journey distance`() {
        val start = 1_700_000_000_000L
        val journey = JourneyEntity(
            id = 12L,
            name = "Independent journey",
            transportMode = TransportMode.BICYCLE,
            startTimestampMs = start,
            endTimestampMs = start + 20_000L,
            status = JourneyStatus.COMPLETED,
            totalDistanceMeters = 11.0
        )
        val segments = listOf(
            JourneySegmentEntity(
                1L, 12L, "ACTIVE", TransportMode.BICYCLE, null,
                start, start + 20_000L
            ),
            JourneySegmentEntity(
                2L, 99L, "PAUSED_MANUAL", TransportMode.WALKING, null,
                start + 5_000L, start + 15_000L
            )
        )
        val samples = listOf(
            sample(1L, start, 0.0, journeyId = 12L),
            sample(2L, start + 10_000L, 0.0001, journeyId = 12L)
        )

        val result = JourneyModeStatistics.calculate(listOf(journey), segments, samples)
        val expected = DistanceCalculator.haversineDistanceMeters(0.0, 0.0, 0.0001, 0.0)

        assertEquals(expected, result.distanceByMode[TransportMode.BICYCLE]!!, 0.001)
    }

    @Test
    fun `legacy journey without segments keeps its stored primary mode distance`() {
        val journey = JourneyEntity(
            id = 9L,
            name = "Legacy",
            transportMode = TransportMode.BICYCLE,
            startTimestampMs = 1_700_000_000_000L,
            status = JourneyStatus.COMPLETED,
            totalDistanceMeters = 1_250.0
        )

        val result = JourneyModeStatistics.calculate(listOf(journey), emptyList(), emptyList())

        assertEquals(1, result.countByMode[TransportMode.BICYCLE])
        assertEquals(1_250.0, result.distanceByMode[TransportMode.BICYCLE]!!, 0.001)
    }

    private fun sample(
        id: Long,
        timestampMs: Long,
        latitude: Double,
        journeyId: Long = 7L
    ) = LocationSampleEntity(
        id = id,
        journeyId = journeyId,
        latitude = latitude,
        longitude = 0.0,
        timestampMs = timestampMs,
        horizontalAccuracyMeters = 3f,
        isValid = true
    )
}
