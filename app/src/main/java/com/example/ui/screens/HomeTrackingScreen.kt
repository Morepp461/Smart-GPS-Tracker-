package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.location.LocationManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import android.app.NotificationManager
import com.example.notification.TrackingNotificationManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.map.RouteMapView
import com.example.model.GpsStatus
import com.example.model.JourneyStatus
import com.example.model.TransportMode
import com.example.tracking.ActiveTrackingState
import com.example.ui.components.GpsStatusBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MetricStatTile
import com.example.ui.components.TransportModeSelectorGrid
import com.example.ui.components.transportModeIcon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SignalAmber
import com.example.util.Formatters

@Composable
fun HomeTrackingScreen(
    trackingState: ActiveTrackingState,
    onStartJourney: (title: String, mode: TransportMode, customMode: String?) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStopConfirmed: () -> Unit,
    onSwitchMode: (TransportMode, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var hasForegroundLocation by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    var hasNotificationPermission by remember {
        mutableStateOf(
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED) &&
                areTrackingNotificationsEnabled(context)
        )
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasForegroundLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        hasNotificationPermission = areTrackingNotificationsEnabled(context)
    }

    val fgLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasForegroundLocation = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        hasNotificationPermission = areTrackingNotificationsEnabled(context)
    }

    var selectedMode by rememberSaveable { mutableStateOf(TransportMode.WALKING) }
    var customModeText by rememberSaveable { mutableStateOf("") }
    var journeyTitle by rememberSaveable { mutableStateOf("") }

    var showStopConfirmDialog by remember { mutableStateOf(false) }
    var showSwitchModeDialog by remember { mutableStateOf(false) }
    var dismissedNotifBanner by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!trackingState.isActive) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.ready_to_track),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                trackingState.errorMessageResId?.let { messageResId ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(messageResId),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Contextual Permission Prompts
                if (!hasForegroundLocation) {
                    PermissionBannerCard(
                        icon = Icons.Filled.Security,
                        title = stringResource(R.string.permission_location_title),
                        body = stringResource(R.string.permission_location_rationale),
                        actionLabel = stringResource(R.string.grant_permission),
                        onAction = {
                            fgLocationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        testTag = "grant_location_permission_button"
                    )
                }

                if (!hasNotificationPermission && !dismissedNotifBanner) {
                    PermissionBannerCard(
                        icon = Icons.Filled.Notifications,
                        title = stringResource(R.string.permission_notification_title),
                        body = stringResource(R.string.permission_notification_rationale),
                        actionLabel = stringResource(R.string.grant_permission),
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openNotificationSettings(context)
                            }
                        },
                        onDismiss = { dismissedNotifBanner = true },
                        testTag = "grant_notification_permission_button"
                    )
                }

                // Pre-start Configuration Card
                LiquidGlassCard(accentBorder = true) {
                    Text(
                        text = stringResource(R.string.select_transport_mode),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    TransportModeSelectorGrid(
                        selectedMode = selectedMode,
                        onSelectMode = { selectedMode = it }
                    )

                    AnimatedVisibility(visible = selectedMode == TransportMode.OTHER) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = customModeText,
                                onValueChange = { customModeText = it },
                                label = { Text(stringResource(R.string.custom_mode_label)) },
                                placeholder = { Text(stringResource(R.string.custom_mode_placeholder)) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_mode_input")
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = journeyTitle,
                        onValueChange = { journeyTitle = it },
                        label = { Text(stringResource(R.string.journey_name_optional)) },
                        placeholder = { Text(stringResource(R.string.journey_name_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("journey_title_input")
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.multi_mode_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        if (!hasForegroundLocation) {
                            fgLocationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else if (!isDeviceLocationEnabled(context)) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                        } else {
                            onStartJourney(journeyTitle, selectedMode, customModeText)
                            journeyTitle = ""
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(vertical = 18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("start_journey_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.start_journey),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                // ACTIVE TRACKING LIVE DASHBOARD
                val statusLabel = when (trackingState.status) {
                    JourneyStatus.TRACKING -> stringResource(R.string.status_tracking)
                    JourneyStatus.PAUSED_MANUAL -> stringResource(R.string.status_paused_manual)
                    JourneyStatus.PAUSED_AUTO -> stringResource(R.string.status_paused_auto)
                    else -> stringResource(R.string.status_idle)
                }
                val modeLabel = if (
                    trackingState.currentMode == TransportMode.OTHER &&
                    !trackingState.customModeName.isNullOrBlank()
                ) {
                    trackingState.customModeName
                } else {
                    stringResource(trackingState.currentMode.labelResId)
                }

                // Top Live Status Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (trackingState.status == JourneyStatus.TRACKING) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        } else {
                            SignalAmber.copy(alpha = 0.18f)
                        },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = transportModeIcon(trackingState.currentMode),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$modeLabel • $statusLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    GpsStatusBadge(status = trackingState.gpsStatus)
                }

                if (!hasNotificationPermission) {
                    PermissionBannerCard(
                        icon = Icons.Filled.Notifications,
                        title = stringResource(R.string.permission_notification_title),
                        body = stringResource(R.string.permission_notification_rationale),
                        actionLabel = stringResource(R.string.grant_permission),
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openNotificationSettings(context)
                            }
                        },
                        testTag = "active_notification_permission_button"
                    )
                }

                // Error / GPS warning banner when applicable
                if (!trackingState.isLocationEnabled || !trackingState.hasLocationPermission) {
                    LiquidGlassCard(accentBorder = true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        if (!trackingState.hasLocationPermission) R.string.gps_permission_needed
                                        else R.string.gps_disabled_error
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(
                                onClick = {
                                    val intent = if (!trackingState.hasLocationPermission) {
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                    } else {
                                        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                            ) {
                                Text(stringResource(R.string.open_location_settings))
                            }
                        }
                    }
                } else if (trackingState.gpsStatus == GpsStatus.WEAK) {
                    Surface(
                        color = SignalAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.gps_weak_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Hero Stopwatch & Total Distance Card
                LiquidGlassCard(accentBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.metric_total_duration).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatDurationHms(trackingState.totalDurationMs),
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("live_stopwatch_text")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.metric_distance),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatDistanceKm(trackingState.totalDistanceMeters),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("live_distance_text")
                            )
                        }
                        FilledTonalButton(
                            onClick = { showSwitchModeDialog = true },
                            modifier = Modifier.testTag("switch_mode_button")
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.switch_mode))
                        }
                    }
                }

                // Live Telemetry Grid
                val unavailable = stringResource(R.string.unavailable)
                val unitKmh = stringResource(R.string.unit_kmh)
                val currentSpeedText = if (trackingState.currentSpeedKmh != null) {
                    Formatters.formatSpeedKmh(trackingState.currentSpeedKmh)
                } else {
                    unavailable
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        label = stringResource(R.string.metric_current_speed),
                        value = currentSpeedText,
                        unit = if (trackingState.currentSpeedKmh != null) unitKmh else null,
                        highlight = true,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = stringResource(R.string.metric_avg_speed),
                        value = Formatters.formatSpeedKmh(
                            trackingState.averageSpeedMovingKmh.takeIf {
                                trackingState.totalDistanceMeters > 0.0 && trackingState.movingTimeMs > 1_000L
                            },
                            unavailable
                        ),
                        unit = if (trackingState.totalDistanceMeters > 0.0 && trackingState.movingTimeMs > 1_000L) unitKmh else null,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        label = stringResource(R.string.metric_max_speed),
                        value = Formatters.formatSpeedKmh(trackingState.maxSpeedKmh.takeIf { it > 0.0 }, unavailable),
                        unit = if (trackingState.maxSpeedKmh > 0.0) unitKmh else null,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = stringResource(R.string.metric_moving_time),
                        value = Formatters.formatDurationHms(trackingState.movingTimeMs),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        label = stringResource(R.string.metric_stopped_time),
                        value = Formatters.formatDurationHms(trackingState.stoppedTimeMs),
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = stringResource(R.string.metric_paused_time),
                        value = Formatters.formatDurationHms(trackingState.manualPausedTimeMs),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Live Map
                RouteMapView(
                    points = trackingState.routePoints,
                    isLiveTracking = true,
                    currentLat = trackingState.lastFixLatitude,
                    currentLon = trackingState.lastFixLongitude,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                )

                // Control Buttons: Pause/Resume & Stop
                val isPaused = trackingState.status == JourneyStatus.PAUSED_MANUAL ||
                    trackingState.status == JourneyStatus.PAUSED_AUTO
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = { if (isPaused) onResume() else onPause() },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pause_resume_button")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isPaused) R.string.resume_tracking else R.string.pause_tracking
                            ),
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = { showStopConfirmDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stop_journey_button")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.stop_tracking),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showStopConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showStopConfirmDialog = false },
            title = { Text(stringResource(R.string.confirm_stop_title)) },
            text = { Text(stringResource(R.string.confirm_stop_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showStopConfirmDialog = false
                        onStopConfirmed()
                    },
                    modifier = Modifier.testTag("confirm_stop_button")
                ) {
                    Text(stringResource(R.string.confirm_finish))
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopConfirmDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showSwitchModeDialog) {
        var nextMode by remember { mutableStateOf(trackingState.currentMode) }
        var nextCustom by remember { mutableStateOf(trackingState.customModeName ?: "") }
        AlertDialog(
            onDismissRequest = { showSwitchModeDialog = false },
            title = { Text(stringResource(R.string.change_transport_mode)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TransportModeSelectorGrid(
                        selectedMode = nextMode,
                        onSelectMode = { nextMode = it }
                    )
                    if (nextMode == TransportMode.OTHER) {
                        OutlinedTextField(
                            value = nextCustom,
                            onValueChange = { nextCustom = it },
                            label = { Text(stringResource(R.string.custom_mode_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSwitchMode(nextMode, nextCustom)
                        showSwitchModeDialog = false
                    }
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSwitchModeDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun PermissionBannerCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String,
    onDismiss: (() -> Unit)? = null
) {
    LiquidGlassCard(accentBorder = true) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 2.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAction,
                        modifier = Modifier.testTag(testTag)
                    ) {
                        Text(actionLabel)
                    }
                    if (onDismiss != null) {
                        OutlinedButton(onClick = onDismiss) {
                            Text(stringResource(R.string.not_now))
                        }
                    }
                }
            }
        }
    }
}

private fun openNotificationSettings(context: android.content.Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }
    runCatching { context.startActivity(intent) }
}

private fun areTrackingNotificationsEnabled(context: android.content.Context): Boolean {
    val runtimePermissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    if (!runtimePermissionGranted || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
        return false
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = context.getSystemService(NotificationManager::class.java)
            ?.getNotificationChannel(TrackingNotificationManager.TRACKING_CHANNEL_ID)
        if (channel?.importance == NotificationManager.IMPORTANCE_NONE) return false
    }
    return true
}

private fun isDeviceLocationEnabled(context: android.content.Context): Boolean {
    val manager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? LocationManager
        ?: return false
    return runCatching {
        manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }.getOrDefault(false)
}
