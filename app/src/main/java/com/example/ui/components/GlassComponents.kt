package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GpsStatus
import com.example.model.TransportMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import java.util.Locale

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(22.dp)
    val bgBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.64f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
                MaterialTheme.colorScheme.surface.copy(alpha = 0.74f)
            )
        )
    }
    val borderColor = when {
        accentBorder -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
        isDark -> Color.White.copy(alpha = 0.30f)
        else -> Color.White.copy(alpha = 0.82f)
    }

    Box(
        modifier = modifier
            .shadow(elevation = 16.dp, shape = shape, clip = false)
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.1.dp, color = borderColor, shape = shape)
    ) {
        // Specular top reflection and a soft tinted wash make the glass treatment
        // visible without using expensive real-time backdrop blur during GPS tracking.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.18f else 0.42f),
                            Color.White.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.68f),
                            Color.White.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun LiquidGlassNavigationBar(
    content: @Composable RowScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    val glassBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            )
        } else {
            listOf(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f)
            )
        }
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(20.dp, shape, clip = false)
            .clip(shape)
            .background(glassBrush)
            .border(
                BorderStroke(1.dp, Color.White.copy(alpha = if (isDark) 0.28f else 0.72f)),
                shape
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
        )
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            content = content
        )
    }
}

fun transportModeIcon(mode: TransportMode): ImageVector = when (mode) {
    TransportMode.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
    TransportMode.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun
    TransportMode.BICYCLE -> Icons.AutoMirrored.Filled.DirectionsBike
    TransportMode.MOTORCYCLE -> Icons.Filled.TwoWheeler
    TransportMode.CAR -> Icons.Filled.DirectionsCar
    TransportMode.BUS -> Icons.Filled.DirectionsBus
    TransportMode.TRAIN -> Icons.Filled.Train
    TransportMode.OTHER -> Icons.Filled.Explore
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransportModeSelectorGrid(
    selectedMode: TransportMode,
    onSelectMode: (TransportMode) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 4
    ) {
        TransportMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val bgColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            }
            val fgColor = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            val border = if (selected) {
                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = border,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectMode(mode) }
                    .testTag("mode_chip_${mode.name.lowercase(Locale.ROOT)}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = transportModeIcon(mode),
                        contentDescription = stringResource(mode.labelResId),
                        tint = fgColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(mode.labelResId),
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GpsStatusBadge(
    status: GpsStatus,
    modifier: Modifier = Modifier
) {
    val (labelRes, color, icon) = when (status) {
        GpsStatus.GOOD -> Triple(R.string.gps_good, SignalGreen, Icons.Filled.GpsFixed)
        GpsStatus.ACQUIRING -> Triple(R.string.gps_acquiring, SignalAmber, Icons.Filled.GpsNotFixed)
        GpsStatus.WEAK -> Triple(R.string.gps_weak, SignalAmber, Icons.Filled.GpsNotFixed)
        GpsStatus.UNAVAILABLE -> Triple(R.string.gps_unavailable, SignalRed, Icons.Filled.GpsOff)
    }

    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = modifier.testTag("gps_status_badge")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

@Composable
fun MetricStatTile(
    label: String,
    value: String,
    unit: String? = null,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    LiquidGlassCard(
        modifier = modifier,
        accentBorder = highlight
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!unit.isNullOrBlank()) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
fun LineMetricChart(
    title: String,
    values: List<Double>,
    lineColor: Color,
    unitLabel: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (values.size >= 2) {
                val minV = values.min()
                val maxV = values.max()
                Text(
                    text = String.format(Locale.US, "%.1f – %.1f %s", minV, maxV, unitLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (values.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.chart_insufficient_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
            ) {
                val minVal = values.min()
                val maxVal = values.max()
                val span = (maxVal - minVal).coerceAtLeast(1.0)
                val pad = 8.dp.toPx()
                val w = (size.width - pad * 2).coerceAtLeast(10f)
                val h = (size.height - pad * 2).coerceAtLeast(10f)

                for (i in 0..3) {
                    val y = pad + (h / 3f) * i
                    drawLine(gridColor, Offset(pad, y), Offset(size.width - pad, y), strokeWidth = 1f)
                }

                val pts = values.mapIndexed { idx, v ->
                    val x = pad + (idx.toFloat() / (values.size - 1).coerceAtLeast(1)) * w
                    val y = pad + (1f - ((v - minVal) / span).toFloat()) * h
                    Offset(x, y)
                }

                val strokePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                }
                val fillPath = Path().apply {
                    moveTo(pts.first().x, size.height - pad)
                    for (pt in pts) lineTo(pt.x, pt.y)
                    lineTo(pts.last().x, size.height - pad)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
                    )
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
