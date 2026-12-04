package com.example

import com.example.distance.DistanceCalculator
import com.example.location.LocationValidator
import com.example.location.LocationSamplingPolicy
import com.example.location.RawGpsFix
import com.example.model.GpsProfile
import com.example.model.JourneyStatus
import com.example.model.TransportMode
import com.example.model.ValidationRejectionReason
import com.example.timer.JourneyTimer
import com.example.tracking.AutoPauseAction
import com.example.tracking.AutoPauseController
import com.example.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingEngineUnitTest {

    @Test
    fun `location validator rejects poor accuracy and accepts good fix`() {
        val validator = LocationValidator()
        val poor = RawGpsFix(
            latitude = -6.2000,
            longitude = 106.8166,
            timestampMs = 1_000L,
            horizontalAccuracyMeters = 85f
        )
        val poorRes = validator.validate(poor, TransportMode.WALKING, GpsProfile.BALANCED)
        assertFalse(poorRes.isValid)
        assertEquals(ValidationRejectionReason.POOR_ACCURACY, poorRes.rejectionReason)

        val good = poor.copy(horizontalAccuracyMeters = 10f, timestampMs = 2_000L)
        val goodRes = validator.validate(good, TransportMode.WALKING, GpsProfile.BALANCED)
        assertTrue(goodRes.isValid)
    }

    @Test
    fun `location validator treats long GPS outage as a gap and does not infer distance`() {
        val validator = LocationValidator()
        val first = RawGpsFix(-6.200000, 106.816600, 10_000L, 8f)
        assertTrue(validator.validate(first, TransportMode.CAR, GpsProfile.BALANCED).isValid)

        val afterGap = RawGpsFix(-6.205000, 106.816600, 70_001L, 8f)
        val gapResult = validator.validate(afterGap, TransportMode.CAR, GpsProfile.BALANCED)

        assertTrue(gapResult.isValid)
        assertEquals(0.0, gapResult.distanceAddedMeters, 0.001)

        val next = RawGpsFix(-6.205100, 106.816600, 75_001L, 8f)
        val resumed = validator.validate(next, TransportMode.CAR, GpsProfile.BALANCED)
        assertTrue(resumed.isValid)
        assertTrue(resumed.distanceAddedMeters > 0.0)
    }

    @Test
    fun `location validator reset reanchors after a paused interval without adding paused distance`() {
        val validator = LocationValidator()
        val beforePause = RawGpsFix(-6.200000, 106.816600, 10_000L, 8f)
        assertTrue(validator.validate(beforePause, TransportMode.WALKING, GpsProfile.BALANCED).isValid)

        validator.reset()
        val afterResume = RawGpsFix(-6.210000, 106.816600, 3_600_000L, 8f)
        val resumed = validator.validate(afterResume, TransportMode.WALKING, GpsProfile.BALANCED)

        assertTrue(resumed.isValid)
        assertEquals(0.0, resumed.distanceAddedMeters, 0.001)
    }

    @Test
    fun `location validator reanchors after auto pause without adding paused distance`() {
        val validator = LocationValidator()
        val beforePause = RawGpsFix(
            latitude = -6.200000,
            longitude = 106.816600,
            timestampMs = 10_000L,
            horizontalAccuracyMeters = 5f,
            speedMps = 2f
        )
        assertTrue(validator.validate(beforePause, TransportMode.WALKING, GpsProfile.BALANCED).isValid)

        val movingBeforePause = beforePause.copy(
            latitude = -6.199900,
            timestampMs = 20_000L
        )
        val beforePauseResult = validator.validate(
            movingBeforePause,
            TransportMode.WALKING,
            GpsProfile.BALANCED
        )
        assertTrue(beforePauseResult.distanceAddedMeters > 0.0)

        // Auto Pause closes the active interval. The first resumed fix is a new anchor.
        validator.reset()
        val resumeFix = beforePause.copy(
            latitude = -6.190000,
            timestampMs = 300_000L
        )
        val resumeResult = validator.validate(resumeFix, TransportMode.WALKING, GpsProfile.BALANCED)
        assertTrue(resumeResult.isValid)
        assertEquals(0.0, resumeResult.distanceAddedMeters, 0.001)

        val afterResume = resumeFix.copy(
            latitude = -6.189900,
            timestampMs = 305_000L
        )
        val afterResumeResult = validator.validate(afterResume, TransportMode.WALKING, GpsProfile.BALANCED)
        assertTrue(afterResumeResult.isValid)
        assertTrue(afterResumeResult.distanceAddedMeters > 0.0)
    }

    @Test
    fun `location validator uses mode-aware speed limits for walking vs train`() {
        val walkValidator = LocationValidator()
        val t0 = RawGpsFix(-6.200000, 106.816600, 10_000L, 8f)
        assertTrue(walkValidator.validate(t0, TransportMode.WALKING, GpsProfile.BALANCED).isValid)

        // ~1.1 km in 15s (~264 km/h): impossible for walking, realistic for high-speed train
        val t1 = RawGpsFix(-6.210000, 106.816600, 25_000L, 8f)
        val walkJump = walkValidator.validate(t1, TransportMode.WALKING, GpsProfile.BALANCED)
        assertFalse(walkJump.isValid)
        assertEquals(ValidationRejectionReason.UNREALISTIC_SPEED_JUMP, walkJump.rejectionReason)

        val trainValidator = LocationValidator()
        assertTrue(trainValidator.validate(t0, TransportMode.TRAIN, GpsProfile.BALANCED).isValid)
        val trainMove = trainValidator.validate(t1, TransportMode.TRAIN, GpsProfile.BALANCED)
        assertTrue(trainMove.isValid)
        assertTrue(trainMove.distanceAddedMeters > 1000.0)
    }

    @Test
    fun `location validator filters stationary gps drift`() {
        val validator = LocationValidator()
        val p1 = RawGpsFix(-6.200000, 106.816600, 10_000L, 12f, speedMps = 0.1f)
        assertTrue(validator.validate(p1, TransportMode.WALKING, GpsProfile.BALANCED).isValid)

        // 1.5m jitter with ~0 speed should be filtered as stationary noise drift
        val p2 = RawGpsFix(-6.200012, 106.816600, 14_000L, 12f, speedMps = 0.1f)
        val res = validator.validate(p2, TransportMode.WALKING, GpsProfile.BALANCED)
        assertFalse(res.isValid)
        assertEquals(ValidationRejectionReason.STATIONARY_NOISE_DRIFT, res.rejectionReason)
        assertEquals(0.0, res.distanceAddedMeters, 0.001)
    }

    @Test
    fun `location validator filters drift beyond accuracy radius when GNSS speed remains stationary`() {
        val validator = LocationValidator()
        val first = RawGpsFix(
            latitude = -6.200000,
            longitude = 106.816600,
            timestampMs = 10_000L,
            horizontalAccuracyMeters = 8f,
            speedMps = 0.1f
        )
        assertTrue(validator.validate(first, TransportMode.WALKING, GpsProfile.BALANCED).isValid)

        // About 5.5m of coordinate drift over 20s exceeds the accuracy-derived
        // displacement floor, but the low GNSS speed and low implied speed
        // indicate the device is still stationary.
        val drift = first.copy(
            latitude = -6.200050,
            timestampMs = 30_000L
        )
        val result = validator.validate(drift, TransportMode.WALKING, GpsProfile.BALANCED)
        assertFalse(result.isValid)
        assertEquals(ValidationRejectionReason.STATIONARY_NOISE_DRIFT, result.rejectionReason)
        assertEquals(0.0, result.distanceAddedMeters, 0.001)
    }

    @Test
    fun `location validator filters low speed drift when GNSS speed is unavailable`() {
        val validator = LocationValidator()
        val first = RawGpsFix(
            latitude = -6.200000,
            longitude = 106.816600,
            timestampMs = 10_000L,
            horizontalAccuracyMeters = 8f
        )
        assertTrue(validator.validate(first, TransportMode.WALKING, GpsProfile.BALANCED).isValid)

        val drift = first.copy(
            latitude = -6.200050,
            timestampMs = 30_000L
        )
        val result = validator.validate(drift, TransportMode.WALKING, GpsProfile.BALANCED)
        assertFalse(result.isValid)
        assertEquals(ValidationRejectionReason.STATIONARY_NOISE_DRIFT, result.rejectionReason)
        assertEquals(0.0, result.distanceAddedMeters, 0.001)
    }

    @Test
    fun `auto pause tick requires three recent stationary samples`() {
        val controller = AutoPauseController(
            stationaryDelayMs = 20_000L,
            requiredStationarySamples = 3,
            requiredMovingSamplesForResume = 2
        )

        controller.onSampleEvaluated(JourneyStatus.TRACKING, false, 1_000L, true, true)
        controller.onSampleEvaluated(JourneyStatus.TRACKING, false, 10_000L, true, true)
        assertEquals(
            AutoPauseAction.NONE,
            controller.onTick(JourneyStatus.TRACKING, 22_000L, true)
        )

        assertEquals(
            AutoPauseAction.NONE,
            controller.onSampleEvaluated(JourneyStatus.TRACKING, false, 18_000L, true, true)
        )
        assertEquals(
            AutoPauseAction.TRIGGER_AUTO_PAUSE,
            controller.onTick(JourneyStatus.TRACKING, 22_000L, true)
        )

        controller.reset()
        controller.onSampleEvaluated(JourneyStatus.TRACKING, false, 1_000L, true, true)
        controller.onSampleEvaluated(JourneyStatus.TRACKING, false, 10_000L, true, true)
        controller.onSampleEvaluated(JourneyStatus.TRACKING, false, 18_000L, true, true)
        assertEquals(
            AutoPauseAction.NONE,
            controller.onTick(JourneyStatus.TRACKING, 45_000L, true)
        )
    }

    @Test
    fun `journey timer separates total moving stopped and manual paused durations`() {
        var fakeClockMs = 1_000L
        val timer = JourneyTimer { fakeClockMs }

        timer.startNew()
        timer.setMoving(true)
        fakeClockMs += 30_000L // 30s moving

        timer.setMoving(false)
        fakeClockMs += 15_000L // 15s stopped

        timer.pauseManual()
        fakeClockMs += 20_000L // 20s manual paused

        timer.resume()
        timer.setMoving(true)
        fakeClockMs += 10_000L // 10s moving

        val snap = timer.stop()
        assertEquals(JourneyStatus.COMPLETED, snap.status)
        assertEquals(40_000L, snap.movingTimeMs)
        assertEquals(15_000L, snap.stoppedTimeMs)
        assertEquals(20_000L, snap.manualPausedTimeMs)
        assertEquals(75_000L, snap.totalDurationMs)
    }

    @Test
    fun `auto paused duration is included in total and stopped time without double counting`() {
        var fakeClockMs = 5_000L
        val timer = JourneyTimer { fakeClockMs }

        timer.startNew()
        timer.setMoving(true)
        fakeClockMs += 12_000L
        timer.pauseAuto()
        fakeClockMs += 18_000L
        timer.resume()
        timer.setMoving(true)
        fakeClockMs += 10_000L

        val snapshot = timer.stop()
        assertEquals(22_000L, snapshot.movingTimeMs)
        assertEquals(18_000L, snapshot.autoPausedTimeMs)
        assertEquals(18_000L, snapshot.stoppedTimeMs)
        assertEquals(40_000L, snapshot.totalDurationMs)
    }

    @Test
    fun `adaptive sampling reduces stationary GPS request rate for both profiles`() {
        val balancedMoving = LocationSamplingPolicy.config(GpsProfile.BALANCED, isMoving = true)
        val balancedStationary = LocationSamplingPolicy.config(GpsProfile.BALANCED, isMoving = false)
        val highMoving = LocationSamplingPolicy.config(GpsProfile.HIGH_ACCURACY, isMoving = true)
        val highStationary = LocationSamplingPolicy.config(GpsProfile.HIGH_ACCURACY, isMoving = false)

        assertTrue(balancedStationary.intervalMs > balancedMoving.intervalMs)
        assertTrue(highStationary.intervalMs > highMoving.intervalMs)
        assertTrue(balancedStationary.maxUpdateDelayMs > balancedMoving.maxUpdateDelayMs)
        assertTrue(highStationary.maxUpdateDelayMs > highMoving.maxUpdateDelayMs)
    }

    @Test
    fun `auto pause controller resists single drift point and pauses only after sustained stillness`() {
        val controller = AutoPauseController(
            stationaryDelayMs = 20_000L,
            requiredStationarySamples = 3,
            requiredMovingSamplesForResume = 2
        )

        assertEquals(
            AutoPauseAction.NONE,
            controller.onSampleEvaluated(JourneyStatus.TRACKING, false, 1_000L, true, true)
        )
        assertEquals(
            AutoPauseAction.NONE,
            controller.onSampleEvaluated(JourneyStatus.TRACKING, false, 10_000L, true, true)
        )
        assertEquals(
            AutoPauseAction.TRIGGER_AUTO_PAUSE,
            controller.onSampleEvaluated(JourneyStatus.TRACKING, false, 22_000L, true, true)
        )

        // First moving sample does not immediately resume
        assertEquals(
            AutoPauseAction.NONE,
            controller.onSampleEvaluated(JourneyStatus.PAUSED_AUTO, true, 26_000L, true, true)
        )
        // Second consecutive moving sample resumes
        assertEquals(
            AutoPauseAction.TRIGGER_AUTO_RESUME,
            controller.onSampleEvaluated(JourneyStatus.PAUSED_AUTO, true, 30_000L, true, true)
        )

        // Manual pause must never auto-resume
        assertEquals(
            AutoPauseAction.NONE,
            controller.onSampleEvaluated(JourneyStatus.PAUSED_MANUAL, true, 35_000L, true, true)
        )
    }

    @Test
    fun `formatters produce accurate Indonesian and English TTS phrases`() {
        assertEquals("satu jam dua puluh menit", Formatters.formatSpokenDuration(80 * 60_000L, isIndonesian = true))
        assertEquals("one hour and twenty minutes", Formatters.formatSpokenDuration(80 * 60_000L, isIndonesian = false))
        assertEquals("empat puluh dua koma delapan", Formatters.formatSpokenDecimal(42.8, isIndonesian = true))
        assertEquals("forty-two point eight", Formatters.formatSpokenDecimal(42.8, isIndonesian = false))
    }

    @Test
    fun `distance calculator returns null elevation when insufficient samples`() {
        assertNull(DistanceCalculator.computeElevationStats(emptyList()))
        val dist = DistanceCalculator.haversineDistanceMeters(-6.2000, 106.8166, -6.2090, 106.8166)
        assertTrue(dist in 990.0..1010.0)
    }
}
