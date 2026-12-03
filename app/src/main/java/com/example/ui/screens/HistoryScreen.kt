package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.database.JourneyEntity
import com.example.model.AppLanguage
import com.example.model.TransportMode
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.transportModeIcon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.Formatters
import com.example.util.LocaleHelper

@Composable
fun HistoryScreen(
    journeys: List<JourneyEntity>,
    searchQuery: String,
    filterMode: TransportMode?,
    language: AppLanguage,
    onSearchChange: (String) -> Unit,
    onFilterModeChange: (TransportMode?) -> Unit,
    onJourneyClick: (Long) -> Unit,
    onCompareJourneys: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var compareMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    val locale = remember(language) { LocaleHelper.resolveLocale(language) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (journeys.size >= 2) {
                    if (compareMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    compareMode = false
                                    selectedIds.clear()
                                }
                            ) {
                                Text(stringResource(R.string.cancel))
                            }
                            Button(
                                enabled = selectedIds.size == 2,
                                onClick = {
                                    if (selectedIds.size == 2) {
                                        onCompareJourneys(selectedIds[0], selectedIds[1])
                                        compareMode = false
                                        selectedIds.clear()
                                    }
                                },
                                modifier = Modifier.testTag("launch_compare_button")
                            ) {
                                Text(stringResource(R.string.compare_selected, selectedIds.size))
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { compareMode = true },
                            modifier = Modifier.testTag("toggle_compare_mode_button")
                        ) {
                            Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.compare_mode))
                        }
                    }
                }
            }

            if (compareMode) {
                Text(
                    text = stringResource(R.string.select_two_to_compare),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_journeys)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterMode == null,
                    onClick = { onFilterModeChange(null) },
                    label = { Text(stringResource(R.string.all_modes)) }
                )
                TransportMode.entries.forEach { mode ->
                    FilterChip(
                        selected = filterMode == mode,
                        onClick = { onFilterModeChange(if (filterMode == mode) null else mode) },
                        label = { Text(stringResource(mode.labelResId)) }
                    )
                }
            }

            if (journeys.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = stringResource(R.string.history_empty_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.history_empty_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(journeys, key = { it.id }) { journey ->
                        val isSelected = selectedIds.contains(journey.id)
                        val modeLabel = if (
                            journey.transportMode == TransportMode.OTHER &&
                            !journey.customModeName.isNullOrBlank()
                        ) {
                            journey.customModeName
                        } else {
                            stringResource(journey.transportMode.labelResId)
                        }

                        LiquidGlassCard(
                            accentBorder = isSelected,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    if (compareMode) {
                                        if (isSelected) {
                                            selectedIds.remove(journey.id)
                                        } else if (selectedIds.size < 2) {
                                            selectedIds.add(journey.id)
                                        }
                                    } else {
                                        onJourneyClick(journey.id)
                                    }
                                }
                                .testTag("history_item_${journey.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = transportModeIcon(journey.transportMode),
                                        contentDescription = modeLabel,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = journey.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$modeLabel • ${Formatters.formatDateTime(journey.startTimestampMs, locale)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                HistoryMetricMini(
                                    label = stringResource(R.string.metric_distance),
                                    value = Formatters.formatDistanceKm(journey.totalDistanceMeters)
                                )
                                HistoryMetricMini(
                                    label = stringResource(R.string.metric_total_duration),
                                    value = Formatters.formatDurationHms(journey.totalDurationMs)
                                )
                                HistoryMetricMini(
                                    label = stringResource(R.string.metric_avg_speed),
                                    value = journey.averageSpeedMovingKmh.takeIf {
                                        journey.totalDistanceMeters > 0.0 && journey.movingTimeMs > 1_000L
                                    }?.let {
                                        "${Formatters.formatSpeedKmh(it)} ${stringResource(R.string.unit_kmh)}"
                                    } ?: stringResource(R.string.unavailable)
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
    }
}

@Composable
private fun HistoryMetricMini(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
