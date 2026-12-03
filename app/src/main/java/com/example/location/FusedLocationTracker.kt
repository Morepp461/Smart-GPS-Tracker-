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

class FusedLocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)
    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private var activeCallback: LocationCallback? = null
    private var currentProfile: GpsProfile = GpsProfile.BALANCED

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

    @SuppressLint("MissingPermission")
    fun startUpdates(
        profile: GpsProfile,
        onFix: (RawGpsFix) -> Unit,
        onProviderStateChanged: (Boolean) -> Unit
    ) {
        if (!hasLocationPermission()) return
        stopUpdates()
        currentProfile = profile

        val intervalMs = when (profile) {
            GpsProfile.HIGH_ACCURACY -> 2_000L
            GpsProfile.BALANCED -> 4_000L
        }
        val minIntervalMs = when (profile) {
            GpsProfile.HIGH_ACCURACY -> 1_000L
            GpsProfile.BALANCED -> 2_000L
        }
        val priority = when (profile) {
            GpsProfile.HIGH_ACCURACY -> Priority.PRIORITY_HIGH_ACCURACY
            GpsProfile.BALANCED -> Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val request = LocationRequest.Builder(priority, intervalMs)
            .setMinUpdateIntervalMillis(minIntervalMs)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (loc in result.locations) {
                    onFix(loc.toRawGpsFix())
                }
            }
        }
        activeCallback = callback
        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                .addOnFailureListener {
                    if (activeCallback === callback) {
                        activeCallback = null
                    }
                }
        } catch (_: SecurityException) {
            // Permission may be revoked between the coordinator preflight and provider request.
            activeCallback = null
        }

        // Fused Location Provider is the sole sample source. A second direct GPS
        // listener would risk duplicate samples and double-counted distance.

    }

    fun updateProfile(
        profile: GpsProfile,
        onFix: (RawGpsFix) -> Unit,
        onProviderStateChanged: (Boolean) -> Unit
    ) {
        if (currentProfile != profile && activeCallback != null) {
            startUpdates(profile, onFix, onProviderStateChanged)
        }
    }

    fun stopUpdates() {
        activeCallback?.let { cb ->
            runCatching { fusedClient.removeLocationUpdates(cb) }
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
