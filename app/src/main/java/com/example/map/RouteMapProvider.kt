package com.example.map

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.tracking.RoutePoint
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.ceil
import kotlin.math.max

/**
 * Maintainable Map Provider abstraction decoupling GPS tracking from the map renderer.
 */
interface MapConnectivityChecker {
    fun isOnline(context: Context): Boolean
}

object DefaultMapConnectivityChecker : MapConnectivityChecker {
    override fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

@Composable
fun RouteMapView(
    points: List<RoutePoint>,
    isLiveTracking: Boolean,
    modifier: Modifier = Modifier,
    currentLat: Double? = null,
    currentLon: Double? = null
) {
    val context = LocalContext.current
    var connectivityRevision by remember { mutableIntStateOf(0) }
    val isOnline = remember(points.size, isLiveTracking, connectivityRevision) {
        DefaultMapConnectivityChecker.isOnline(context)
    }
    val displayPoints = remember(points) { simplifyRoutePoints(points) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var osmFailed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .testTag("route_map_container")
    ) {
        if (isOnline && !osmFailed) {
            OsmMapContainer(
                points = displayPoints,
                isLiveTracking = isLiveTracking,
                currentLat = currentLat,
                currentLon = currentLon,
                recenterTrigger = recenterTrigger,
                onMapFailure = { osmFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            OfflineVectorRouteMap(
                points = displayPoints,
                isLiveTracking = isLiveTracking,
                currentLat = currentLat,
                currentLon = currentLon,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Required attribution only when OpenStreetMap tiles are actually displayed.
        if (isOnline && !osmFailed) {
            Text(
                text = "© OpenStreetMap contributors",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .clickable {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.openstreetmap.org/copyright")
                                )
                            )
                        }
                    }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            )
        }

        // Offline notice pill (never blocks GPS tracking)
        if (!isOnline || osmFailed) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clickable {
                        connectivityRevision++
                        osmFailed = false
                        recenterTrigger++
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.map_offline_notice),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Recenter button when points exist
        if (isOnline && !osmFailed &&
            (displayPoints.isNotEmpty() || (currentLat != null && currentLon != null))
        ) {
            FilledTonalIconButton(
                onClick = { recenterTrigger++ },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(48.dp)
                    .testTag("map_recenter_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.MyLocation,
                    contentDescription = stringResource(R.string.recenter_map)
                )
            }
        }
    }
}

@Composable
private fun OsmMapContainer(
    points: List<RoutePoint>,
    isLiveTracking: Boolean,
    currentLat: Double?,
    currentLon: Double?,
    recenterTrigger: Int,
    onMapFailure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val startLabel = stringResource(R.string.map_start_marker)
    val endLabel = stringResource(if (isLiveTracking) R.string.map_current_marker else R.string.map_end_marker)

    // Recreate the Android View when the localized Context changes; never retain a MapView
    // created from an obsolete configuration context after an in-app language switch.
    val mapView = remember(context) {
        runCatching {
            // Identify this app to the public OSM tile service instead of using a generic library UA.
            Configuration.getInstance().userAgentValue =
                "SmartGPSTracker/1.0 (https://github.com/Morepp461/Smart-GPS-Tracker-)"
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(16.0)
            }
        }.onFailure { onMapFailure() }.getOrNull()
    }

    if (mapView == null) {
        OfflineVectorRouteMap(points, isLiveTracking, currentLat, currentLon, modifier)
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(mapView, lifecycleOwner) {
        var resumed = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!resumed) {
                    mapView.onResume()
                    resumed = true
                }
                Lifecycle.Event.ON_PAUSE -> if (resumed) {
                    mapView.onPause()
                    resumed = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) && !resumed) {
            mapView.onResume()
            resumed = true
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (resumed) mapView.onPause()
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        update = { mv ->
            val previous = mv.tag as? MapViewRenderState
            val pointsChanged = previous == null || previous.points !== points
            val locationChanged = previous == null ||
                previous.currentLat != currentLat || previous.currentLon != currentLon
            val labelsChanged = previous == null ||
                previous.startLabel != startLabel || previous.endLabel != endLabel
            val liveChanged = previous == null || previous.isLiveTracking != isLiveTracking
            val recenterChanged = previous == null || previous.recenterTrigger != recenterTrigger
            val overlaysChanged = pointsChanged || locationChanged || labelsChanged
            val cameraChanged = pointsChanged || locationChanged || liveChanged || recenterChanged

            val geoPoints = if (overlaysChanged || cameraChanged) {
                points.map { GeoPoint(it.latitude, it.longitude) }
            } else {
                emptyList()
            }

            if (overlaysChanged) {
                mv.overlays.clear()
                val routeLines = mutableListOf<MutableList<GeoPoint>>()
                points.forEachIndexed { index, point ->
                    if (index == 0 || point.isGapBefore) routeLines.add(mutableListOf())
                    routeLines.last().add(geoPoints[index])
                }
                routeLines.filter { it.size >= 2 }.forEach { linePoints ->
                    val polyline = Polyline(mv).apply {
                        setPoints(linePoints)
                        outlinePaint.color = AndroidColor.parseColor("#E53935")
                        outlinePaint.strokeWidth = 10f
                        outlinePaint.strokeCap = AndroidPaint.Cap.ROUND
                        outlinePaint.strokeJoin = AndroidPaint.Join.ROUND
                    }
                    mv.overlays.add(polyline)
                }

                if (geoPoints.isNotEmpty()) {
                    val startMarker = Marker(mv).apply {
                        position = geoPoints.first()
                        title = startLabel
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    mv.overlays.add(startMarker)

                    val endMarker = Marker(mv).apply {
                        position = geoPoints.last()
                        title = endLabel
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    mv.overlays.add(endMarker)
                } else if (currentLat != null && currentLon != null) {
                    val currentMarker = Marker(mv).apply {
                        position = GeoPoint(currentLat, currentLon)
                        title = endLabel
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    mv.overlays.add(currentMarker)
                }
            }

            if (cameraChanged) {
                if (isLiveTracking) {
                    val target = geoPoints.lastOrNull()
                        ?: if (currentLat != null && currentLon != null) GeoPoint(currentLat, currentLon) else null
                    if (target != null) {
                        mv.controller.animateTo(target)
                        if (mv.zoomLevelDouble < 15.0) mv.controller.setZoom(16.5)
                    }
                } else if (geoPoints.size >= 2) {
                    runCatching {
                        val bbox = BoundingBox.fromGeoPointsSafe(geoPoints)
                        mv.post { runCatching { mv.zoomToBoundingBox(bbox, true, 64) } }
                    }
                } else if (geoPoints.size == 1) {
                    mv.controller.setCenter(geoPoints.first())
                    mv.controller.setZoom(16.5)
                }
            }

            mv.tag = MapViewRenderState(
                points = points,
                currentLat = currentLat,
                currentLon = currentLon,
                isLiveTracking = isLiveTracking,
                recenterTrigger = recenterTrigger,
                startLabel = startLabel,
                endLabel = endLabel
            )
            if (overlaysChanged || cameraChanged) mv.invalidate()
        },
        modifier = modifier
    )
}

private data class MapViewRenderState(
    val points: List<RoutePoint>,
    val currentLat: Double?,
    val currentLon: Double?,
    val isLiveTracking: Boolean,
    val recenterTrigger: Int,
    val startLabel: String,
    val endLabel: String
)

private fun simplifyRoutePoints(
    points: List<RoutePoint>,
    maxPoints: Int = 2_500
): List<RoutePoint> {
    if (points.size <= maxPoints) return points
    val stride = ceil(points.size.toDouble() / maxPoints).toInt().coerceAtLeast(1)
    return buildList {
        points.forEachIndexed { index, point ->
            val isGapBoundary = point.isGapBefore ||
                (index < points.lastIndex && points[index + 1].isGapBefore)
            if (index == 0 || index == points.lastIndex || index % stride == 0 || isGapBoundary) {
                add(point)
            }
        }
    }
}

@Composable
fun OfflineVectorRouteMap(
    points: List<RoutePoint>,
    isLiveTracking: Boolean,
    currentLat: Double? = null,
    currentLon: Double? = null,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    val routeColor = Color(0xFFE53935)
    val startColor = Color(0xFF22C55E)
    val endColor = Color(0xFFEF4444)

    Box(modifier = modifier) {
        if (points.isEmpty() && (currentLat == null || currentLon == null)) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = stringResource(R.string.no_route_points),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Draw subtle tactical grid
                val step = 48.dp.toPx()
                var x = 0f
                while (x <= size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }

                val coords = if (points.isNotEmpty()) {
                    points.map { it.latitude to it.longitude }
                } else {
                    listOf(currentLat!! to currentLon!!)
                }

                val minLat = coords.minOf { it.first }
                val maxLat = coords.maxOf { it.first }
                val minLon = coords.minOf { it.second }
                val maxLon = coords.maxOf { it.second }
                val latSpan = max(maxLat - minLat, 0.0004)
                val lonSpan = max(maxLon - minLon, 0.0004)

                val pad = 36.dp.toPx()
                val drawW = (size.width - pad * 2).coerceAtLeast(10f)
                val drawH = (size.height - pad * 2).coerceAtLeast(10f)

                val offsets = coords.map { (lat, lon) ->
                    val nx = ((lon - minLon) / lonSpan).toFloat()
                    val ny = 1f - ((lat - minLat) / latSpan).toFloat()
                    Offset(pad + nx * drawW, pad + ny * drawH)
                }

                if (offsets.size >= 2) {
                    val path = Path().apply {
                        offsets.forEachIndexed { index, point ->
                            if (index == 0 || points.getOrNull(index)?.isGapBefore == true) {
                                moveTo(point.x, point.y)
                            } else {
                                lineTo(point.x, point.y)
                            }
                        }
                    }
                    drawPath(
                        path = path,
                        color = routeColor.copy(alpha = 0.25f),
                        style = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = routeColor,
                        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                val first = offsets.first()
                drawCircle(color = Color.White, radius = 11f, center = first)
                drawCircle(color = startColor, radius = 8f, center = first)

                val last = offsets.last()
                if (isLiveTracking) {
                    drawCircle(color = endColor.copy(alpha = 0.28f), radius = 20f, center = last)
                }
                drawCircle(color = Color.White, radius = 11f, center = last)
                drawCircle(color = endColor, radius = 8f, center = last)
            }
        }
    }
}
