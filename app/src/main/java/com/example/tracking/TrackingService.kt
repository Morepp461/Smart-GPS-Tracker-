package com.example.tracking

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.example.SmartGpsApp
import com.example.notification.TrackingNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TrackingService : Service() {

    companion object {
        const val ACTION_START = "com.example.action.START_TRACKING"
        const val ACTION_PAUSE = "com.example.action.PAUSE_TRACKING"
        const val ACTION_RESUME = "com.example.action.RESUME_TRACKING"
        const val ACTION_STOP = "com.example.action.STOP_TRACKING"
        const val ACTION_REFRESH_GPS_PROFILE = "com.example.action.REFRESH_GPS_PROFILE"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private val app by lazy { application as SmartGpsApp }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                promoteToForeground()
                startLocationAndTimer()
            }
            ACTION_PAUSE -> {
                app.trackingCoordinator.pauseManual()
            }
            ACTION_RESUME -> {
                app.trackingCoordinator.resumeTracking()
            }
            ACTION_STOP -> {
                app.trackingCoordinator.stopAndSaveJourney()
            }
            ACTION_REFRESH_GPS_PROFILE -> {
                val prefs = app.trackingCoordinator.getPreferencesSnapshot()
                app.trackingCoordinator.locationTracker.updateProfile(
                    profile = prefs.gpsProfile,
                    onFix = { fix ->
                        serviceScope.launch { app.trackingCoordinator.onRawLocationReceived(fix) }
                    },
                    onProviderStateChanged = { enabled ->
                        serviceScope.launch { app.trackingCoordinator.onProviderStateChanged(enabled) }
                    }
                )
            }
            else -> {
                if (app.trackingCoordinator.state.value.isActive) {
                    promoteToForeground()
                    startLocationAndTimer()
                } else {
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        val coordinator = app.trackingCoordinator
        val state = coordinator.state.value
        val prefs = coordinator.getPreferencesSnapshot()
        val notification = app.notificationManager.buildTrackingNotification(
            language = prefs.language,
            status = state.status,
            totalDurationMs = state.totalDurationMs,
            distanceMeters = state.totalDistanceMeters,
            currentSpeedKmh = state.currentSpeedKmh,
            averageSpeedKmh = state.averageSpeedMovingKmh
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                TrackingNotificationManager.TRACKING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(TrackingNotificationManager.TRACKING_NOTIFICATION_ID, notification)
        }
    }

    private fun startLocationAndTimer() {
        val coordinator = app.trackingCoordinator
        val prefs = coordinator.getPreferencesSnapshot()

        coordinator.locationTracker.startUpdates(
            profile = prefs.gpsProfile,
            onFix = { fix ->
                serviceScope.launch { coordinator.onRawLocationReceived(fix) }
            },
            onProviderStateChanged = { enabled ->
                serviceScope.launch { coordinator.onProviderStateChanged(enabled) }
            }
        )

        if (tickJob?.isActive != true) {
            tickJob = serviceScope.launch {
                while (isActive) {
                    delay(1_000L)
                    coordinator.onOneSecondTick()
                }
            }
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        app.trackingCoordinator.locationTracker.stopUpdates()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(POWER_SERVICE) as? PowerManager ?: return
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "SmartGpsTracker::TrackingWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(12 * 60 * 60 * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }
}
