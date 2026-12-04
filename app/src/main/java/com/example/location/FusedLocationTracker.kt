package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.model.GpsProfile
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

data class LocationSamplingConfig(
    val intervalMs: Long,
    val minIntervalMs: Long,
    val maxUpdateDelayMs: Long
)

/**
 * Adaptive sampling: use a lower request rate while stationary and increase
 * responsiveness while movement is detected. The user-selected GPS profile
 * remains the upper-level accuracy/power preference.
 */
object LocationSamplingPolicy {
    fun config(profile: GpsProfile, isMoving: Boolean): LocationSamplingConfig =
        when (profile) {
            GpsProfile.BALANCED -> if (isMoving) {
                LocationSamplingConfig(intervalMs = 4_000L, minIntervalMs = 2_000L, maxUpdateDelayMs = 4_000L)
            } else {
                LocationSamplingConfig(intervalMs = 8_000L, minIntervalMs = 4_000L, maxUpdateDelayMs = 16_000L)
            }
            GpsProfile.HIGH_ACCURACY -> if (isMoving) {
                LocationSamplingConfig(intervalMs = 2_000L, minIntervalMs = 1_000L, maxUpdateDelayMs = 2_000L)
            } else {
                LocationSamplingConfig(intervalMs = 5_000L, minIntervalMs = 2_500L, maxUpdateDelayMs = 10_000L)
            }
        }
}

class FusedLocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private var activeCallback: LocationCallback? = null
    private var currentProfile: GpsProfile = GpsProfile.BALANCED
    private var isMoving: Boolean = false
    private var onFixListener: ((RawGpsFix) -> Unit)? = null
    private var onProviderStateChangedListener: ((Boolean) -> Unit)? = null

    /** Precise location is required for route and distance tracking. */
    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun hasApproximateLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun isLocationEnabled(): Boolean {
        val manager = locationManager ?: return false
        // GPS is mandatory for journey recording. Network-only location is not a
        // substitute for a reliable GPS route and must not silently enable Start.
        return runCatching {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
    }

    fun startUpdates(
        profile: GpsProfile,
        onFix: (RawGpsFix) -> Unit,
        onProviderStateChanged: (Boolean) -> Unit
    ) {
        currentProfile = profile
        isMoving = false
        onFixListener = onFix
        onProviderStateChangedListener = onProviderStateChanged
        requestUpdates()
    }

    fun updateProfile(
        profile: GpsProfile,
        onFix: (RawGpsFix) -> Unit,
        onProviderStateChanged: (Boolean) -> Unit
    ) {
        val shouldRestart = currentProfile != profile || activeCallback == null
        currentProfile = profile
        onFixListener = onFix
        onProviderStateChangedListener = onProviderStateChanged
        if (shouldRestart) requestUpdates()
    }

    fun isUpdating(): Boolean = activeCallback != null

    /** Called by the tracking coordinator only when movement classification changes. */
    fun setMovingState(moving: Boolean) {
        if (isMoving == moving) return
        isMoving = moving
        if (activeCallback != null) requestUpdates()
    }

    @SuppressLint("MissingPermission")
    private fun requestUpdates() {
        if (!hasLocationPermission()) {
            removeActiveCallback()
            onProviderStateChangedListener?.invoke(isLocationEnabled())
            return
        }
        val listener = onFixListener ?: return
        removeActiveCallback()

        val config = LocationSamplingPolicy.config(currentProfile, isMoving)
        val priority = when (currentProfile) {
            GpsProfile.HIGH_ACCURACY -> Priority.PRIORITY_HIGH_ACCURACY
            GpsProfile.BALANCED -> Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
        val request = LocationRequest.Builder(priority, config.intervalMs)
            .setMinUpdateIntervalMillis(config.minIntervalMs)
            .setMaxUpdateDelayMillis(config.maxUpdateDelayMs)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (loc in result.locations) {
                    listener(loc.toRawGpsFix())
                }
            }
        }
        activeCallback = callback
        onProviderStateChangedListener?.invoke(isLocationEnabled())
        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                .addOnFailureListener {
                    if (activeCallback === callback) activeCallback = null
                    onProviderStateChangedListener?.invoke(isLocationEnabled())
                }
        } catch (_: SecurityException) {
            activeCallback = null
            onProviderStateChangedListener?.invoke(isLocationEnabled())
        }
    }

    fun stopUpdates() {
        removeActiveCallback()
        onFixListener = null
        onProviderStateChangedListener = null
        isMoving = false
    }

    private fun removeActiveCallback() {
        activeCallback?.let { callback ->
            runCatching { fusedClient.removeLocationUpdates(callback) }
        }
        activeCallback = null
    }

    private fun Location.toRawGpsFix(): RawGpsFix = RawGpsFix(
        latitude = latitude,
        longitude = longitude,
        timestampMs = if (time > 0L) time else System.currentTimeMillis(),
        horizontalAccuracyMeters = if (hasAccuracy()) accuracy else 999f,
        altitudeMeters = if (hasAltitude()) altitude else null,
        verticalAccuracyMeters = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && hasVerticalAccuracy()) {
            verticalAccuracyMeters
        } else null,
        speedMps = if (hasSpeed()) speed else null,
        bearingDeg = if (hasBearing()) bearing else null
    )
}
