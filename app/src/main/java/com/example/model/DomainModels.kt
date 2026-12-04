package com.example.model

import com.example.R

enum class TransportMode(
    val labelResId: Int,
    val maxRealisticSpeedKmh: Double,
    val movingThresholdKmh: Double,
    val minDisplacementMeters: Double,
    val metValue: Double
) {
    WALKING(
        labelResId = R.string.mode_walking,
        maxRealisticSpeedKmh = 18.0,
        movingThresholdKmh = 1.2,
        minDisplacementMeters = 3.0,
        metValue = 3.5
    ),
    RUNNING(
        labelResId = R.string.mode_running,
        maxRealisticSpeedKmh = 35.0,
        movingThresholdKmh = 2.0,
        minDisplacementMeters = 3.5,
        metValue = 8.5
    ),
    BICYCLE(
        labelResId = R.string.mode_bicycle,
        maxRealisticSpeedKmh = 85.0,
        movingThresholdKmh = 2.5,
        minDisplacementMeters = 4.0,
        metValue = 6.8
    ),
    MOTORCYCLE(
        labelResId = R.string.mode_motorcycle,
        maxRealisticSpeedKmh = 200.0,
        movingThresholdKmh = 3.2,
        minDisplacementMeters = 5.0,
        metValue = 2.5
    ),
    CAR(
        labelResId = R.string.mode_car,
        maxRealisticSpeedKmh = 240.0,
        movingThresholdKmh = 3.2,
        minDisplacementMeters = 5.0,
        metValue = 1.8
    ),
    BUS(
        labelResId = R.string.mode_bus,
        maxRealisticSpeedKmh = 160.0,
        movingThresholdKmh = 3.2,
        minDisplacementMeters = 5.0,
        metValue = 1.3
    ),
    TRAIN(
        labelResId = R.string.mode_train,
        maxRealisticSpeedKmh = 380.0,
        movingThresholdKmh = 3.5,
        minDisplacementMeters = 6.0,
        metValue = 1.3
    ),
    OTHER(
        labelResId = R.string.mode_other,
        maxRealisticSpeedKmh = 350.0,
        movingThresholdKmh = 2.5,
        minDisplacementMeters = 4.0,
        metValue = 2.5
    )
}

enum class JourneyStatus {
    TRACKING,
    PAUSED_MANUAL,
    PAUSED_AUTO,
    COMPLETED,
    INTERRUPTED
}

enum class GpsStatus {
    ACQUIRING,
    GOOD,
    WEAK,
    UNAVAILABLE
}

enum class GpsProfile {
    BALANCED,
    HIGH_ACCURACY
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage {
    SYSTEM,
    INDONESIAN,
    ENGLISH
}

enum class TtsLanguage {
    INDONESIAN,
    ENGLISH
}

enum class NotificationInterval(val minutes: Long) {
    ONE_MINUTE(1L),
    FIVE_MINUTES(5L),
    TEN_MINUTES(10L),
    THIRTY_MINUTES(30L),
    ONE_HOUR(60L)
}

enum class ValidationRejectionReason {
    INVALID_COORDINATES,
    NON_MONOTONIC_TIMESTAMP,
    DUPLICATE_POINT,
    POOR_ACCURACY,
    STATIONARY_NOISE_DRIFT,
    UNREALISTIC_SPEED_JUMP
}

data class UserPreferences(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val gpsProfile: GpsProfile = GpsProfile.BALANCED,
    val autoPauseEnabled: Boolean = true,
    val autoResumeEnabled: Boolean = true,
    val ttsEnabled: Boolean = false,
    val ttsLanguage: TtsLanguage = TtsLanguage.INDONESIAN,
    val ttsSpeakDuration: Boolean = true,
    val ttsSpeakDistance: Boolean = true,
    val ttsSpeakCurrentSpeed: Boolean = true,
    val ttsSpeakAverageSpeed: Boolean = false,
    val ttsSpeakOnPause: Boolean = false,
    val notificationInterval: NotificationInterval = NotificationInterval.ONE_MINUTE
)
