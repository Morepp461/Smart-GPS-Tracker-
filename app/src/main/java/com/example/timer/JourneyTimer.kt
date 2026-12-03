package com.example.timer

import android.os.SystemClock
import com.example.model.JourneyStatus

data class TimerSnapshot(
    val status: JourneyStatus = JourneyStatus.COMPLETED,
    val totalDurationMs: Long = 0L,
    val movingTimeMs: Long = 0L,
    val stoppedTimeMs: Long = 0L,
    val manualPausedTimeMs: Long = 0L,
    val autoPausedTimeMs: Long = 0L
)

class JourneyTimer(
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private var status: JourneyStatus = JourneyStatus.COMPLETED
    private var isMoving: Boolean = false
    private var lastTickMonotonicMs: Long = 0L

    private var movingTimeMs: Long = 0L
    private var stoppedTimeMs: Long = 0L
    private var manualPausedTimeMs: Long = 0L
    private var autoPausedTimeMs: Long = 0L

    fun startNew() {
        val now = elapsedRealtimeProvider()
        status = JourneyStatus.TRACKING
        isMoving = false
        lastTickMonotonicMs = now
        movingTimeMs = 0L
        stoppedTimeMs = 0L
        manualPausedTimeMs = 0L
        autoPausedTimeMs = 0L
    }

    fun restore(
        restoredStatus: JourneyStatus,
        movingMs: Long,
        stoppedMs: Long,
        manualPausedMs: Long,
        autoPausedMs: Long
    ) {
        status = restoredStatus
        isMoving = false
        lastTickMonotonicMs = elapsedRealtimeProvider()
        movingTimeMs = movingMs.coerceAtLeast(0L)
        stoppedTimeMs = stoppedMs.coerceAtLeast(0L)
        manualPausedTimeMs = manualPausedMs.coerceAtLeast(0L)
        autoPausedTimeMs = autoPausedMs.coerceAtLeast(0L)
    }

    fun setMoving(moving: Boolean) {
        accumulateUpToNow()
        isMoving = moving
    }

    fun pauseManual() {
        accumulateUpToNow()
        status = JourneyStatus.PAUSED_MANUAL
        isMoving = false
    }

    fun pauseAuto() {
        accumulateUpToNow()
        status = JourneyStatus.PAUSED_AUTO
        isMoving = false
    }

    fun resume() {
        accumulateUpToNow()
        status = JourneyStatus.TRACKING
    }

    fun stop(): TimerSnapshot {
        accumulateUpToNow()
        status = JourneyStatus.COMPLETED
        isMoving = false
        return snapshot()
    }

    fun snapshot(): TimerSnapshot {
        accumulateUpToNow()
        val total = movingTimeMs + stoppedTimeMs + manualPausedTimeMs
        return TimerSnapshot(
            status = status,
            totalDurationMs = total,
            movingTimeMs = movingTimeMs,
            stoppedTimeMs = stoppedTimeMs,
            manualPausedTimeMs = manualPausedTimeMs,
            autoPausedTimeMs = autoPausedTimeMs
        )
    }

    private fun accumulateUpToNow() {
        val now = elapsedRealtimeProvider()
        val delta = (now - lastTickMonotonicMs).coerceAtLeast(0L)
        lastTickMonotonicMs = now
        if (delta == 0L) return

        when (status) {
            JourneyStatus.TRACKING -> {
                if (isMoving) {
                    movingTimeMs += delta
                } else {
                    stoppedTimeMs += delta
                }
            }
            JourneyStatus.PAUSED_MANUAL -> {
                manualPausedTimeMs += delta
            }
            JourneyStatus.PAUSED_AUTO -> {
                // Auto-paused time remains part of Total Time and Stopped Time.
                // It is also tracked separately for diagnostics, but is not added
                // to Total Time a second time (snapshot derives Total from stoppedTimeMs).
                autoPausedTimeMs += delta
                stoppedTimeMs += delta
            }
            JourneyStatus.COMPLETED,
            JourneyStatus.INTERRUPTED -> Unit
        }
    }
}
