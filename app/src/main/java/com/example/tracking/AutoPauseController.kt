package com.example.tracking

import com.example.model.JourneyStatus

enum class AutoPauseAction {
    NONE,
    TRIGGER_AUTO_PAUSE,
    TRIGGER_AUTO_RESUME
}

/**
 * Multi-sample hysteresis detector for Auto Pause and Auto Resume.
 * Prevents single-point GPS drift from causing repeated pause/resume toggles.
 */
class AutoPauseController(
    private val stationaryDelayMs: Long = 20_000L,
    private val requiredStationarySamples: Int = 3,
    private val requiredMovingSamplesForResume: Int = 2
) {
    private var stationarySinceMs: Long? = null
    private var lastStationarySampleMs: Long? = null
    private var consecutiveStationaryCount: Int = 0
    private var consecutiveMovingCount: Int = 0

    fun reset() {
        stationarySinceMs = null
        lastStationarySampleMs = null
        consecutiveStationaryCount = 0
        consecutiveMovingCount = 0
    }

    fun onSampleEvaluated(
        currentStatus: JourneyStatus,
        isMovingSample: Boolean,
        sampleTimestampMs: Long,
        autoPauseEnabled: Boolean,
        autoResumeEnabled: Boolean
    ): AutoPauseAction {
        if (currentStatus == JourneyStatus.PAUSED_MANUAL ||
            currentStatus == JourneyStatus.COMPLETED ||
            currentStatus == JourneyStatus.INTERRUPTED
        ) {
            reset()
            return AutoPauseAction.NONE
        }

        if (isMovingSample) {
            stationarySinceMs = null
            lastStationarySampleMs = null
            consecutiveStationaryCount = 0
            consecutiveMovingCount++

            if (currentStatus == JourneyStatus.PAUSED_AUTO &&
                autoResumeEnabled &&
                consecutiveMovingCount >= requiredMovingSamplesForResume
            ) {
                consecutiveMovingCount = 0
                return AutoPauseAction.TRIGGER_AUTO_RESUME
            }
        } else {
            consecutiveMovingCount = 0
            if (currentStatus == JourneyStatus.TRACKING) {
                if (stationarySinceMs == null) {
                    stationarySinceMs = sampleTimestampMs
                }
                lastStationarySampleMs = sampleTimestampMs
                consecutiveStationaryCount++
                val elapsedStationary = sampleTimestampMs - (stationarySinceMs ?: sampleTimestampMs)
                if (autoPauseEnabled &&
                    consecutiveStationaryCount >= requiredStationarySamples &&
                    elapsedStationary >= stationaryDelayMs
                ) {
                    return AutoPauseAction.TRIGGER_AUTO_PAUSE
                }
            }
        }
        return AutoPauseAction.NONE
    }

    /**
     * Also evaluated on timer tick so sustained silence/zero movement triggers Auto Pause
     * even when FusedLocationProvider stops emitting fixes while stationary.
     */
    fun onTick(
        currentStatus: JourneyStatus,
        nowMs: Long,
        autoPauseEnabled: Boolean
    ): AutoPauseAction {
        if (currentStatus != JourneyStatus.TRACKING || !autoPauseEnabled) return AutoPauseAction.NONE
        val start = stationarySinceMs ?: return AutoPauseAction.NONE
        val lastSample = lastStationarySampleMs ?: return AutoPauseAction.NONE
        val elapsedStationary = nowMs - start
        val lastSampleAgeMs = nowMs - lastSample
        // Never infer that the user stopped from a single point or stale GPS data.
        if (consecutiveStationaryCount < requiredStationarySamples) return AutoPauseAction.NONE
        if (lastSampleAgeMs < 0L || lastSampleAgeMs > stationaryDelayMs) return AutoPauseAction.NONE
        if (elapsedStationary >= stationaryDelayMs) {
            return AutoPauseAction.TRIGGER_AUTO_PAUSE
        }
        return AutoPauseAction.NONE
    }
}
