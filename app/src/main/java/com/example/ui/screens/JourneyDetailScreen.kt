package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.database.JourneyEntity
import com.example.database.JourneyDetails
import com.example.database.recordedRouteSamples
import com.example.database.hasRouteGapBefore
import com.example.database.JourneySegmentEntity
import com.example.database.LocationSampleEntity
import com.example.map.RouteMapView
import com.example.model.AppLanguage
import com.example.model.TransportMode
import com.example.tracking.RoutePoint
import com.example.ui.components.LineMetricChart
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MetricStatTile
import com.example.ui.components.transportModeIcon
import com.example.util.Formatters
import com.example.util.LocaleHelper
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JourneyDetailScreen(
    journey: JourneyEntity?,
    samples: List<LocationSampleEntity>,
    segments: List<JourneySegmentEntity>,
    language: AppLanguage,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onDelete: () -> Unit,
    onExportGpx: (android.net.Uri, (Result<Unit>) -> Unit) -> Unit,
    onExportCsv: (android.net.Uri, (Result<Unit>) -> Unit) -> Unit,
    onExportPdf: (android.net.Uri, (Result<Unit>) -> Unit) -> Unit,
    onShareImage: () -> Unit,
    onShareSummaryText: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val locale = remember(language) { LocaleHelper.resolveLocale(language) }
    val successMsg = stringResource(R.string.export_success)

    var showRenameDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val gpxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri ->
        uri?.let {
            onExportGpx(it) { res ->
                Toast.makeText(
                    context,
                    if (res.isSuccess) successMsg else context.getString(R.string.export_error, res.exceptionOrNull()?.message ?: ""),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let {
            onExportCsv(it) { res ->
                Toast.makeText(
                    context,
                    if (res.isSuccess) successMsg else context.getString(R.string.export_error, res.exceptionOrNull()?.message ?: ""),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let {
            onExportPdf(it) { res ->
                Toast.makeText(
                    context,
                    if (res.isSuccess) successMsg else context.getString(R.string.export_error, res.exceptionOrNull()?.message ?: ""),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(journey?.name ?: stringResource(R.string.journey_details)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cancel))
                    }
                },
                actions = {
                    if (journey != null) {
                        IconButton(onClick = { showRenameDialog = true }, modifier = Modifier.testTag("rename_journey_button")) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.rename_journey))
                        }
                        IconButton(onClick = onShareSummaryText, modifier = Modifier.testTag("share_summary_button")) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share_summary))
                        }
                        IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.testTag("delete_journey_button")) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_journey))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (journey == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.unavailable))
            }
        } else {
            val routeDetails = remember(journey, samples, segments) {
                JourneyDetails(journey, samples, segments)
            }
            val validSamples = remember(routeDetails) { routeDetails.recordedRouteSamples() }
            val routePoints = remember(validSamples, routeDetails) {
                validSamples.mapIndexed { index, sample ->
                    val previous = validSamples.getOrNull(index - 1)
                    RoutePoint(
                        latitude = sample.latitude,
                        longitude = sample.longitude,
                        timestampMs = sample.timestampMs,
                        altitudeMeters = sample.altitudeMeters,
                        speedKmh = sample.speedMps?.let { mps -> mps * 3.6 },
                        accuracyMeters = sample.horizontalAccuracyMeters,
                        isGapBefore = routeDetails.hasRouteGapBefore(sample, previous)
                    )
                }
            }
            val speedSeries = remember(validSamples) {
                validSamples.mapNotNull { it.speedMps?.let { mps -> mps * 3.6 } }
            }
            val elevationSeries = remember(validSamples) {
                validSamples.filter {
                    it.altitudeMeters != null && (it.verticalAccuracyMeters == null || it.verticalAccuracyMeters <= 45f)
                }.mapNotNull { it.altitudeMeters }
            }

            val unavailable = stringResource(R.string.unavailable)
            val unitKmh = stringResource(R.string.unit_kmh)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RouteMapView(
                        points = routePoints,
                        isLiveTracking = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatTile(
                            label = stringResource(R.string.metric_distance),
                            value = Formatters.formatDistanceValue(journey.totalDistanceMeters),
                            unit = stringResource(R.string.unit_km),
                            highlight = true,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatTile(
                            label = stringResource(R.string.metric_total_duration),
                            value = Formatters.formatDurationHms(journey.totalDurationMs),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatTile(
                            label = stringResource(R.string.metric_moving_time),
                            value = Formatters.formatDurationHms(journey.movingTimeMs),
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatTile(
                            label = stringResource(R.string.metric_stopped_time),
                            value = Formatters.formatDurationHms(journey.stoppedTimeMs),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatTile(
                            label = stringResource(R.string.metric_paused_time),
                            value = Formatters.formatDurationHms(journey.manualPausedTimeMs),
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatTile(
                            label = stringResource(R.string.metric_max_speed),
                            value = Formatters.formatSpeedKmh(journey.maxSpeedKmh.takeIf { it > 0.0 }, unavailable),
                            unit = if (journey.maxSpeedKmh > 0.0) unitKmh else null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = stringResource(R.string.time_categories_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatTile(
                            label = stringResource(R.string.metric_avg_speed_moving),
                            value = Formatters.formatSpeedKmh(
                                journey.averageSpeedMovingKmh.takeIf {
                                    journey.totalDistanceMeters > 0.0 && journey.movingTimeMs > 1_000L
                                },
                                unavailable
                            ),
                            unit = if (journey.totalDistanceMeters > 0.0 && journey.movingTimeMs > 1_000L) unitKmh else null,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatTile(
                            label = stringResource(R.string.metric_avg_speed_total),
                            value = Formatters.formatSpeedKmh(
                                journey.averageSpeedTotalKmh.takeIf {
                                    journey.totalDistanceMeters > 0.0 && journey.totalDurationMs > 1_000L
                                },
                                unavailable
                            ),
                            unit = if (journey.totalDistanceMeters > 0.0 && journey.totalDurationMs > 1_000L) unitKmh else null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatTile(
                            label = stringResource(R.string.metric_elevation_gain),
                            value = Formatters.formatElevationMeters(journey.elevationGainMeters, unavailable),
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatTile(
                            label = stringResource(R.string.metric_calories),
                            value = String.format(Locale.US, "%.0f", journey.estimatedCaloriesKcal),
                            unit = stringResource(R.string.unit_kcal),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = stringResource(R.string.calories_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Metadata & Coordinates
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        DetailRow(
                            label = stringResource(R.string.metric_start_time),
                            value = Formatters.formatDateTime(journey.startTimestampMs, locale)
                        )
                        DetailRow(
                            label = stringResource(R.string.metric_end_time),
                            value = journey.endTimestampMs?.let { Formatters.formatDateTime(it, locale) } ?: unavailable
                        )
                        DetailRow(
                            label = stringResource(R.string.metric_start_location),
                            value = Formatters.formatCoordinates(journey.startLatitude, journey.startLongitude, unavailable)
                        )
                        DetailRow(
                            label = stringResource(R.string.metric_end_location),
                            value = Formatters.formatCoordinates(journey.endLatitude, journey.endLongitude, unavailable)
                        )
                        val rejectedCount = (samples.size - validSamples.size).coerceAtLeast(0)
                        Text(
                            text = stringResource(R.string.samples_summary, validSamples.size, rejectedCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    // Speed & Elevation Graphs
                    LineMetricChart(
                        title = stringResource(R.string.speed_graph),
                        values = speedSeries,
                        lineColor = MaterialTheme.colorScheme.primary,
                        unitLabel = unitKmh
                    )

                    LineMetricChart(
                        title = stringResource(R.string.elevation_graph),
                        values = elevationSeries,
                        lineColor = Color(0xFF22C55E),
                        unitLabel = stringResource(R.string.unit_m)
                    )

                    // Transport Segments
                    if (segments.isNotEmpty()) {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.segments_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(8.dp))
                            segments.forEach { seg ->
                                val modeName = if (seg.transportMode == TransportMode.OTHER && !seg.customModeName.isNullOrBlank()) {
                                    seg.customModeName
                                } else {
                                    stringResource(seg.transportMode.labelResId)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = transportModeIcon(seg.transportMode),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        val segmentLabel = when (seg.segmentType) {
                                    "ACTIVE" -> stringResource(R.string.segment_active)
                                    "PAUSED_MANUAL" -> stringResource(R.string.segment_paused_manual)
                                    "PAUSED_AUTO" -> stringResource(R.string.segment_paused_auto)
                                    else -> seg.segmentType
                                }
                                Text("$modeName ($segmentLabel)", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    val startT = Formatters.formatTimeOnly(seg.startTimestampMs, locale)
                                    val endT = seg.endTimestampMs?.let { Formatters.formatTimeOnly(it, locale) } ?: "-"
                                    Text("$startT – $endT", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    // Journey Notes
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.notes_label),
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(
                                onClick = { showNotesDialog = true },
                                modifier = Modifier.testTag("edit_notes_button")
                            ) {
                                Text(stringResource(R.string.edit_notes))
                            }
                        }
                        Text(
                            text = journey.notes.ifBlank { stringResource(R.string.notes_placeholder) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (journey.notes.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Export & Share
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.export_and_share),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val safePrefix = journey.name.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
                            FilledTonalButton(
                                onClick = { gpxLauncher.launch("${safePrefix}.gpx") },
                                modifier = Modifier.testTag("export_gpx_button")
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.export_gpx))
                            }
                            FilledTonalButton(
                                onClick = { csvLauncher.launch("${safePrefix}.csv") },
                                modifier = Modifier.testTag("export_csv_button")
                            ) {
                                Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.export_csv))
                            }
                            FilledTonalButton(
                                onClick = { pdfLauncher.launch("${safePrefix}.pdf") },
                                modifier = Modifier.testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.export_pdf))
                            }
                            Button(
                                onClick = onShareImage,
                                modifier = Modifier.testTag("share_image_button")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.share_image))
                            }
                            OutlinedButton(
                                onClick = onShareSummaryText,
                                modifier = Modifier.testTag("share_text_button")
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.share_summary))
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }

            if (showRenameDialog) {
                var newName by remember { mutableStateOf(journey.name) }
                AlertDialog(
                    onDismissRequest = { showRenameDialog = false },
                    title = { Text(stringResource(R.string.rename_journey)) },
                    text = {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text(stringResource(R.string.new_journey_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        Button(
                            enabled = newName.trim().isNotEmpty(),
                            onClick = {
                                onRename(newName)
                                showRenameDialog = false
                            }
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRenameDialog = false }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                )
            }

            if (showNotesDialog) {
                var draftNotes by remember { mutableStateOf(journey.notes) }
                AlertDialog(
                    onDismissRequest = { showNotesDialog = false },
                    title = { Text(stringResource(R.string.edit_notes)) },
                    text = {
                        OutlinedTextField(
                            value = draftNotes,
                            onValueChange = { draftNotes = it },
                            placeholder = { Text(stringResource(R.string.notes_placeholder)) },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                onUpdateNotes(draftNotes)
                                showNotesDialog = false
                            }
                        ) {
                            Text(stringResource(R.string.save))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNotesDialog = false }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                )
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text(stringResource(R.string.delete_journey)) },
                    text = { Text(stringResource(R.string.delete_journey_confirm)) },
                    confirmButton = {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            onClick = {
                                showDeleteDialog = false
                                onDelete()
                            }
                        ) {
                            Text(stringResource(R.string.delete))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text(stringResource(R.string.cancel))
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
