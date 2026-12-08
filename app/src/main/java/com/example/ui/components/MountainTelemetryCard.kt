package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.mountain.AltitudeSample
import com.example.mountain.MountainMetrics
import com.example.tracking.RoutePoint
import java.util.Locale

@Composable
fun MountainTelemetryCard(
    routePoints: List<RoutePoint>,
    currentAltitudeMeters: Double?,
    ambientTemperatureCelsius: Double?,
    ambientTemperatureTimestampMs: Long?,
    heartRateBpm: Int?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sensorManager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    var headingDegrees by remember { mutableStateOf<Float?>(null) }
    val rotationSensor = remember(sensorManager) { sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }

    DisposableEffect(sensorManager, rotationSensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        val matrix = FloatArray(9)
                        val orientation = FloatArray(3)
                        SensorManager.getRotationMatrixFromVector(matrix, event.values)
                        SensorManager.getOrientation(matrix, orientation)
                        headingDegrees = ((Math.toDegrees(orientation[0].toDouble()).toFloat() + 360f) % 360f)
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        rotationSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val temperatureFresh = ambientTemperatureTimestampMs?.let { System.currentTimeMillis() - it <= 30 * 60 * 1000L } == true
    val elevation = remember(routePoints) {
        MountainMetrics.summarize(
            routePoints.map { point ->
                AltitudeSample(point.timestampMs, point.altitudeMeters, null)
            }
        )
    }

    LiquidGlassCard(modifier = modifier.fillMaxWidth(), accentBorder = true) {
        Text(stringResource(R.string.mountain_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mountain_altitude), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    currentAltitudeMeters?.let { "${it.toInt()} m" } ?: stringResource(R.string.unavailable),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mountain_temperature), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    ambientTemperatureCelsius?.takeIf { temperatureFresh }?.let { String.format(Locale.getDefault(), "%.1f °C", it) }
                        ?: stringResource(R.string.mountain_temp_unavailable),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mountain_gain), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${elevation.gainMeters.toInt()} m", style = MaterialTheme.typography.titleMedium)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mountain_loss), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${elevation.lossMeters.toInt()} m", style = MaterialTheme.typography.titleMedium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mountain_compass), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    headingDegrees?.let { "${it.toInt()}°" } ?: stringResource(R.string.unavailable),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mountain_vertical_speed), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    elevation.verticalSpeedMetersPerHour?.let { String.format(Locale.getDefault(), "%.0f m/h", it) }
                        ?: stringResource(R.string.unavailable),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        if (ambientTemperatureCelsius != null && temperatureFresh) {
            Text(
                stringResource(R.string.mountain_temp_source_phone),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mountain_heart_rate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    heartRateBpm?.let { "$it bpm" } ?: stringResource(R.string.unavailable),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mountain_wearable_status), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (heartRateBpm != null) stringResource(R.string.mountain_wearable_live) else stringResource(R.string.mountain_wearable_not_connected),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        if (ambientTemperatureCelsius == null) {
            Text(
                stringResource(R.string.mountain_temp_sensor_missing),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
