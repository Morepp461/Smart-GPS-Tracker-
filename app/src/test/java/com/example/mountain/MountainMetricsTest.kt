package com.example.mountain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MountainMetricsTest {
    @Test fun filtersPoorVerticalAccuracy() {
        val result = MountainMetrics.summarize(listOf(
            AltitudeSample(1_000, 100.0, 3f),
            AltitudeSample(2_000, 160.0, 80f),
            AltitudeSample(3_000, 105.0, 3f)
        ))
        assertEquals(0.0, result.gainMeters, 0.01)
        assertEquals(0.0, result.lossMeters, 0.01)
    }

    @Test fun unavailableWhenNoUsableAltitude() {
        val result = MountainMetrics.summarize(listOf(AltitudeSample(1_000, null, null)))
        assertNull(result.filteredAltitudeMeters)
    }
}
