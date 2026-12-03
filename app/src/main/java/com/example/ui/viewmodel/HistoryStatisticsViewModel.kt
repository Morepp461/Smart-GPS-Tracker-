package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartGpsApp
import com.example.database.JourneyDetails
import com.example.database.JourneyEntity
import com.example.database.JourneySegmentEntity
import com.example.database.LocationSampleEntity
import com.example.distance.DistanceCalculator
import com.example.distance.JourneyModeStatistics
import com.example.model.AppLanguage
import com.example.model.TransportMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AggregateStatistics(
    val journeyCount: Int = 0,
    val totalDistanceMeters: Double = 0.0,
    val totalDurationMs: Long = 0L,
    val totalMovingTimeMs: Long = 0L,
    val totalStoppedTimeMs: Long = 0L,
    val totalManualPausedTimeMs: Long = 0L,
    val averageSpeedMovingKmh: Double = 0.0,
    val averageSpeedTotalKmh: Double = 0.0,
    val fastestMaxSpeedKmh: Double = 0.0,
    val totalCaloriesKcal: Double = 0.0,
    val countByMode: Map<TransportMode, Int> = emptyMap(),
    val distanceByMode: Map<TransportMode, Double> = emptyMap()
)

class HistoryStatisticsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SmartGpsApp
    private val repository = app.journeyRepository
    private val exportManager = app.exportManager

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterMode = MutableStateFlow<TransportMode?>(null)
    val filterMode: StateFlow<TransportMode?> = _filterMode.asStateFlow()

    val completedJourneys: StateFlow<List<JourneyEntity>> = repository.completedJourneys
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredJourneys: StateFlow<List<JourneyEntity>> = combine(
        completedJourneys,
        _searchQuery,
        _filterMode,
        repository.allSegments
    ) { journeys, query, mode, segments ->
        journeys.filter { j ->
            val journeyModes = segments.filter { it.journeyId == j.id && it.segmentType == "ACTIVE" }
                .map { it.transportMode }.toSet()
            val matchesMode = mode == null ||
                (journeyModes.ifEmpty { setOf(j.transportMode) }.contains(mode))
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                j.name.contains(q, ignoreCase = true) ||
                j.notes.contains(q, ignoreCase = true) ||
                (j.customModeName?.contains(q, ignoreCase = true) == true)
            matchesMode && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aggregateStatistics: StateFlow<AggregateStatistics> = combine(
        completedJourneys,
        repository.allSegments
    ) { journeys, segments ->
        journeys to segments
    }.map { (journeys, segments) ->
        if (journeys.isEmpty()) {
            AggregateStatistics()
        } else {
            // Fetch completed journey samples only when the completed journey/segment
            // set changes, not on every GPS sample while a live journey is recording.
            val samples = repository.getSamplesForCompletedJourneys()
            val totalDist = journeys.sumOf { it.totalDistanceMeters }
            val totalDur = journeys.sumOf { it.totalDurationMs }
            val totalMoving = journeys.sumOf { it.movingTimeMs }
            val totalStopped = journeys.sumOf { it.stoppedTimeMs }
            val totalManualPaused = journeys.sumOf { it.manualPausedTimeMs }
            val avgMoving = DistanceCalculator.calculateAverageSpeedKmh(totalDist, totalMoving)
            val avgTotal = DistanceCalculator.calculateAverageSpeedKmh(totalDist, totalDur)
            val maxSpd = journeys.maxOf { it.maxSpeedKmh }
            val cals = journeys.sumOf { it.estimatedCaloriesKcal }
            val modeMetrics = JourneyModeStatistics.calculate(journeys, segments, samples)
            AggregateStatistics(
                journeyCount = journeys.size,
                totalDistanceMeters = totalDist,
                totalDurationMs = totalDur,
                totalMovingTimeMs = totalMoving,
                totalStoppedTimeMs = totalStopped,
                totalManualPausedTimeMs = totalManualPaused,
                averageSpeedMovingKmh = avgMoving,
                averageSpeedTotalKmh = avgTotal,
                fastestMaxSpeedKmh = maxSpd,
                totalCaloriesKcal = cals,
                countByMode = modeMetrics.countByMode,
                distanceByMode = modeMetrics.distanceByMode
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AggregateStatistics())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterMode(mode: TransportMode?) {
        _filterMode.value = mode
    }

    fun observeJourney(journeyId: Long): Flow<JourneyEntity?> = repository.observeJourney(journeyId)

    fun observeSamples(journeyId: Long): Flow<List<LocationSampleEntity>> =
        repository.observeSamples(journeyId)

    fun observeSegments(journeyId: Long): Flow<List<JourneySegmentEntity>> =
        repository.observeSegments(journeyId)

    fun renameJourney(journeyId: Long, newName: String) {
        viewModelScope.launch { repository.renameJourney(journeyId, newName) }
    }

    fun updateNotes(journeyId: Long, notes: String) {
        viewModelScope.launch { repository.updateNotes(journeyId, notes) }
    }

    fun deleteJourney(journeyId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteJourney(journeyId)
            onDeleted()
        }
    }

    suspend fun getJourneyDetails(journeyId: Long): JourneyDetails? =
        repository.getJourneyDetails(journeyId)

    fun exportGpxToUri(journeyId: Long, uri: Uri, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val details = repository.getJourneyDetails(journeyId)
                        ?: error("Journey not found")
                    val gpx = exportManager.buildGpxString(details)
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(gpx.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open destination file")
                    Unit
                }
            }
            onResult(result)
        }
    }

    fun exportCsvToUri(journeyId: Long, uri: Uri, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val details = repository.getJourneyDetails(journeyId)
                        ?: error("Journey not found")
                    val csv = exportManager.buildCsvString(details)
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open destination file")
                    Unit
                }
            }
            onResult(result)
        }
    }

    fun exportPdfToUri(
        journeyId: Long,
        uri: Uri,
        language: AppLanguage,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val details = repository.getJourneyDetails(journeyId)
                        ?: error("Journey not found")
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        exportManager.writePdfReport(details, out, language)
                    } ?: error("Cannot open destination file")
                    Unit
                }
            }
            onResult(result)
        }
    }

    fun shareJourneyImage(journeyId: Long, language: AppLanguage, onError: (Throwable) -> Unit) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val details = repository.getJourneyDetails(journeyId)
                        ?: error("Journey not found")
                    val uri = exportManager.saveShareImageAndGetUri(details, language)
                    details.journey.name to uri
                }
            }.onSuccess { (title, uri) ->
                exportManager.launchShareImageIntent(uri, title)
            }.onFailure(onError)
        }
    }

    fun shareJourneySummaryText(journeyId: Long, language: AppLanguage) {
        viewModelScope.launch {
            val details = repository.getJourneyDetails(journeyId) ?: return@launch
            val text = exportManager.createShareText(details.journey, language)
            exportManager.launchShareTextIntent(text, details.journey.name)
        }
    }
}
