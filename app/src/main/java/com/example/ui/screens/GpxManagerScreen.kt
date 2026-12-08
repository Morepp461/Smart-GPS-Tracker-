package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.gpx.GpxLibraryRepository
import com.example.map.RouteMapView
import com.example.tracking.RoutePoint
import com.example.ui.components.LiquidGlassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GpxManagerScreen(
    repository: GpxLibraryRepository,
    onBack: () -> Unit,
    onUseRoute: (Long, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val routes by repository.routes.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var selectedDetails by remember { mutableStateOf<com.example.gpx.ImportedRouteDetails?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var importing by remember { mutableStateOf(false) }
    var renameId by remember { mutableStateOf<Long?>(null) }
    var renameText by remember { mutableStateOf("") }
    var offRouteThresholdText by remember { mutableStateOf("60") }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importing = true
                error = null
                runCatching {
                    withContext(Dispatchers.IO) { repository.import(uri) }
                }.onSuccess { id ->
                    selectedId = id
                    selectedDetails = repository.details(id)
                }.onFailure { error = it.message ?: "GPX import failed." }
                importing = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("GPX Manager", style = MaterialTheme.typography.headlineSmall)
        }
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Import GPX 1.0 / 1.1", style = MaterialTheme.typography.titleMedium)
            Text(
                "Import route files from device storage. Original files and route points stay on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { importLauncher.launch(arrayOf("application/gpx+xml", "application/xml", "text/xml", "*/*")) },
                enabled = !importing
            ) {
                Icon(Icons.Filled.FileOpen, contentDescription = null)
                Text(if (importing) "Importing…" else "Choose GPX file")
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }

        if (routes.isEmpty()) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("No imported routes yet.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Text("Saved routes", style = MaterialTheme.typography.titleMedium)
            routes.forEach { route ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Route, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(
                            modifier = Modifier.weight(1f).clickable {
                                selectedId = route.id
                                scope.launch { selectedDetails = repository.details(route.id) }
                            }.padding(start = 10.dp)
                        ) {
                            Text(route.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${"%.2f".format(route.routeDistanceMeters / 1000.0)} km • ${route.pointCount} points • GPX ${route.gpxVersion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            renameId = route.id
                            renameText = route.name
                        }) { Text("Edit") }
                        IconButton(onClick = {
                            scope.launch {
                                repository.delete(route.id)
                                if (selectedId == route.id) {
                                    selectedId = null
                                    selectedDetails = null
                                }
                            }
                        }) { Icon(Icons.Filled.Delete, contentDescription = "Delete route") }
                    }
                }
            }
        }

        selectedDetails?.let { details ->
            Text("Route preview", style = MaterialTheme.typography.titleMedium)
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(details.route.name, style = MaterialTheme.typography.titleLarge)
                Text("Distance: ${"%.2f".format(details.route.routeDistanceMeters / 1000.0)} km")
                Text("Elevation data: ${if (details.route.hasElevation) "Available" else "Not provided by GPX"}")
                Text("Waypoints: ${details.points.count { it.pointType == "WAYPOINT" }}")
                OutlinedTextField(
                    value = offRouteThresholdText,
                    onValueChange = { value -> if (value.all(Char::isDigit) && value.length <= 3) offRouteThresholdText = value },
                    label = { Text("Off-route alert threshold (meters)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val threshold = offRouteThresholdText.toDoubleOrNull()?.coerceIn(15.0, 500.0) ?: 60.0
                        onUseRoute(details.route.id, threshold)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Use this route for tracking")
                }
                RouteMapView(
                    points = details.points.filter { it.pointType != "WAYPOINT" }.map {
                        RoutePoint(
                            latitude = it.latitude,
                            longitude = it.longitude,
                            timestampMs = it.timestampMs ?: 0L,
                            altitudeMeters = it.elevationMeters
                        )
                    },
                    isLiveTracking = false,
                    modifier = Modifier.fillMaxWidth().height(260.dp)
                )
            }
        }
    }

    if (renameId != null) {
        AlertDialog(
            onDismissRequest = { renameId = null },
            title = { Text("Rename route") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = renameId ?: return@TextButton
                    scope.launch {
                        runCatching { repository.rename(id, renameText) }
                            .onFailure { error = it.message }
                        selectedDetails = repository.details(id)
                    }
                    renameId = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameId = null }) { Text("Cancel") } }
        )
    }
}
