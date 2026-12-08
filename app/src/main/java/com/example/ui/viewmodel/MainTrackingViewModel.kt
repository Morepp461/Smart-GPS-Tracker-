package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartGpsApp
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.GpsProfile
import com.example.model.TransportMode
import com.example.model.TtsLanguage
import com.example.model.UserPreferences
import com.example.gpx.GpxPoint
import com.example.speech.TtsEngineStatus
import com.example.tracking.ActiveTrackingState
import com.example.tracking.InterruptedSessionInfo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainTrackingViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SmartGpsApp
    private val coordinator = app.trackingCoordinator
    private val settings = app.settingsRepository
    private val tts = app.ttsManager
    private val repository = app.journeyRepository

    val preferences: StateFlow<UserPreferences> = settings.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val trackingState: StateFlow<ActiveTrackingState> = coordinator.state

    val interruptedSession: StateFlow<InterruptedSessionInfo?> = coordinator.interruptedSession

    val ttsEngineStatus: StateFlow<TtsEngineStatus> = tts.engineStatus

    init {
        viewModelScope.launch {
            coordinator.checkForInterruptedSession()
        }
    }

    fun setRouteToFollow(routeId: Long, thresholdMeters: Double = 60.0) {
        viewModelScope.launch {
            val details = app.gpxLibraryRepository.details(routeId) ?: return@launch
            val segments = details.points.filter { it.pointType != "WAYPOINT" }.groupBy { it.segmentIndex }.toSortedMap().values.map { points ->
                points.map { point ->
                    GpxPoint(point.latitude, point.longitude, point.elevationMeters, point.timestampMs, point.name, point.description)
                }
            }
            coordinator.setRouteToFollow(details.route.name, segments, thresholdMeters)
        }
    }

    fun clearRouteToFollow() = coordinator.clearRouteToFollow()

    fun startJourney(title: String, mode: TransportMode, customModeName: String?) {
        coordinator.startNewJourney(title, mode, customModeName)
    }

    fun pauseManual() = coordinator.pauseManual()

    fun resumeTracking() = coordinator.resumeTracking()

    fun switchTransportMode(mode: TransportMode, customModeName: String?) =
        coordinator.switchTransportMode(mode, customModeName)

    fun stopAndSaveJourney(onFinished: ((Long?) -> Unit)? = null) =
        coordinator.stopAndSaveJourney(onFinished)

    fun recoverInterrupted() = coordinator.recoverInterruptedSession()

    fun finishInterrupted() = coordinator.finishInterruptedSession()

    fun discardInterrupted() = coordinator.discardInterruptedSession()

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settings.setLanguage(language) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setGpsProfile(profile: GpsProfile) {
        viewModelScope.launch { settings.setGpsProfile(profile) }
    }

    fun setAutoPauseEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setAutoPauseEnabled(enabled) }
    }

    fun setAutoResumeEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setAutoResumeEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setNotificationsEnabled(enabled) }
    }

    fun setTtsEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.setTtsEnabled(enabled) }
    }

    fun setTtsLanguage(language: TtsLanguage) {
        viewModelScope.launch {
            settings.setTtsLanguage(language)
            tts.applyLanguage(language)
        }
    }

    fun setTtsSpeakDuration(enabled: Boolean) {
        viewModelScope.launch { settings.setTtsSpeakDuration(enabled) }
    }

    fun setTtsSpeakDistance(enabled: Boolean) {
        viewModelScope.launch { settings.setTtsSpeakDistance(enabled) }
    }

    fun setTtsSpeakCurrentSpeed(enabled: Boolean) {
        viewModelScope.launch { settings.setTtsSpeakCurrentSpeed(enabled) }
    }

    fun setTtsSpeakAverageSpeed(enabled: Boolean) {
        viewModelScope.launch { settings.setTtsSpeakAverageSpeed(enabled) }
    }

    fun setTtsSpeakOnPause(enabled: Boolean) {
        viewModelScope.launch { settings.setTtsSpeakOnPause(enabled) }
    }

    fun testTtsVoice(language: TtsLanguage): Boolean = tts.testVoice(language)

    fun deleteAllData() {
        viewModelScope.launch { repository.deleteAllData() }
    }

    fun hasLocationPermission(): Boolean = coordinator.locationTracker.hasLocationPermission()

    fun isLocationEnabled(): Boolean = coordinator.locationTracker.isLocationEnabled()
}
