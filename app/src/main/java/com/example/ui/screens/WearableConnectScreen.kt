package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.compose.material3.IconButton
import com.example.ui.components.LiquidGlassCard
import com.example.wearable.BleConnectionStatus
import com.example.wearable.BleHeartRateMonitor
import com.example.wearable.HealthConnectAdapter
import com.example.wearable.HealthConnectAvailability
import com.example.wearable.WearableReading
import androidx.health.connect.client.PermissionController
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.launch

@Composable
fun WearableConnectScreen(
    monitor: BleHeartRateMonitor,
    healthConnect: HealthConnectAdapter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var syncedHeartRates by remember { mutableStateOf<List<WearableReading<Int>>>(emptyList()) }
    var healthMessage by remember { mutableStateOf(healthConnect.availability().name) }
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.containsAll(healthConnect.requiredPermissions())) {
            scope.launch {
                runCatching {
                    healthConnect.readHeartRate(Instant.now().minus(Duration.ofHours(24)), Instant.now())
                }.onSuccess {
                    syncedHeartRates = it
                    healthMessage = "Synced ${it.size} heart-rate samples from the last 24 hours."
                }.onFailure { healthMessage = it.message ?: "Health Connect read failed." }
            }
        } else {
            healthMessage = "Heart-rate read permission was not granted."
        }
    }
    val devices by monitor.devices.collectAsState()
    val status by monitor.status.collectAsState()
    val connectedName by monitor.connectedName.collectAsState()
    val heartRate by monitor.heartRateBpm.collectAsState()
    val message by monitor.message.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (it.values.all { granted -> granted }) monitor.startScan()
    }

    fun beginScan() {
        val required = if (Build.VERSION.SDK_INT >= 31) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val missing = required.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) monitor.startScan()
        else permissionLauncher.launch(missing.toTypedArray())
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Wearable Connect", style = MaterialTheme.typography.headlineSmall)
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bluetooth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(connectedName ?: "No wearable connected", style = MaterialTheme.typography.titleMedium)
                    Text(status.name.replace('_', ' '), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (status == BleConnectionStatus.CONNECTED && heartRate != null) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text("$heartRate bpm", style = MaterialTheme.typography.titleMedium)
                }
            }
            message?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { beginScan() }, enabled = status != BleConnectionStatus.SCANNING) {
                    Text("Scan devices")
                }
                OutlinedButton(onClick = { monitor.stopScan() }, enabled = status == BleConnectionStatus.SCANNING) {
                    Text("Stop scan")
                }
                OutlinedButton(onClick = { monitor.disconnect() }, enabled = status != BleConnectionStatus.DISCONNECTED) {
                    Text("Disconnect")
                }
            }
        }

        Text("Nearby Bluetooth devices", style = MaterialTheme.typography.titleMedium)
        if (devices.isEmpty()) {
            Text("No devices discovered yet. Put your watch in Bluetooth sensor / heart-rate broadcast mode if it supports it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        devices.forEach { device ->
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(device.displayName, style = MaterialTheme.typography.titleSmall)
                        Text("Signal: ${device.rssi} dBm", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { monitor.connect(device) }) { Text("Connect") }
                }
            }
        }


        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Health Connect", style = MaterialTheme.typography.titleMedium)
            Text(
                "Read historical heart-rate records from compatible watch companion apps. This is a sync/history channel, not a guaranteed live stream.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(healthMessage, style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    scope.launch {
                        when (healthConnect.availability()) {
                            HealthConnectAvailability.AVAILABLE -> {
                                if (healthConnect.hasPermissions()) {
                                    runCatching {
                                        healthConnect.readHeartRate(Instant.now().minus(Duration.ofHours(24)), Instant.now())
                                    }.onSuccess {
                                        syncedHeartRates = it
                                        healthMessage = "Synced ${it.size} heart-rate samples from the last 24 hours."
                                    }.onFailure { healthMessage = it.message ?: "Health Connect read failed." }
                                } else {
                                    healthPermissionLauncher.launch(healthConnect.requiredPermissions())
                                }
                            }
                            HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> healthMessage = "Update Health Connect to continue."
                            HealthConnectAvailability.UNAVAILABLE -> healthMessage = "Health Connect is unavailable on this device."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Check / Sync Health Connect") }
            syncedHeartRates.takeLast(8).reversed().forEach { reading ->
                Text(
                    "${reading.value} bpm • ${reading.sourceName} • ${java.text.DateFormat.getTimeInstance().format(java.util.Date(reading.measuredAtMs))}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Compatibility notes", style = MaterialTheme.typography.titleMedium)
            Text(
                "This first adapter reads the standard Bluetooth SIG Heart Rate Service (GATT 0x180D / 0x2A37). Any brand or model exposing this standard service can work. Pairing alone does not expose proprietary watch sensors. Other data sources will be added through Health Connect and official vendor integrations where supported.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Phone GPS tracking remains independent. Disconnecting a watch does not stop the journey.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
