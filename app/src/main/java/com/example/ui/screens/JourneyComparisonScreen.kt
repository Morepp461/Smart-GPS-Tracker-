package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.database.JourneyEntity
import com.example.database.JourneySegmentEntity
import com.example.model.AppLanguage
import com.example.model.TransportMode
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.Formatters
import com.example.util.LocaleHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyComparisonScreen(
    first: JourneyEntity?,
    second: JourneyEntity?,
    firstSegments: List<JourneySegmentEntity> = emptyList(),
    secondSegments: List<JourneySegmentEntity> = emptyList(),
    language: AppLanguage,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val locale = remember(language) { LocaleHelper.resolveLocale(language) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.comparison_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("comparison_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cancel))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (first == null || second == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.unavailable))
            }
        } else {
            val unitKmh = stringResource(R.string.unit_kmh)
            val modeA = if (first.transportMode == TransportMode.OTHER && !first.customModeName.isNullOrBlank()) {
                first.customModeName
            } else stringResource(first.transportMode.labelResId)
            val modeB = if (second.transportMode == TransportMode.OTHER && !second.customModeName.isNullOrBlank()) {
                second.customModeName
            } else stringResource(second.transportMode.labelResId)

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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassCard(accentBorder = true, modifier = Modifier.weight(1f)) {
                            Text(
                                text = first.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = modeA,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = Formatters.formatDateTime(first.startTimestampMs, locale),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LiquidGlassCard(accentBorder = true, modifier = Modifier.weight(1f)) {
                            Text(
                                text = second.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = modeB,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = Formatters.formatDateTime(second.startTimestampMs, locale),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        CompareRow(
                            label = stringResource(R.string.metric_distance),
                            valA = Formatters.formatDistanceKm(first.totalDistanceMeters),
                            valB = Formatters.formatDistanceKm(second.totalDistanceMeters),
                            highlightA = first.totalDistanceMeters > second.totalDistanceMeters,
                            highlightB = second.totalDistanceMeters > first.totalDistanceMeters
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        CompareRow(
                            label = stringResource(R.string.metric_total_duration),
                            valA = Formatters.formatDurationHms(first.totalDurationMs),
                            valB = Formatters.formatDurationHms(second.totalDurationMs),
                            highlightA = first.totalDurationMs > second.totalDurationMs,
                            highlightB = second.totalDurationMs > first.totalDurationMs
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        CompareRow(
                            label = stringResource(R.string.metric_moving_time),
                            valA = Formatters.formatDurationHms(first.movingTimeMs),
                            valB = Formatters.formatDurationHms(second.movingTimeMs),
                            highlightA = first.movingTimeMs > second.movingTimeMs,
                            highlightB = second.movingTimeMs > first.movingTimeMs
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        CompareRow(
                            label = stringResource(R.string.metric_avg_speed_moving),
                            valA = first.averageSpeedMovingKmh.takeIf {
                                first.totalDistanceMeters > 0.0 && first.movingTimeMs > 1_000L
                            }?.let { "${Formatters.formatSpeedKmh(it)} $unitKmh" } ?: stringResource(R.string.unavailable),
                            valB = second.averageSpeedMovingKmh.takeIf {
                                second.totalDistanceMeters > 0.0 && second.movingTimeMs > 1_000L
                            }?.let { "${Formatters.formatSpeedKmh(it)} $unitKmh" } ?: stringResource(R.string.unavailable),
                            highlightA = first.totalDistanceMeters > 0.0 && first.movingTimeMs > 1_000L &&
                                (second.totalDistanceMeters <= 0.0 || second.movingTimeMs <= 1_000L ||
                                    first.averageSpeedMovingKmh > second.averageSpeedMovingKmh),
                            highlightB = second.totalDistanceMeters > 0.0 && second.movingTimeMs > 1_000L &&
                                (first.totalDistanceMeters <= 0.0 || first.movingTimeMs <= 1_000L ||
                                    second.averageSpeedMovingKmh > first.averageSpeedMovingKmh)
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        CompareRow(
                            label = stringResource(R.string.metric_max_speed),
                            valA = first.maxSpeedKmh.takeIf { it > 0.0 }
                                ?.let { "${Formatters.formatSpeedKmh(it)} $unitKmh" } ?: stringResource(R.string.unavailable),
                            valB = second.maxSpeedKmh.takeIf { it > 0.0 }
                                ?.let { "${Formatters.formatSpeedKmh(it)} $unitKmh" } ?: stringResource(R.string.unavailable),
                            highlightA = first.maxSpeedKmh > 0.0 &&
                                (second.maxSpeedKmh <= 0.0 || first.maxSpeedKmh > second.maxSpeedKmh),
                            highlightB = second.maxSpeedKmh > 0.0 &&
                                (first.maxSpeedKmh <= 0.0 || second.maxSpeedKmh > first.maxSpeedKmh)
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        val summaryA = comparisonSegmentSummary(firstSegments, modeA)
                        val summaryB = comparisonSegmentSummary(secondSegments, modeB)
                        CompareRow(
                            label = stringResource(R.string.transport_segments),
                            valA = summaryA,
                            valB = summaryB,
                            highlightA = false,
                            highlightB = false
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        CompareRow(
                            label = stringResource(R.string.metric_start_time),
                            valA = Formatters.formatDateTime(first.startTimestampMs, locale),
                            valB = Formatters.formatDateTime(second.startTimestampMs, locale),
                            highlightA = false,
                            highlightB = false
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun comparisonSegmentSummary(
    segments: List<JourneySegmentEntity>,
    fallbackMode: String
): String {
    val activeSegments = segments
        .filter { it.segmentType == "ACTIVE" }
        .sortedBy { it.startTimestampMs }
    val collapsed = mutableListOf<String>()
    for (segment in activeSegments) {
        val modeLabel = if (
            segment.transportMode == TransportMode.OTHER &&
            !segment.customModeName.isNullOrBlank()
        ) {
            segment.customModeName.orEmpty()
        } else {
            stringResource(segment.transportMode.labelResId)
        }
        if (collapsed.lastOrNull() != modeLabel) collapsed.add(modeLabel)
    }
    return collapsed.takeIf { it.isNotEmpty() }?.joinToString(" → ") ?: fallbackMode
}

@Composable
private fun CompareRow(
    label: String,
    valA: String,
    valB: String,
    highlightA: Boolean,
    highlightB: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = valA,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (highlightA) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (highlightA) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valB,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (highlightB) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (highlightB) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
