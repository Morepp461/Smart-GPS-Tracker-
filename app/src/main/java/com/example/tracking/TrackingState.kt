package com.example.tracking

import com.example.database.JourneyEntity
import com.example.model.GpsStatus
import com.example.model.JourneyStatus
import com.example.model.TransportMode

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val timestampMs: Long,
    val altitudeMeters: Double? = null,
    val speedKmh: Double? = null,
    val accuracyMeters: Float = 0f
)

data class ActiveTrackingState(
    val isActive: Boolean = false,
    val journeyId: Long? = null,
    val journeyName: String = "",
    val status: JourneyStatus = JourneyStatus.COMPLETED,
    val currentMode: TransportMode = TransportMode.WALKING,
    val customModeName: String? = null,
    val gpsStatus: GpsStatus = GpsStatus.ACQUIRING,
    val totalDurationMs: Long = 0L,
    val movingTimeMs: Long = 0L,
    val stoppedTimeMs: Long = 0L,
    val manualPausedTimeMs: Long = 0L,
    val autoPausedTimeMs: Long = 0L,
    val totalDistanceMeters: Double = 0.0,
    val currentSpeedKmh: Double? = null,
    val averageSpeedMovingKmh: Double = 0.0,
    val averageSpeedTotalKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val currentAltitudeMeters: Double? = null,
    val ambientTemperatureCelsius: Double? = null,
    val ambientTemperatureTimestampMs: Long? = null,
    val heartRateBpm: Int? = null,
    val routeFollowingName: String? = null,
    val routeProgressFraction: Double? = null,
    val distanceFromRouteMeters: Double? = null,
    val isOffRoute: Boolean = false,
    val estimatedCaloriesKcal: Double = 0.0,
    val validSampleCount: Int = 0,
    val rejectedSampleCount: Int = 0,
    val routePoints: List<RoutePoint> = emptyList(),
    val lastFixLatitude: Double? = null,
    val lastFixLongitude: Double? = null,
    val isLocationEnabled: Boolean = true,
    val hasLocationPermission: Boolean = true,
    val errorMessageResId: Int? = null
)

data class InterruptedSessionInfo(
    val journey: JourneyEntity,
    val validSamplesCount: Int
)
