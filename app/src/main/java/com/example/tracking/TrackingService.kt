package com.example.tracking

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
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
        const val WAKE_LOCK_TIMEOUT_MS = 12L * 60L * 60L * 1000L
        const val WAKE_LOCK_RENEW_AFTER_MS = 6L * 60L * 60L * 1000L
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var wakeLockAcquiredAtElapsedMs: Long = 0L

    private val app by lazy { application as SmartGpsApp }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Notification actions can recreate a service after Android has killed
        // the process. Never leave an idle, non-foreground service or WakeLock
        // behind when the in-memory tracking session no longer exists.
        if (intent?.action != null && !app.trackingCoordinator.state.value.isActive) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val action = intent?.action
        val sessionActive = app.trackingCoordinator.state.value.isActive
        if (
            sessionActive &&
            (action == ACTION_PAUSE ||
                action == ACTION_RESUME ||
                action == ACTION_STOP ||
                action == ACTION_REFRESH_GPS_PROFILE)
        ) {
            // A notification action may be the first command delivered after
            // Android recreates the service. Re-establish foreground status first.
            promoteToForeground()
        }

        when (action) {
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
                    stopSelf(startId)
                    return START_NOT_STICKY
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
            averageSpeedKmh = state.averageSpeedMovingKmh.takeIf { state.totalDistanceMeters > 0.0 && state.movingTimeMs > 1_000L }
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
                    ensureWakeLock()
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
                acquire(WAKE_LOCK_TIMEOUT_MS)
            }
            wakeLockAcquiredAtElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    /**
     * Android releases timed wake locks automatically. Renew well before the
     * 12-hour timeout so very long journeys do not silently lose the CPU hold.
     */
    private fun ensureWakeLock() {
        val heldForMs = SystemClock.elapsedRealtime() - wakeLockAcquiredAtElapsedMs
        if (wakeLock?.isHeld != true || heldForMs >= WAKE_LOCK_RENEW_AFTER_MS) {
            releaseWakeLock()
            acquireWakeLock()
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
        wakeLockAcquiredAtElapsedMs = 0L
    }

}
