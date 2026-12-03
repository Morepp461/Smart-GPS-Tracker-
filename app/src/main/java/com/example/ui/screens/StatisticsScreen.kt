package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.database.JourneyEntity
import com.example.ui.components.LineMetricChart
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.MetricStatTile
import com.example.ui.components.transportModeIcon
import com.example.ui.viewmodel.AggregateStatistics
import com.example.util.Formatters
import java.util.Locale

@Composable
fun StatisticsScreen(
    stats: AggregateStatistics,
    journeys: List<JourneyEntity>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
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
            Text(
                text = stringResource(R.string.statistics_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (stats.journeyCount == 0) {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = stringResource(R.string.statistics_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val unitKmh = stringResource(R.string.unit_kmh)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        label = stringResource(R.string.total_journeys),
                        value = stats.journeyCount.toString(),
                        highlight = true,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = stringResource(R.string.metric_distance),
                        value = Formatters.formatDistanceValue(stats.totalDistanceMeters),
                        unit = stringResource(R.string.unit_km),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        label = stringResource(R.string.metric_total_duration),
                        value = Formatters.formatDurationHms(stats.totalDurationMs),
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = stringResource(R.string.metric_moving_time),
                        value = Formatters.formatDurationHms(stats.totalMovingTimeMs),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        label = stringResource(R.string.metric_stopped_time),
                        value = Formatters.formatDurationHms(stats.totalStoppedTimeMs),
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = stringResource(R.string.metric_paused_time),
                        value = Formatters.formatDurationHms(stats.totalManualPausedTimeMs),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        label = stringResource(R.string.metric_avg_speed_moving),
                        value = Formatters.formatSpeedKmh(
                            stats.averageSpeedMovingKmh.takeIf {
                                stats.totalDistanceMeters > 0.0 && stats.totalMovingTimeMs > 1_000L
                            },
                            stringResource(R.string.unavailable)
                        ),
                        unit = if (stats.totalDistanceMeters > 0.0 && stats.totalMovingTimeMs > 1_000L) unitKmh else null,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = stringResource(R.string.metric_avg_speed_total),
                        value = Formatters.formatSpeedKmh(
                            stats.averageSpeedTotalKmh.takeIf {
                                stats.totalDistanceMeters > 0.0 && stats.totalDurationMs > 1_000L
                            },
                            stringResource(R.string.unavailable)
                        ),
                        unit = if (stats.totalDistanceMeters > 0.0 && stats.totalDurationMs > 1_000L) unitKmh else null,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        label = stringResource(R.string.metric_max_speed),
                        value = Formatters.formatSpeedKmh(
                            stats.fastestMaxSpeedKmh.takeIf { it > 0.0 },
                            stringResource(R.string.unavailable)
                        ),
                        unit = if (stats.fastestMaxSpeedKmh > 0.0) unitKmh else null,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = stringResource(R.string.metric_calories),
                        value = String.format(Locale.US, "%.0f", stats.totalCaloriesKcal),
                        unit = stringResource(R.string.unit_kcal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = stringResource(R.string.time_categories_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.calories_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val recentChronological = remember(journeys) {
                    journeys.take(15).reversed().filter {
                        it.totalDistanceMeters > 0.0 && it.movingTimeMs > 1_000L
                    }
                }
                LineMetricChart(
                    title = stringResource(R.string.speed_graph),
                    values = recentChronological.map { it.averageSpeedMovingKmh },
                    lineColor = MaterialTheme.colorScheme.primary,
                    unitLabel = unitKmh
                )

                if (stats.distanceByMode.isNotEmpty()) {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.mode_breakdown),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(10.dp))
                        val maxDist = stats.totalDistanceMeters.coerceAtLeast(1.0)
                        stats.distanceByMode.entries
                            .sortedByDescending { it.value }
                            .forEach { (mode, dist) ->
                                val count = stats.countByMode[mode] ?: 0
                                val fraction = (dist / maxDist).toFloat().coerceIn(0f, 1f)
                                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = transportModeIcon(mode),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "${stringResource(mode.labelResId)} ($count)",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        Text(
                                            text = Formatters.formatDistanceKm(dist),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
