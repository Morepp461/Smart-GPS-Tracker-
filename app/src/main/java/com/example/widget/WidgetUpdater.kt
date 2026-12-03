package com.example.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.example.model.JourneyStatus
import com.example.tracking.ActiveTrackingState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class WidgetSnapshot(
    val isActive: Boolean = false,
    val status: JourneyStatus = JourneyStatus.COMPLETED,
    val totalDurationMs: Long = 0L,
    val totalDistanceMeters: Double = 0.0,
    val currentSpeedKmh: Double? = null,
    val averageSpeedKmh: Double = 0.0
)

object WidgetUpdater {
    private const val PREFS_NAME = "smart_gps_widget_snapshot"
    private const val KEY_ACTIVE = "is_active"
    private const val KEY_STATUS = "status"
    private const val KEY_DURATION = "duration_ms"
    private const val KEY_DISTANCE = "distance_m"
    private const val KEY_CURRENT_SPEED = "current_speed"
    private const val KEY_HAS_CURRENT_SPEED = "has_current_speed"
    private const val KEY_AVG_SPEED = "avg_speed"

    fun readSnapshot(context: Context): WidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val statusName = prefs.getString(KEY_STATUS, JourneyStatus.COMPLETED.name)
        val status = runCatching { JourneyStatus.valueOf(statusName ?: "") }
            .getOrDefault(JourneyStatus.COMPLETED)
        val hasCurrent = prefs.getBoolean(KEY_HAS_CURRENT_SPEED, false)
        return WidgetSnapshot(
            isActive = prefs.getBoolean(KEY_ACTIVE, false),
            status = status,
            totalDurationMs = prefs.getLong(KEY_DURATION, 0L),
            totalDistanceMeters = prefs.getFloat(KEY_DISTANCE, 0f).toDouble(),
            currentSpeedKmh = if (hasCurrent) prefs.getFloat(KEY_CURRENT_SPEED, 0f).toDouble() else null,
            averageSpeedKmh = prefs.getFloat(KEY_AVG_SPEED, 0f).toDouble()
        )
    }

    fun refreshWidgets(context: Context, state: ActiveTrackingState) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ACTIVE, state.isActive)
            .putString(KEY_STATUS, state.status.name)
            .putLong(KEY_DURATION, state.totalDurationMs)
            .putFloat(KEY_DISTANCE, state.totalDistanceMeters.toFloat())
            .putBoolean(KEY_HAS_CURRENT_SPEED, state.currentSpeedKmh != null)
            .putFloat(KEY_CURRENT_SPEED, (state.currentSpeedKmh ?: 0.0).toFloat())
            .putFloat(KEY_AVG_SPEED, state.averageSpeedMovingKmh.toFloat())
            .apply()

        CoroutineScope(Dispatchers.IO).launch {
            runCatching { SmallTrackingWidget().updateAll(context) }
            runCatching { LargeTrackingWidget().updateAll(context) }
        }
    }
}
