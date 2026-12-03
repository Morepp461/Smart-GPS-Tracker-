package com.example

import com.example.location.LocationValidator
import com.example.location.RawGpsFix
import com.example.model.GpsProfile
import com.example.model.TransportMode
import com.example.model.ValidationRejectionReason
import org.junit.Assert.assertEquals
import org.junit.Test

class LocationTimestampValidationTest {
    @Test
    fun `future GPS timestamp is rejected`() {
        val validator = LocationValidator()
        val result = validator.validate(
            fix = RawGpsFix(
                latitude = -7.9,
                longitude = 112.6,
                timestampMs = System.currentTimeMillis() + 120_000L,
                horizontalAccuracyMeters = 5f
            ),
            mode = TransportMode.WALKING,
            profile = GpsProfile.BALANCED
        )
        assertEquals(false, result.isValid)
        assertEquals(ValidationRejectionReason.NON_MONOTONIC_TIMESTAMP, result.rejectionReason)
    }
}
