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


@Entity(
    tableName = "imported_routes",
    indices = [Index(value = ["importedAtMs"])]
)
data class ImportedRouteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val originalFileName: String,
    val privateFilePath: String,
    val importedAtMs: Long,
    val gpxVersion: String,
    val pointCount: Int,
    val routeDistanceMeters: Double,
    val hasElevation: Boolean
)

@Entity(
    tableName = "imported_route_points",
    foreignKeys = [
        ForeignKey(
            entity = ImportedRouteEntity::class,
            parentColumns = ["id"],
            childColumns = ["routeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["routeId", "sequenceIndex"], unique = true)]
)
data class ImportedRoutePointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routeId: Long,
    val sequenceIndex: Int,
    val segmentIndex: Int,
    val pointType: String,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double? = null,
    val timestampMs: Long? = null,
    val name: String? = null,
    val description: String? = null
)

@Entity(
    tableName = "environmental_samples",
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
data class EnvironmentalSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journeyId: Long,
    val timestampMs: Long,
    val temperatureCelsius: Double,
    val source: String,
    val sourceName: String?,
    val measuredAtMs: Long,
    val accuracy: Double? = null
)

@Entity(
    tableName = "wearable_samples",
    foreignKeys = [
        ForeignKey(
            entity = JourneyEntity::class,
            parentColumns = ["id"],
            childColumns = ["journeyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["journeyId", "measuredAtMs"])]
)
data class WearableSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val journeyId: Long,
    val kind: String,
    val value: Double,
    val unit: String,
    val sourceName: String,
    val measuredAtMs: Long,
    val receivedAtMs: Long
)
