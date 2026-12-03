package com.example.location

import com.example.distance.DistanceCalculator
import com.example.model.GpsProfile
import com.example.model.GpsStatus
import com.example.model.TransportMode
import com.example.model.ValidationRejectionReason
import kotlin.math.abs

data class RawGpsFix(
    val latitude: Double,
    val longitude: Double,
    val timestampMs: Long,
    val horizontalAccuracyMeters: Float,
    val altitudeMeters: Double? = null,
    val verticalAccuracyMeters: Float? = null,
    val speedMps: Float? = null,
    val bearingDeg: Float? = null
)

data class GpsValidationResult(
    val isValid: Boolean,
    val isMovingSample: Boolean,
    val distanceAddedMeters: Double,
    val validatedSpeedKmh: Double?,
    val rejectionReason: ValidationRejectionReason? = null
)

class LocationValidator {

    private var lastAcceptedFix: RawGpsFix? = null
    private val recentSpeedsKmh = ArrayDeque<Double>(5)

    fun reset() {
        lastAcceptedFix = null
        recentSpeedsKmh.clear()
    }

    fun validate(
        fix: RawGpsFix,
        mode: TransportMode,
        profile: GpsProfile
    ): GpsValidationResult {
        // Reject device/provider timestamps that are materially ahead of wall time.
        if (fix.timestampMs > System.currentTimeMillis() + 30_000L) {
            return rejected(ValidationRejectionReason.NON_MONOTONIC_TIMESTAMP)
        }

        if (!isCoordinatePlausible(fix.latitude, fix.longitude)) {
            return rejected(ValidationRejectionReason.INVALID_COORDINATES)
        }

        val maxAllowedAccuracy = when (profile) {
            GpsProfile.HIGH_ACCURACY -> 35f
            GpsProfile.BALANCED -> 55f
        }
        if (fix.horizontalAccuracyMeters <= 0f || fix.horizontalAccuracyMeters > maxAllowedAccuracy) {
            return rejected(ValidationRejectionReason.POOR_ACCURACY)
        }

        val previous = lastAcceptedFix
        if (previous == null) {
            lastAcceptedFix = fix
            val initialSpeed = extractReliableSensorSpeedKmh(fix, mode)
            return GpsValidationResult(
                isValid = true,
                isMovingSample = (initialSpeed ?: 0.0) >= mode.movingThresholdKmh,
                distanceAddedMeters = 0.0,
                validatedSpeedKmh = initialSpeed
            )
        }

        val deltaTimeMs = fix.timestampMs - previous.timestampMs
        if (deltaTimeMs <= 0L) {
            return rejected(ValidationRejectionReason.NON_MONOTONIC_TIMESTAMP)
        }

        // A long GPS gap is an uncertainty boundary, not a straight-line route.
        // Re-anchor at this fix and start measuring distance only from the next fix.
        if (deltaTimeMs > MAX_CONTINUOUS_SAMPLE_GAP_MS) {
            lastAcceptedFix = fix
            recentSpeedsKmh.clear()
            val sensorSpeed = extractReliableSensorSpeedKmh(fix, mode)
            return GpsValidationResult(
                isValid = true,
                isMovingSample = (sensorSpeed ?: 0.0) >= mode.movingThresholdKmh,
                distanceAddedMeters = 0.0,
                validatedSpeedKmh = sensorSpeed
            )
        }

        val distanceMeters = DistanceCalculator.haversineDistanceMeters(
            previous.latitude,
            previous.longitude,
            fix.latitude,
            fix.longitude
        )

        // Duplicate point check
        if (distanceMeters < 0.5 && deltaTimeMs < 1_500L) {
            return rejected(ValidationRejectionReason.DUPLICATE_POINT)
        }

        val effectiveTimeMs = deltaTimeMs.coerceAtLeast(500L)
        val impliedSpeedKmh = DistanceCalculator.calculateSpeedKmh(distanceMeters, effectiveTimeMs)

        // Mode-aware unrealistic jump detection (with slight margin for momentary GPS catch-up)
        val speedLimit = mode.maxRealisticSpeedKmh * 1.15
        if (impliedSpeedKmh > speedLimit) {
            return rejected(ValidationRejectionReason.UNREALISTIC_SPEED_JUMP)
        }

        // Stationary noise / GPS drift filter
        val accuracyFloor = (fix.horizontalAccuracyMeters * 0.45).coerceAtLeast(mode.minDisplacementMeters)
        val sensorSpeedKmh = extractReliableSensorSpeedKmh(fix, mode)
        val looksStationary = if (sensorSpeedKmh != null) {
            // A low, reliable GNSS speed plus a low implied speed is stronger
            // stationary evidence than displacement alone. This filters slow
            // coordinate drift that can accumulate beyond the accuracy radius.
            sensorSpeedKmh < mode.movingThresholdKmh &&
                impliedSpeedKmh < mode.movingThresholdKmh * 1.5
        } else {
            distanceMeters < accuracyFloor &&
                impliedSpeedKmh < mode.movingThresholdKmh * 1.5
        }

        if (looksStationary) {
            return GpsValidationResult(
                isValid = false,
                isMovingSample = false,
                distanceAddedMeters = 0.0,
                validatedSpeedKmh = 0.0,
                rejectionReason = ValidationRejectionReason.STATIONARY_NOISE_DRIFT
            )
        }

        val rawCandidateSpeed = sensorSpeedKmh
            ?.takeIf { it >= mode.movingThresholdKmh }
            ?: impliedSpeedKmh
        val boundedSpeed = rawCandidateSpeed.coerceIn(0.0, mode.maxRealisticSpeedKmh)
        val isMoving = boundedSpeed >= mode.movingThresholdKmh || distanceMeters >= accuracyFloor

        val smoothedSpeed = if (isMoving) {
            recentSpeedsKmh.addLast(boundedSpeed)
            if (recentSpeedsKmh.size > 4) recentSpeedsKmh.removeFirst()
            recentSpeedsKmh.average()
        } else {
            recentSpeedsKmh.clear()
            0.0
        }

        lastAcceptedFix = fix
        return GpsValidationResult(
            isValid = true,
            isMovingSample = isMoving,
            distanceAddedMeters = if (isMoving) distanceMeters else 0.0,
            validatedSpeedKmh = smoothedSpeed
        )
    }

    fun evaluateGpsStatus(
        isLocationEnabled: Boolean,
        hasPermission: Boolean,
        lastFix: RawGpsFix?,
        nowMs: Long
    ): GpsStatus {
        if (!hasPermission || !isLocationEnabled) return GpsStatus.UNAVAILABLE
        if (lastFix == null) return GpsStatus.ACQUIRING
        val ageMs = nowMs - lastFix.timestampMs
        return when {
            ageMs < -30_000L -> GpsStatus.UNAVAILABLE
            ageMs > 25_000L -> GpsStatus.WEAK
            lastFix.horizontalAccuracyMeters <= 25f -> GpsStatus.GOOD
            lastFix.horizontalAccuracyMeters <= 65f -> GpsStatus.WEAK
            else -> GpsStatus.WEAK
        }
    }

    private fun extractReliableSensorSpeedKmh(fix: RawGpsFix, mode: TransportMode): Double? {
        val mps = fix.speedMps ?: return null
        if (mps < 0f || mps.isNaN()) return null
        val kmh = mps * 3.6
        return if (kmh <= mode.maxRealisticSpeedKmh * 1.1) kmh else null
    }

    private fun isCoordinatePlausible(lat: Double, lon: Double): Boolean {
        if (lat.isNaN() || lon.isNaN() || lat.isInfinite() || lon.isInfinite()) return false
        if (abs(lat) > 90.0 || abs(lon) > 180.0) return false
        if (lat == 0.0 && lon == 0.0) return false
        return true
    }

    companion object {
        private const val MAX_CONTINUOUS_SAMPLE_GAP_MS = 30_000L
    }

    private fun rejected(reason: ValidationRejectionReason): GpsValidationResult =
        GpsValidationResult(
            isValid = false,
            isMovingSample = false,
            distanceAddedMeters = 0.0,
            validatedSpeedKmh = null,
            rejectionReason = reason
        )
}
