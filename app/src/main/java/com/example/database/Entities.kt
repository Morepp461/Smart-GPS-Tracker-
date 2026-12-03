package com.example.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.JourneyStatus
import com.example.model.TransportMode

@Entity(tableName = "journeys")
data class JourneyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val transportMode: TransportMode,
    val customModeName: String? = null,
    val startTimestampMs: Long,
    val endTimestampMs: Long? = null,
    val status: JourneyStatus,
    val totalDistanceMeters: Double = 0.0,
    val totalDurationMs: Long = 0L,
    val movingTimeMs: Long = 0L,
    val stoppedTimeMs: Long = 0L,
    val manualPausedTimeMs: Long = 0L,
    val autoPausedTimeMs: Long = 0L,
    val averageSpeedMovingKmh: Double = 0.0,
    val averageSpeedTotalKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val minElevationMeters: Double? = null,
    val maxElevationMeters: Double? = null,
    val elevationGainMeters: Double? = null,
    val estimatedCaloriesKcal: Double = 0.0,
    val startLatitude: Double? = null,
    val startLongitude: Double? = null,
    val endLatitude: Double? = null,
    val endLongitude: Double? = null,
    val notes: String = "",
    val lastUpdatedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "location_samples",
    foreignKeys = [
        ForeignKey(
            entity = JourneyEntity::class,
            parentColumns = ["id"],
            childColumns = ["journeyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["journeyId", "timestampMs"])]
)
data class LocationSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journeyId: Long,
    val latitude: Double,
    val longitude: Double,
    val timestampMs: Long,
    val horizontalAccuracyMeters: Float,
    val altitudeMeters: Double? = null,
    val verticalAccuracyMeters: Float? = null,
    val speedMps: Float? = null,
    val bearingDeg: Float? = null,
    val isValid: Boolean,
    val rejectionReason: String? = null
)

@Entity(
    tableName = "journey_segments",
    foreignKeys = [
        ForeignKey(
            entity = JourneyEntity::class,
            parentColumns = ["id"],
            childColumns = ["journeyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["journeyId", "startTimestampMs"])]
)
data class JourneySegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journeyId: Long,
    val segmentType: String,
    val transportMode: TransportMode,
    val customModeName: String? = null,
    val startTimestampMs: Long,
    val endTimestampMs: Long? = null
)
