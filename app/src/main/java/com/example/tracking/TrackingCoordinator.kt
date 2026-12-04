package com.example.tracking

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.R
import com.example.database.JourneyEntity
import com.example.database.JourneyRepository
import com.example.database.LocationSampleEntity
import com.example.database.recordedRouteSamples
import com.example.database.hasRouteGapBefore
import com.example.distance.DistanceCalculator
import com.example.location.FusedLocationTracker
import com.example.location.LocationValidator
import com.example.location.RawGpsFix
import com.example.model.GpsStatus
import com.example.model.JourneyStatus
import com.example.model.NotificationInterval
import com.example.model.TransportMode
import com.example.model.ValidationRejectionReason
import com.example.model.UserPreferences
import com.example.notification.TrackingNotificationManager
import com.example.settings.SettingsRepository
import com.example.speech.JourneyTtsManager
import com.example.timer.JourneyTimer
import com.example.util.Formatters
import com.example.util.LocaleHelper
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal fun notificationIntervalBucket(
    totalDurationMs: Long,
    interval: NotificationInterval
): Long {
    if (totalDurationMs <= 0L) return 0L
    return totalDurationMs / (interval.minutes * 60_000L)
}

class TrackingCoordinator(
    private val appContext: Context,
    private val repository: JourneyRepository,
    private val settingsRepository: SettingsRepository,
    private val notificationManager: TrackingNotificationManager,
    private val ttsManager: JourneyTtsManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    val locationTracker = FusedLocationTracker(appContext)
    private val locationValidator = LocationValidator()
    private val timer = JourneyTimer()
    private val autoPauseController = AutoPauseController()

    private var currentPreferences = UserPreferences()
    private var lastRawFix: RawGpsFix? = null
    private var startLat: Double? = null
    private var startLon: Double? = null
    private var lastValidLat: Double? = null
    private var lastValidLon: Double? = null
    private var startTimestampMs: Long = 0L
    private var gpsAcquisitionStartedAtMs: Long = 0L
    private var lastPersistedSeconds: Long = 0L
    private var lastMinuteBucket: Long = 0L
    private var lastNotificationBucket: Long = 0L
    private var customName: String = ""
    private var breakNextRouteSegment: Boolean = false
    private var lastRecordedRouteTimestampMs: Long? = null
    private var lastLocationRetryAtMs: Long = 0L

    private val _state = MutableStateFlow(ActiveTrackingState())
    val state: StateFlow<ActiveTrackingState> = _state.asStateFlow()

    private val _interruptedSession = MutableStateFlow<InterruptedSessionInfo?>(null)
    val interruptedSession: StateFlow<InterruptedSessionInfo?> = _interruptedSession.asStateFlow()

    init {
        scope.launch {
            settingsRepository.preferencesFlow.collect { prefs ->
                val previous = currentPreferences
                currentPreferences = prefs
                if (_state.value.isActive && previous.gpsProfile != prefs.gpsProfile) {
                    notifyServiceProfileUpdated()
                }
                if (_state.value.isActive && previous.notificationInterval != prefs.notificationInterval) {
                    lastNotificationBucket = notificationIntervalBucket(
                        _state.value.totalDurationMs,
                        prefs.notificationInterval
                    )
                    updateNotificationNow()
                }
            }
        }
    }

    suspend fun checkForInterruptedSession() {
        if (_state.value.isActive) return
        val unfinished = repository.getLatestUnfinishedJourney()
        if (unfinished == null) {
            WidgetUpdater.refreshWidgets(appContext, ActiveTrackingState())
            return
        }
        val journeyDetails = repository.getJourneyDetails(unfinished.id)
        val validSamples = journeyDetails?.recordedRouteSamples().orEmpty()
        if (unfinished.status != JourneyStatus.INTERRUPTED) {
            repository.markActiveJourneysInterrupted()
        }
        val refreshed = repository.getJourneyDetails(unfinished.id)?.journey ?: unfinished
        _state.value = ActiveTrackingState(
            isLocationEnabled = locationTracker.isLocationEnabled(),
            hasLocationPermission = locationTracker.hasLocationPermission()
        )
        _interruptedSession.value = InterruptedSessionInfo(
            journey = refreshed,
            validSamplesCount = validSamples.size
        )
        WidgetUpdater.refreshWidgets(appContext, _state.value)
    }

    fun startNewJourney(
        nameInput: String,
        mode: TransportMode,
        customModeName: String?
    ) {
        scope.launch {
            mutex.withLock {
                if (_state.value.isActive || _interruptedSession.value != null) return@withLock
                // A process can be relaunched before the initial recovery check finishes.
                // Never create a second journey while an unfinished record still exists.
                if (repository.getLatestUnfinishedJourney() != null) {
                    checkForInterruptedSession()
                    return@withLock
                }
                // Do not create a journey that cannot produce a reliable GPS route.
                val hasPreciseLocation = locationTracker.hasLocationPermission()
                val gpsEnabled = locationTracker.isLocationEnabled()
                if (!hasPreciseLocation || !gpsEnabled) {
                    _state.value = ActiveTrackingState(
                        isLocationEnabled = gpsEnabled,
                        hasLocationPermission = hasPreciseLocation,
                        errorMessageResId = when {
                            !hasPreciseLocation -> R.string.gps_permission_needed
                            else -> R.string.gps_disabled_error
                        }
                    )
                    return@withLock
                }
                notificationManager.cancelRecoveryNotification()
                _interruptedSession.value = null

                currentPreferences = settingsRepository.preferencesFlow.first()
                val nowMs = System.currentTimeMillis()
                val resCtx = LocaleHelper.localizedContext(appContext, currentPreferences.language)
                val resolvedTitle = nameInput.trim().ifEmpty {
                    val modeLabel = if (mode == TransportMode.OTHER && !customModeName.isNullOrBlank()) {
                        customModeName.trim()
                    } else {
                        resCtx.getString(mode.labelResId)
                    }
                    "$modeLabel • ${Formatters.formatDateTime(nowMs, LocaleHelper.resolveLocale(currentPreferences.language))}"
                }

                val journeyId = repository.createJourney(
                    name = resolvedTitle,
                    mode = mode,
                    customModeName = customModeName?.trim()?.takeIf { it.isNotEmpty() },
                    startTimestampMs = nowMs
                )
                settingsRepository.setActiveJourneyId(journeyId)

                resetInternalSession(
                    journeyId = journeyId,
                    journeyName = resolvedTitle,
                    mode = mode,
                    customModeName = customModeName?.trim()?.takeIf { it.isNotEmpty() },
                    startTimeMs = nowMs
                )
                timer.startNew()
                locationTracker.setMovingState(false)
                try {
                    startForegroundTrackingService()
                } catch (_: Exception) {
                    locationTracker.stopUpdates()
                    stopForegroundTrackingService()
                    timer.stop()
                    repository.deleteJourney(journeyId)
                    settingsRepository.setActiveJourneyId(null)
                    notificationManager.cancelTrackingNotification()
                    _state.value = ActiveTrackingState(
                        isLocationEnabled = locationTracker.isLocationEnabled(),
                        hasLocationPermission = locationTracker.hasLocationPermission(),
                        errorMessageResId = R.string.tracking_start_failed
                    )
                    WidgetUpdater.refreshWidgets(appContext, _state.value)
                }
            }
        }
    }

    fun recoverInterruptedSession() {
        val info = _interruptedSession.value ?: return
        scope.launch {
            mutex.withLock {
                if (_state.value.isActive) return@withLock
                val hasPreciseLocation = locationTracker.hasLocationPermission()
                val gpsEnabled = locationTracker.isLocationEnabled()
                if (!hasPreciseLocation || !gpsEnabled) {
                    _state.value = ActiveTrackingState(
                        isLocationEnabled = gpsEnabled,
                        hasLocationPermission = hasPreciseLocation,
                        errorMessageResId = if (!hasPreciseLocation) {
                            R.string.gps_permission_needed
                        } else {
                            R.string.gps_disabled_error
                        }
                    )
                    WidgetUpdater.refreshWidgets(appContext, _state.value)
                    return@withLock
                }
                notificationManager.cancelRecoveryNotification()
                _interruptedSession.value = null
                currentPreferences = settingsRepository.preferencesFlow.first()

                val journey = info.journey
                val journeyDetails = repository.getJourneyDetails(journey.id)
                val allSamples = journeyDetails?.samples.orEmpty()
                val validSamples = journeyDetails?.recordedRouteSamples().orEmpty()
                val activeSegments = journeyDetails?.segments.orEmpty()
                val routePoints = validSamples.mapIndexed { index, sample ->
                    val previous = validSamples.getOrNull(index - 1)
                    RoutePoint(
                        latitude = sample.latitude,
                        longitude = sample.longitude,
                        timestampMs = sample.timestampMs,
                        altitudeMeters = sample.altitudeMeters,
                        speedKmh = sample.speedMps?.let { mps -> mps * 3.6 },
                        accuracyMeters = sample.horizontalAccuracyMeters,
                        isGapBefore = journeyDetails?.hasRouteGapBefore(sample, previous) == true
                    )
                }

                // Do not measure the interval while the app/device was interrupted.
                // The first post-recovery fix becomes a new zero-distance anchor.
                locationValidator.reset()
                autoPauseController.reset()
                val lastValid = validSamples.lastOrNull()
                lastRecordedRouteTimestampMs = lastValid?.timestampMs
                breakNextRouteSegment = true

                startLat = journey.startLatitude ?: validSamples.firstOrNull()?.latitude
                startLon = journey.startLongitude ?: validSamples.firstOrNull()?.longitude
                lastValidLat = lastValid?.latitude ?: journey.endLatitude
                lastValidLon = lastValid?.longitude ?: journey.endLongitude
                startTimestampMs = journey.startTimestampMs
                gpsAcquisitionStartedAtMs = System.currentTimeMillis()
                lastRawFix = null
                lastPersistedSeconds = journey.totalDurationMs / 1000L
                lastMinuteBucket = journey.totalDurationMs / 60_000L
                lastNotificationBucket = notificationIntervalBucket(journey.totalDurationMs, currentPreferences.notificationInterval)
                customName = journey.name

                val latestMode = activeSegments.lastOrNull()?.transportMode ?: journey.transportMode
                val latestCustomMode = activeSegments.lastOrNull()?.customModeName ?: journey.customModeName

                val recoveredStatus = JourneyStatus.TRACKING
                timer.restore(
                    restoredStatus = recoveredStatus,
                    movingMs = journey.movingTimeMs,
                    stoppedMs = journey.stoppedTimeMs,
                    manualPausedMs = journey.manualPausedTimeMs,
                    autoPausedMs = journey.autoPausedTimeMs
                )
                locationTracker.setMovingState(false)
                repository.updateJourney(journey.copy(status = recoveredStatus))
                repository.switchSegment(
                    journeyId = journey.id,
                    segmentType = "ACTIVE",
                    mode = latestMode,
                    customModeName = latestCustomMode,
                    timestampMs = System.currentTimeMillis()
                )
                settingsRepository.setActiveJourneyId(journey.id)

                _state.value = ActiveTrackingState(
                    isActive = true,
                    journeyId = journey.id,
                    journeyName = journey.name,
                    status = recoveredStatus,
                    currentMode = latestMode,
                    customModeName = latestCustomMode,
                    gpsStatus = if (locationTracker.isLocationEnabled()) GpsStatus.ACQUIRING else GpsStatus.UNAVAILABLE,
                    totalDurationMs = journey.totalDurationMs,
                    movingTimeMs = journey.movingTimeMs,
                    stoppedTimeMs = journey.stoppedTimeMs,
                    manualPausedTimeMs = journey.manualPausedTimeMs,
                    autoPausedTimeMs = journey.autoPausedTimeMs,
                    totalDistanceMeters = journey.totalDistanceMeters,
                    currentSpeedKmh = null,
                    averageSpeedMovingKmh = journey.averageSpeedMovingKmh,
                    averageSpeedTotalKmh = journey.averageSpeedTotalKmh,
                    maxSpeedKmh = journey.maxSpeedKmh,
                    currentAltitudeMeters = lastValid?.altitudeMeters,
                    estimatedCaloriesKcal = journey.estimatedCaloriesKcal,
                    validSampleCount = validSamples.size,
                    rejectedSampleCount = allSamples.count { !it.isValid },
                    routePoints = routePoints,
                    lastFixLatitude = lastValidLat,
                    lastFixLongitude = lastValidLon,
                    isLocationEnabled = locationTracker.isLocationEnabled(),
                    hasLocationPermission = locationTracker.hasLocationPermission()
                )
                WidgetUpdater.refreshWidgets(appContext, _state.value)
                try {
                    startForegroundTrackingService()
                } catch (_: Exception) {
                    val failedAt = System.currentTimeMillis()
                    locationTracker.stopUpdates()
                    stopForegroundTrackingService()
                    timer.stop()
                    repository.closeOpenSegments(journey.id, failedAt)
                    repository.updateJourney(journey.copy(status = JourneyStatus.INTERRUPTED))
                    settingsRepository.setActiveJourneyId(null)
                    _state.value = ActiveTrackingState(
                        isLocationEnabled = locationTracker.isLocationEnabled(),
                        hasLocationPermission = locationTracker.hasLocationPermission(),
                        errorMessageResId = R.string.tracking_start_failed
                    )
                    _interruptedSession.value = InterruptedSessionInfo(
                        journey = journey.copy(status = JourneyStatus.INTERRUPTED),
                        validSamplesCount = validSamples.size
                    )
                    notificationManager.showRecoveryNotification(currentPreferences.language)
                    WidgetUpdater.refreshWidgets(appContext, _state.value)
                }
            }
        }
    }

    fun finishInterruptedSession() {
        val info = _interruptedSession.value ?: return
        scope.launch {
            mutex.withLock {
                notificationManager.cancelRecoveryNotification()
                _interruptedSession.value = null
                val journey = info.journey
                val journeyDetails = repository.getJourneyDetails(journey.id)
                val routeSamples = journeyDetails?.recordedRouteSamples().orEmpty()
                val elevation = DistanceCalculator.computeElevationStats(routeSamples)
                val endTs = journey.lastUpdatedAtMs.coerceAtLeast(journey.startTimestampMs)
                repository.closeOpenSegments(journey.id, endTs)
                repository.updateJourney(
                    journey.copy(
                        status = JourneyStatus.COMPLETED,
                        endTimestampMs = endTs,
                        minElevationMeters = elevation?.minMeters,
                        maxElevationMeters = elevation?.maxMeters,
                        elevationGainMeters = elevation?.gainMeters
                    )
                )
                settingsRepository.setActiveJourneyId(null)
                WidgetUpdater.refreshWidgets(appContext, ActiveTrackingState())
            }
        }
    }

    fun discardInterruptedSession() {
        val info = _interruptedSession.value ?: return
        scope.launch {
            mutex.withLock {
                notificationManager.cancelRecoveryNotification()
                _interruptedSession.value = null
                repository.deleteJourney(info.journey.id)
                settingsRepository.setActiveJourneyId(null)
                WidgetUpdater.refreshWidgets(appContext, ActiveTrackingState())
            }
        }
    }

    fun pauseManual() {
        scope.launch {
            mutex.withLock {
                val cur = _state.value
                if (!cur.isActive || cur.status == JourneyStatus.PAUSED_MANUAL) return@withLock
                val nowMs = System.currentTimeMillis()
                timer.pauseManual()
                autoPauseController.reset()
                locationTracker.setMovingState(false)
                cur.journeyId?.let { id ->
                    repository.switchSegment(id, "PAUSED_MANUAL", cur.currentMode, cur.customModeName, nowMs)
                }
                publishTimerSnapshot(currentSpeedOverride = 0.0)
                persistCurrentJourney(JourneyStatus.PAUSED_MANUAL, null)
                updateNotificationNow()
                WidgetUpdater.refreshWidgets(appContext, _state.value)
            }
        }
    }

    fun resumeTracking() {
        scope.launch {
            mutex.withLock {
                val cur = _state.value
                if (!cur.isActive || cur.status == JourneyStatus.TRACKING) return@withLock
                val hasPreciseLocation = locationTracker.hasLocationPermission()
                val gpsEnabled = locationTracker.isLocationEnabled()
                if (!hasPreciseLocation || !gpsEnabled) {
                    _state.value = cur.copy(
                        isLocationEnabled = gpsEnabled,
                        hasLocationPermission = hasPreciseLocation,
                        currentSpeedKmh = null,
                        errorMessageResId = if (!hasPreciseLocation) {
                            R.string.gps_permission_needed
                        } else {
                            R.string.gps_disabled_error
                        }
                    )
                    updateNotificationNow()
                    return@withLock
                }
                val nowMs = System.currentTimeMillis()
                gpsAcquisitionStartedAtMs = nowMs
                timer.resume()
                autoPauseController.reset()
                locationTracker.setMovingState(false)
                // Re-anchor after any user-controlled pause so movement during the
                // paused interval can never be added to the resumed journey.
                locationValidator.reset()
                lastRawFix = null
                breakNextRouteSegment = true
                cur.journeyId?.let { id ->
                    repository.switchSegment(id, "ACTIVE", cur.currentMode, cur.customModeName, nowMs)
                }
                publishTimerSnapshot(currentSpeedOverride = null)
                persistCurrentJourney(JourneyStatus.TRACKING, null)
                updateNotificationNow()
                WidgetUpdater.refreshWidgets(appContext, _state.value)
            }
        }
    }

    fun switchTransportMode(newMode: TransportMode, customModeName: String? = null) {
        scope.launch {
            mutex.withLock {
                val cur = _state.value
                if (!cur.isActive) return@withLock
                val cleanCustom = if (newMode == TransportMode.OTHER) {
                    customModeName?.trim()?.takeIf { it.isNotEmpty() }
                } else null
                if (cur.currentMode == newMode && cur.customModeName == cleanCustom) return@withLock

                val nowMs = System.currentTimeMillis()
                val segmentType = when (cur.status) {
                    JourneyStatus.PAUSED_MANUAL -> "PAUSED_MANUAL"
                    JourneyStatus.PAUSED_AUTO -> "PAUSED_AUTO"
                    else -> "ACTIVE"
                }
                cur.journeyId?.let { id ->
                    repository.switchSegment(id, segmentType, newMode, cleanCustom, nowMs)
                }
                // A mode boundary changes plausibility limits and speed smoothing.
                // Re-anchor so no distance/speed sample is carried across modes.
                locationValidator.reset()
                autoPauseController.reset()
                lastRawFix = null
                gpsAcquisitionStartedAtMs = nowMs
                breakNextRouteSegment = true
                locationTracker.setMovingState(false)
                _state.value = cur.copy(
                    currentMode = newMode,
                    customModeName = cleanCustom,
                    currentSpeedKmh = if (cur.status == JourneyStatus.TRACKING) null else 0.0,
                    gpsStatus = if (
                        locationTracker.hasLocationPermission() && locationTracker.isLocationEnabled()
                    ) GpsStatus.ACQUIRING else GpsStatus.UNAVAILABLE
                )
                persistCurrentJourney(cur.status, null)
                WidgetUpdater.refreshWidgets(appContext, _state.value)
            }
        }
    }

    fun stopAndSaveJourney(onFinished: ((Long?) -> Unit)? = null) {
        scope.launch {
            var completedId: Long? = null
            mutex.withLock {
                val cur = _state.value
                if (!cur.isActive) return@withLock
                val finalSnap = timer.stop()
                val endMs = System.currentTimeMillis()
                val journeyId = cur.journeyId
                if (journeyId != null) {
                    repository.closeOpenSegments(journeyId, endMs)
                    val journeyDetails = repository.getJourneyDetails(journeyId)
                    val routeSamples = journeyDetails?.recordedRouteSamples().orEmpty()
                    val elevation = DistanceCalculator.computeElevationStats(routeSamples)
                    val avgMoving = DistanceCalculator.calculateAverageSpeedKmh(
                        cur.totalDistanceMeters,
                        finalSnap.movingTimeMs
                    )
                    val avgTotal = DistanceCalculator.calculateAverageSpeedKmh(
                        cur.totalDistanceMeters,
                        finalSnap.totalDurationMs
                    )
                    val calories = DistanceCalculator.estimateCaloriesBySegments(
                        segments = repository.getSegments(journeyId),
                        movingTimeMs = finalSnap.movingTimeMs,
                        distanceMeters = cur.totalDistanceMeters,
                        asOfTimestampMs = endMs
                    )
                    val existing = repository.getJourneyDetails(journeyId)?.journey
                    if (existing != null) {
                        repository.updateJourney(
                            existing.copy(
                                endTimestampMs = endMs,
                                status = JourneyStatus.COMPLETED,
                                totalDistanceMeters = cur.totalDistanceMeters,
                                totalDurationMs = finalSnap.totalDurationMs,
                                movingTimeMs = finalSnap.movingTimeMs,
                                stoppedTimeMs = finalSnap.stoppedTimeMs,
                                manualPausedTimeMs = finalSnap.manualPausedTimeMs,
                                autoPausedTimeMs = finalSnap.autoPausedTimeMs,
                                averageSpeedMovingKmh = avgMoving,
                                averageSpeedTotalKmh = avgTotal,
                                maxSpeedKmh = cur.maxSpeedKmh,
                                minElevationMeters = elevation?.minMeters,
                                maxElevationMeters = elevation?.maxMeters,
                                elevationGainMeters = elevation?.gainMeters,
                                estimatedCaloriesKcal = calories,
                                startLatitude = startLat,
                                startLongitude = startLon,
                                endLatitude = lastValidLat,
                                endLongitude = lastValidLon
                            )
                        )
                    }
                    completedId = journeyId
                }
                settingsRepository.setActiveJourneyId(null)
                stopForegroundTrackingService()
                _state.value = ActiveTrackingState()
                WidgetUpdater.refreshWidgets(appContext, _state.value)
            }
            onFinished?.invoke(completedId)
        }
    }

    internal suspend fun onRawLocationReceived(fix: RawGpsFix) {
        mutex.withLock {
            val cur = _state.value
            if (!cur.isActive) return@withLock
            val journeyId = cur.journeyId ?: return@withLock
            lastRawFix = fix

            val gpsStatus = locationValidator.evaluateGpsStatus(
                isLocationEnabled = locationTracker.isLocationEnabled(),
                hasPermission = locationTracker.hasLocationPermission(),
                lastFix = fix,
                nowMs = System.currentTimeMillis()
            )

            // When manually paused, do not record movement distance or auto-resume
            if (cur.status == JourneyStatus.PAUSED_MANUAL) {
                _state.value = cur.copy(
                    gpsStatus = gpsStatus,
                    currentSpeedKmh = 0.0,
                    isLocationEnabled = locationTracker.isLocationEnabled(),
                    hasLocationPermission = locationTracker.hasLocationPermission()
                )
                return@withLock
            }

            val validation = locationValidator.validate(
                fix = fix,
                mode = cur.currentMode,
                profile = currentPreferences.gpsProfile
            )
            val stationaryEvidence = validation.isValid ||
                validation.rejectionReason == ValidationRejectionReason.STATIONARY_NOISE_DRIFT
            val autoAction = if (stationaryEvidence) {
                autoPauseController.onSampleEvaluated(
                    currentStatus = cur.status,
                    isMovingSample = validation.isMovingSample,
                    sampleTimestampMs = fix.timestampMs,
                    autoPauseEnabled = currentPreferences.autoPauseEnabled,
                    autoResumeEnabled = currentPreferences.autoResumeEnabled
                )
            } else {
                // Poor-accuracy, duplicate, timestamp, and jump rejects are not
                // evidence of being stationary or moving. Break the hysteresis run.
                autoPauseController.reset()
                AutoPauseAction.NONE
            }

            val sampleEntity = LocationSampleEntity(
                journeyId = journeyId,
                latitude = fix.latitude,
                longitude = fix.longitude,
                timestampMs = fix.timestampMs,
                horizontalAccuracyMeters = fix.horizontalAccuracyMeters,
                altitudeMeters = fix.altitudeMeters,
                verticalAccuracyMeters = fix.verticalAccuracyMeters,
                speedMps = validation.validatedSpeedKmh?.div(3.6)?.toFloat() ?: fix.speedMps,
                bearingDeg = fix.bearingDeg,
                isValid = validation.isValid,
                rejectionReason = validation.rejectionReason?.name
            )

            var updatedStatus = cur.status
            when (autoAction) {
                AutoPauseAction.TRIGGER_AUTO_PAUSE -> {
                    timer.pauseAuto()
                    updatedStatus = JourneyStatus.PAUSED_AUTO
                    repository.switchSegment(journeyId, "PAUSED_AUTO", cur.currentMode, cur.customModeName, fix.timestampMs)
                    // The next fix must not measure distance accumulated while auto-paused.
                    locationValidator.reset()
                    breakNextRouteSegment = true
                }
                AutoPauseAction.TRIGGER_AUTO_RESUME -> {
                    timer.resume()
                    updatedStatus = JourneyStatus.TRACKING
                    repository.switchSegment(journeyId, "ACTIVE", cur.currentMode, cur.customModeName, fix.timestampMs)
                    // The validator was reset when auto-pause began. Keep the
                    // distance between confirmed post-pause movement fixes.
                    breakNextRouteSegment = true
                }
                AutoPauseAction.NONE -> Unit
            }

            if (updatedStatus == JourneyStatus.TRACKING && stationaryEvidence) {
                timer.setMoving(validation.isMovingSample)
                locationTracker.setMovingState(validation.isMovingSample)
            } else if (updatedStatus == JourneyStatus.PAUSED_AUTO) {
                locationTracker.setMovingState(false)
            }

            // Store accepted samples only when they belong to the recorded route.
            // Invalid samples remain available for diagnostics, but valid samples
            // during an auto-paused interval are not treated as journey movement.
            val recordRouteFix = validation.isValid &&
                (cur.status == JourneyStatus.TRACKING || updatedStatus == JourneyStatus.TRACKING)
            if (!validation.isValid || recordRouteFix) {
                repository.insertSample(sampleEntity)
            }

            // Capture the break condition before advancing the previous route timestamp.
            // Otherwise the timestamp is always compared with itself and the gap is lost.
            val gapBeforeRouteFix = recordRouteFix && (
                breakNextRouteSegment ||
                    lastRecordedRouteTimestampMs?.let { fix.timestampMs - it > ROUTE_GAP_THRESHOLD_MS } == true
                )
            if (recordRouteFix) {
                breakNextRouteSegment = false
                lastRecordedRouteTimestampMs = fix.timestampMs
            }

            val newDistance = if (recordRouteFix && updatedStatus == JourneyStatus.TRACKING) {
                cur.totalDistanceMeters + validation.distanceAddedMeters
            } else {
                cur.totalDistanceMeters
            }
            val newRoutePoints = if (recordRouteFix) {
                if (startLat == null) {
                    startLat = fix.latitude
                    startLon = fix.longitude
                }
                lastValidLat = fix.latitude
                lastValidLon = fix.longitude
                cur.routePoints + RoutePoint(
                    latitude = fix.latitude,
                    longitude = fix.longitude,
                    timestampMs = fix.timestampMs,
                    altitudeMeters = fix.altitudeMeters,
                    speedKmh = validation.validatedSpeedKmh,
                    accuracyMeters = fix.horizontalAccuracyMeters,
                    isGapBefore = gapBeforeRouteFix
                )
            } else {
                cur.routePoints
            }

            val candidateSpeed = validation.validatedSpeedKmh
            val newMaxSpeed = if (
                recordRouteFix &&
                validation.isMovingSample &&
                candidateSpeed != null &&
                candidateSpeed <= cur.currentMode.maxRealisticSpeedKmh
            ) {
                maxOf(cur.maxSpeedKmh, candidateSpeed)
            } else {
                cur.maxSpeedKmh
            }

            val snap = timer.snapshot()
            val avgMoving = DistanceCalculator.calculateAverageSpeedKmh(newDistance, snap.movingTimeMs)
            val avgTotal = DistanceCalculator.calculateAverageSpeedKmh(newDistance, snap.totalDurationMs)
            val calories = DistanceCalculator.estimateCaloriesBySegments(
                segments = repository.getSegments(journeyId),
                movingTimeMs = snap.movingTimeMs,
                distanceMeters = newDistance,
                asOfTimestampMs = fix.timestampMs
            )

            _state.value = cur.copy(
                status = updatedStatus,
                gpsStatus = gpsStatus,
                totalDurationMs = snap.totalDurationMs,
                movingTimeMs = snap.movingTimeMs,
                stoppedTimeMs = snap.stoppedTimeMs,
                manualPausedTimeMs = snap.manualPausedTimeMs,
                autoPausedTimeMs = snap.autoPausedTimeMs,
                totalDistanceMeters = newDistance,
                currentSpeedKmh = if (updatedStatus == JourneyStatus.PAUSED_AUTO) 0.0 else candidateSpeed,
                averageSpeedMovingKmh = avgMoving,
                averageSpeedTotalKmh = avgTotal,
                maxSpeedKmh = newMaxSpeed,
                currentAltitudeMeters = fix.altitudeMeters ?: cur.currentAltitudeMeters,
                estimatedCaloriesKcal = calories,
                validSampleCount = cur.validSampleCount + if (recordRouteFix) 1 else 0,
                rejectedSampleCount = cur.rejectedSampleCount + if (!validation.isValid) 1 else 0,
                routePoints = newRoutePoints,
                lastFixLatitude = lastValidLat ?: fix.latitude,
                lastFixLongitude = lastValidLon ?: fix.longitude,
                isLocationEnabled = locationTracker.isLocationEnabled(),
                hasLocationPermission = locationTracker.hasLocationPermission(),
                errorMessageResId = when {
                    !locationTracker.hasLocationPermission() -> R.string.gps_permission_needed
                    !locationTracker.isLocationEnabled() -> R.string.gps_disabled_error
                    gpsStatus == GpsStatus.WEAK -> R.string.gps_weak_hint
                    else -> null
                }
            )

            if (autoAction != AutoPauseAction.NONE) {
                persistCurrentJourney(updatedStatus, null)
                updateNotificationNow()
                WidgetUpdater.refreshWidgets(appContext, _state.value)
            }
        }
    }

    internal suspend fun onOneSecondTick() {
        mutex.withLock {
            val cur = _state.value
            if (!cur.isActive) return@withLock

            val nowMs = System.currentTimeMillis()
            val locEnabled = locationTracker.isLocationEnabled()
            val hasPerm = locationTracker.hasLocationPermission()

            // Permission or provider readiness changes are route boundaries.
            // Split once on each observed transition so a short outage cannot be
            // mistaken for a continuous, accurately recorded route.
            val locationReadinessChanged =
                locEnabled != cur.isLocationEnabled || hasPerm != cur.hasLocationPermission
            if (locationReadinessChanged && cur.status == JourneyStatus.TRACKING) {
                cur.journeyId?.let { id ->
                    repository.switchSegment(
                        id,
                        "ACTIVE",
                        cur.currentMode,
                        cur.customModeName,
                        nowMs
                    )
                }
                locationValidator.reset()
                autoPauseController.reset()
                lastRawFix = null
                gpsAcquisitionStartedAtMs = nowMs
                breakNextRouteSegment = true
            }

            // A revoked precise-location permission can invalidate the active
            // Fused request. Stop the stale callback and retry after the user
            // grants permission again, without restarting the journey.
            if (!hasPerm && locationTracker.isUpdating()) {
                locationTracker.stopUpdates()
            } else if (
                hasPerm && locEnabled && !locationTracker.isUpdating() &&
                nowMs - lastLocationRetryAtMs >= LOCATION_RETRY_INTERVAL_MS
            ) {
                lastLocationRetryAtMs = nowMs
                notifyServiceProfileUpdated()
            }

            // Check idle auto-pause even if GPS stopped emitting fixes.
            var autoPausedOnTick = false
            if (cur.status == JourneyStatus.TRACKING) {
                val tickAuto = autoPauseController.onTick(
                    currentStatus = cur.status,
                    nowMs = nowMs,
                    autoPauseEnabled = currentPreferences.autoPauseEnabled
                )
                if (tickAuto == AutoPauseAction.TRIGGER_AUTO_PAUSE) {
                    timer.pauseAuto()
                    locationTracker.setMovingState(false)
                    locationValidator.reset()
                    breakNextRouteSegment = true
                    cur.journeyId?.let { id ->
                        repository.switchSegment(id, "PAUSED_AUTO", cur.currentMode, cur.customModeName, nowMs)
                    }
                    _state.value = _state.value.copy(status = JourneyStatus.PAUSED_AUTO, currentSpeedKmh = 0.0)
                    autoPausedOnTick = true
                }
            }

            // Read the latest state because the idle Auto Pause check above may
            // have changed TRACKING to PAUSED_AUTO during this same tick.
            val stateAfterPauseCheck = _state.value
            val fixAgeMs = lastRawFix?.let { nowMs - it.timestampMs } ?: Long.MAX_VALUE
            val freshSpeed = when {
                stateAfterPauseCheck.status == JourneyStatus.PAUSED_MANUAL ||
                    stateAfterPauseCheck.status == JourneyStatus.PAUSED_AUTO -> 0.0
                fixAgeMs > 12_000L && stateAfterPauseCheck.status == JourneyStatus.TRACKING -> {
                    timer.setMoving(false)
                    locationTracker.setMovingState(false)
                    null
                }
                else -> stateAfterPauseCheck.currentSpeedKmh
            }

            val evaluatedGpsStatus = locationValidator.evaluateGpsStatus(
                isLocationEnabled = locEnabled,
                hasPermission = hasPerm,
                lastFix = lastRawFix,
                nowMs = nowMs
            )
            val gpsStatus = if (
                evaluatedGpsStatus == GpsStatus.ACQUIRING &&
                nowMs - gpsAcquisitionStartedAtMs > GPS_ACQUISITION_TIMEOUT_MS
            ) {
                GpsStatus.UNAVAILABLE
            } else {
                evaluatedGpsStatus
            }

            publishTimerSnapshot(
                currentSpeedOverride = freshSpeed,
                gpsStatusOverride = gpsStatus,
                locationEnabled = locEnabled,
                hasPermission = hasPerm
            )

            if (autoPausedOnTick) {
                // Persist after the timer snapshot so the transition checkpoint
                // includes the final elapsed second.
                persistCurrentJourney(JourneyStatus.PAUSED_AUTO, null)
                updateNotificationNow()
                WidgetUpdater.refreshWidgets(appContext, _state.value)
            }

            val updated = _state.value
            val totalSeconds = updated.totalDurationMs / 1000L

            // Periodic checkpoint every 15 seconds for crash/reboot recovery
            if (totalSeconds - lastPersistedSeconds >= 15L) {
                lastPersistedSeconds = totalSeconds
                persistCurrentJourney(updated.status, null)
                WidgetUpdater.refreshWidgets(appContext, updated)
            }

            // The ongoing notification refresh interval is user-configurable.
            val notificationBucket = notificationIntervalBucket(
                updated.totalDurationMs,
                currentPreferences.notificationInterval
            )
            if (notificationBucket > lastNotificationBucket && notificationBucket >= 1L) {
                lastNotificationBucket = notificationBucket
                updateNotificationNow()
            }

            // TTS remains on its PRD-defined one-minute cadence, independently of notification refresh.
            val minuteBucket = updated.totalDurationMs / 60_000L
            if (minuteBucket > lastMinuteBucket && minuteBucket >= 1L) {
                lastMinuteBucket = minuteBucket
                ttsManager.announceMinuteUpdate(
                    preferences = currentPreferences,
                    status = updated.status,
                    totalDurationMs = updated.totalDurationMs,
                    distanceMeters = updated.totalDistanceMeters,
                    currentSpeedKmh = updated.currentSpeedKmh,
                    averageSpeedKmh = updated.averageSpeedMovingKmh.takeIf { updated.totalDistanceMeters > 0.0 && updated.movingTimeMs > 1_000L }
                )
                WidgetUpdater.refreshWidgets(appContext, updated)
            }
        }
    }

    internal suspend fun onProviderStateChanged(enabled: Boolean) {
        mutex.withLock {
            val cur = _state.value
            if (!cur.isActive) return@withLock

            if (enabled != cur.isLocationEnabled && cur.status == JourneyStatus.TRACKING) {
                val boundaryTimestampMs = System.currentTimeMillis()
                cur.journeyId?.let { id ->
                    // Split the active interval at provider changes so map/export
                    // and per-mode statistics never infer a route across GPS loss.
                    repository.switchSegment(
                        id,
                        "ACTIVE",
                        cur.currentMode,
                        cur.customModeName,
                        boundaryTimestampMs
                    )
                }
                locationValidator.reset()
                autoPauseController.reset()
                lastRawFix = null
                gpsAcquisitionStartedAtMs = boundaryTimestampMs
                breakNextRouteSegment = true
            }

            val hasPerm = locationTracker.hasLocationPermission()
            _state.value = cur.copy(
                isLocationEnabled = enabled,
                hasLocationPermission = hasPerm,
                gpsStatus = if (!enabled || !hasPerm) GpsStatus.UNAVAILABLE else GpsStatus.ACQUIRING,
                currentSpeedKmh = 0.0,
                errorMessageResId = when {
                    !hasPerm -> R.string.gps_permission_needed
                    !enabled -> R.string.gps_disabled_error
                    else -> null
                }
            )
        }
    }

    /**
     * Clears local journey data without leaving a running service, notification,
     * widget state, or persisted active-journey pointer behind.
     */
    suspend fun deleteAllDataSafely() {
        mutex.withLock {
            if (_state.value.isActive) {
                timer.stop()
            }
            locationTracker.stopUpdates()
            stopForegroundTrackingService()
            settingsRepository.setActiveJourneyId(null)
            notificationManager.cancelTrackingNotification()
            notificationManager.cancelRecoveryNotification()
            repository.deleteAllData()
            _state.value = ActiveTrackingState()
            _interruptedSession.value = null
            WidgetUpdater.refreshWidgets(appContext, _state.value)
        }
    }

    fun getPreferencesSnapshot(): UserPreferences = currentPreferences

    private fun resetInternalSession(
        journeyId: Long,
        journeyName: String,
        mode: TransportMode,
        customModeName: String?,
        startTimeMs: Long
    ) {
        locationValidator.reset()
        autoPauseController.reset()
        lastRawFix = null
        startLat = null
        startLon = null
        lastValidLat = null
        lastValidLon = null
        startTimestampMs = startTimeMs
        gpsAcquisitionStartedAtMs = startTimeMs
        lastPersistedSeconds = 0L
        lastMinuteBucket = 0L
        lastNotificationBucket = 0L
        customName = journeyName
        breakNextRouteSegment = false
        lastRecordedRouteTimestampMs = null
        lastLocationRetryAtMs = 0L

        val locEnabled = locationTracker.isLocationEnabled()
        val hasPerm = locationTracker.hasLocationPermission()

        _state.value = ActiveTrackingState(
            isActive = true,
            journeyId = journeyId,
            journeyName = journeyName,
            status = JourneyStatus.TRACKING,
            currentMode = mode,
            customModeName = customModeName,
            gpsStatus = if (locEnabled && hasPerm) GpsStatus.ACQUIRING else GpsStatus.UNAVAILABLE,
            isLocationEnabled = locEnabled,
            hasLocationPermission = hasPerm,
            errorMessageResId = when {
                !hasPerm -> R.string.gps_permission_needed
                !locEnabled -> R.string.gps_disabled_error
                else -> null
            }
        )
    }

    private suspend fun publishTimerSnapshot(
        currentSpeedOverride: Double? = _state.value.currentSpeedKmh,
        gpsStatusOverride: GpsStatus = _state.value.gpsStatus,
        locationEnabled: Boolean = _state.value.isLocationEnabled,
        hasPermission: Boolean = _state.value.hasLocationPermission
    ) {
        val cur = _state.value
        val snap = timer.snapshot()
        val avgMoving = DistanceCalculator.calculateAverageSpeedKmh(cur.totalDistanceMeters, snap.movingTimeMs)
        val avgTotal = DistanceCalculator.calculateAverageSpeedKmh(cur.totalDistanceMeters, snap.totalDurationMs)
        val calories = cur.journeyId?.let { journeyId ->
            DistanceCalculator.estimateCaloriesBySegments(
                segments = repository.getSegments(journeyId),
                movingTimeMs = snap.movingTimeMs,
                distanceMeters = cur.totalDistanceMeters,
                asOfTimestampMs = System.currentTimeMillis()
            )
        } ?: 0.0
        _state.value = cur.copy(
            status = snap.status,
            gpsStatus = gpsStatusOverride,
            totalDurationMs = snap.totalDurationMs,
            movingTimeMs = snap.movingTimeMs,
            stoppedTimeMs = snap.stoppedTimeMs,
            manualPausedTimeMs = snap.manualPausedTimeMs,
            autoPausedTimeMs = snap.autoPausedTimeMs,
            currentSpeedKmh = currentSpeedOverride,
            averageSpeedMovingKmh = avgMoving,
            averageSpeedTotalKmh = avgTotal,
            estimatedCaloriesKcal = calories,
            isLocationEnabled = locationEnabled,
            hasLocationPermission = hasPermission,
            errorMessageResId = when {
                !hasPermission -> R.string.gps_permission_needed
                !locationEnabled -> R.string.gps_disabled_error
                gpsStatusOverride == GpsStatus.WEAK -> R.string.gps_weak_hint
                else -> null
            }
        )
    }

    private suspend fun persistCurrentJourney(status: JourneyStatus, endTimestampMs: Long?) {
        val cur = _state.value
        val id = cur.journeyId ?: return
        val existing = repository.getJourneyDetails(id)?.journey ?: return
        repository.updateJourney(
            existing.copy(
                status = status,
                endTimestampMs = endTimestampMs,
                totalDistanceMeters = cur.totalDistanceMeters,
                totalDurationMs = cur.totalDurationMs,
                movingTimeMs = cur.movingTimeMs,
                stoppedTimeMs = cur.stoppedTimeMs,
                manualPausedTimeMs = cur.manualPausedTimeMs,
                autoPausedTimeMs = cur.autoPausedTimeMs,
                averageSpeedMovingKmh = cur.averageSpeedMovingKmh,
                averageSpeedTotalKmh = cur.averageSpeedTotalKmh,
                maxSpeedKmh = cur.maxSpeedKmh,
                estimatedCaloriesKcal = cur.estimatedCaloriesKcal,
                startLatitude = startLat,
                startLongitude = startLon,
                endLatitude = lastValidLat,
                endLongitude = lastValidLon
            )
        )
    }

    private fun updateNotificationNow() {
        val cur = _state.value
        notificationManager.updateTrackingNotification(
            language = currentPreferences.language,
            status = cur.status,
            totalDurationMs = cur.totalDurationMs,
            distanceMeters = cur.totalDistanceMeters,
            currentSpeedKmh = cur.currentSpeedKmh,
            averageSpeedKmh = cur.averageSpeedMovingKmh.takeIf { cur.totalDistanceMeters > 0.0 && cur.movingTimeMs > 1_000L }
        )
    }

    private fun startForegroundTrackingService() {
        val intent = Intent(appContext, TrackingService::class.java).apply {
            action = TrackingService.ACTION_START
        }
        ContextCompat.startForegroundService(appContext, intent)
    }

    private fun notifyServiceProfileUpdated() {
        val intent = Intent(appContext, TrackingService::class.java).apply {
            action = TrackingService.ACTION_REFRESH_GPS_PROFILE
        }
        runCatching { appContext.startService(intent) }
    }

    private fun stopForegroundTrackingService() {
        val intent = Intent(appContext, TrackingService::class.java)
        runCatching { appContext.stopService(intent) }
    }

    companion object {
        private const val ROUTE_GAP_THRESHOLD_MS = 30_000L
        private const val LOCATION_RETRY_INTERVAL_MS = 15_000L
        private const val GPS_ACQUISITION_TIMEOUT_MS = 30_000L
    }
}
