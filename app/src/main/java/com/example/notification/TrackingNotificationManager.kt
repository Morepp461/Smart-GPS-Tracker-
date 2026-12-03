package com.example.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AppLanguage
import com.example.model.JourneyStatus
import com.example.tracking.TrackingService
import com.example.util.Formatters
import com.example.util.LocaleHelper

class TrackingNotificationManager(private val context: Context) {

    companion object {
        const val TRACKING_CHANNEL_ID = "smart_gps_tracking_channel"
        const val RECOVERY_CHANNEL_ID = "smart_gps_recovery_channel"
        const val TRACKING_NOTIFICATION_ID = 4001
        const val RECOVERY_NOTIFICATION_ID = 4002
    }

    fun ensureChannels(language: AppLanguage = AppLanguage.SYSTEM) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val resCtx = LocaleHelper.localizedContext(context, language)
            val manager = context.getSystemService(NotificationManager::class.java) ?: return

            val trackingChannel = NotificationChannel(
                TRACKING_CHANNEL_ID,
                resCtx.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = resCtx.getString(R.string.notif_channel_desc)
                setShowBadge(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(trackingChannel)

            val recoveryChannel = NotificationChannel(
                RECOVERY_CHANNEL_ID,
                resCtx.getString(R.string.notif_recovery_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(recoveryChannel)
        }
    }

    fun buildTrackingNotification(
        language: AppLanguage,
        status: JourneyStatus,
        totalDurationMs: Long,
        distanceMeters: Double,
        currentSpeedKmh: Double?,
        averageSpeedKmh: Double?
    ): Notification {
        ensureChannels(language)
        val resCtx = LocaleHelper.localizedContext(context, language)

        val statusLabel = when (status) {
            JourneyStatus.TRACKING -> resCtx.getString(R.string.status_tracking)
            JourneyStatus.PAUSED_MANUAL -> resCtx.getString(R.string.status_paused_manual)
            JourneyStatus.PAUSED_AUTO -> resCtx.getString(R.string.status_paused_auto)
            JourneyStatus.COMPLETED -> resCtx.getString(R.string.status_completed)
            JourneyStatus.INTERRUPTED -> resCtx.getString(R.string.status_interrupted)
        }

        val durationText = Formatters.formatDurationHms(totalDurationMs)
        val distanceText = Formatters.formatDistanceKm(distanceMeters)
        val unavailable = resCtx.getString(R.string.unavailable)
        val speedUnit = resCtx.getString(R.string.unit_kmh)
        val currentSpeedText = currentSpeedKmh?.let {
            "${Formatters.formatSpeedKmh(it)} $speedUnit"
        } ?: unavailable
        val avgSpeedText = averageSpeedKmh?.let { "${Formatters.formatSpeedKmh(it)} $speedUnit" } ?: unavailable

        val title = "${resCtx.getString(R.string.app_name)} • $statusLabel"
        val summaryLine = "$durationText  •  $distanceText"
        val expandedText = buildString {
            append("${resCtx.getString(R.string.metric_total_duration)}: $durationText\n")
            append("${resCtx.getString(R.string.metric_distance)}: $distanceText\n")
            append("${resCtx.getString(R.string.metric_current_speed)}: $currentSpeedText\n")
            append("${resCtx.getString(R.string.metric_avg_speed)}: $avgSpeedText")
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            100,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isPaused = status == JourneyStatus.PAUSED_MANUAL || status == JourneyStatus.PAUSED_AUTO
        val toggleActionIntent = PendingIntent.getService(
            context,
            101,
            Intent(context, TrackingService::class.java).apply {
                action = if (isPaused) TrackingService.ACTION_RESUME else TrackingService.ACTION_PAUSE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleLabel = if (isPaused) {
            resCtx.getString(R.string.resume_tracking)
        } else {
            resCtx.getString(R.string.pause_tracking)
        }

        val stopActionIntent = PendingIntent.getService(
            context,
            102,
            Intent(context, TrackingService::class.java).apply {
                action = TrackingService.ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, TRACKING_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(title)
            .setContentText(summaryLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, toggleLabel, toggleActionIntent)
            .addAction(0, resCtx.getString(R.string.stop_tracking), stopActionIntent)
            .addAction(0, resCtx.getString(R.string.notif_open_app), openAppIntent)
            .build()
    }

    @SuppressLint("MissingPermission") // Runtime permission is checked by hasNotificationPermission().
    fun updateTrackingNotification(
        language: AppLanguage,
        status: JourneyStatus,
        totalDurationMs: Long,
        distanceMeters: Double,
        currentSpeedKmh: Double?,
        averageSpeedKmh: Double?
    ) {
        if (!hasNotificationPermission(TRACKING_CHANNEL_ID)) return
        val notification = buildTrackingNotification(
            language = language,
            status = status,
            totalDurationMs = totalDurationMs,
            distanceMeters = distanceMeters,
            currentSpeedKmh = currentSpeedKmh,
            averageSpeedKmh = averageSpeedKmh
        )
        runCatching {
            NotificationManagerCompat.from(context).notify(TRACKING_NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission") // Runtime permission is checked by hasNotificationPermission().
    fun showRecoveryNotification(language: AppLanguage = AppLanguage.SYSTEM) {
        if (!hasNotificationPermission(RECOVERY_CHANNEL_ID)) return
        ensureChannels(language)
        val resCtx = LocaleHelper.localizedContext(context, language)
        val openIntent = PendingIntent.getActivity(
            context,
            200,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, RECOVERY_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(resCtx.getString(R.string.notif_recovery_title))
            .setContentText(resCtx.getString(R.string.notif_recovery_body))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(RECOVERY_NOTIFICATION_ID, notification)
        }
    }

    fun cancelRecoveryNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(RECOVERY_NOTIFICATION_ID)
        }
    }

    fun cancelTrackingNotification() {
        runCatching {
            NotificationManagerCompat.from(context).cancel(TRACKING_NOTIFICATION_ID)
        }
    }

    fun hasNotificationPermission(channelId: String = TRACKING_CHANNEL_ID): Boolean {
        val runtimePermissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!runtimePermissionGranted || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = context.getSystemService(NotificationManager::class.java)
                ?.getNotificationChannel(channelId)
            if (channel?.importance == NotificationManager.IMPORTANCE_NONE) return false
        }
        return true
    }
}
