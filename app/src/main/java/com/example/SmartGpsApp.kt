package com.example

import android.app.Application
import com.example.database.JourneyRepository
import com.example.database.SmartGpsDatabase
import com.example.export.ExportManager
import com.example.gpx.GpxLibraryRepository
import com.example.wearable.BleHeartRateMonitor
import com.example.wearable.HealthConnectAdapter
import com.example.notification.TrackingNotificationManager
import com.example.settings.SettingsRepository
import com.example.speech.JourneyTtsManager
import com.example.tracking.TrackingCoordinator
import org.osmdroid.config.Configuration
import java.io.File

class SmartGpsApp : Application() {

    lateinit var database: SmartGpsDatabase
        private set
    lateinit var journeyRepository: JourneyRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var notificationManager: TrackingNotificationManager
        private set
    lateinit var ttsManager: JourneyTtsManager
        private set
    lateinit var trackingCoordinator: TrackingCoordinator
        private set
    lateinit var exportManager: ExportManager
        private set
    lateinit var gpxLibraryRepository: GpxLibraryRepository
        private set
    lateinit var wearableMonitor: BleHeartRateMonitor
        private set
    lateinit var healthConnectAdapter: HealthConnectAdapter
        private set

    override fun onCreate() {
        super.onCreate()
        configureOsmdroid()

        database = SmartGpsDatabase.getInstance(this)
        journeyRepository = JourneyRepository(
            database.journeyDao(),
            database.locationSampleDao(),
            database.journeySegmentDao(),
            database.environmentalSampleDao(),
            database.wearableSampleDao()
        )
        settingsRepository = SettingsRepository(this)
        notificationManager = TrackingNotificationManager(this)
        notificationManager.ensureChannels()
        ttsManager = JourneyTtsManager(this)
        wearableMonitor = BleHeartRateMonitor(this)
        healthConnectAdapter = HealthConnectAdapter(this)
        trackingCoordinator = TrackingCoordinator(
            appContext = this,
            repository = journeyRepository,
            settingsRepository = settingsRepository,
            notificationManager = notificationManager,
            ttsManager = ttsManager,
            wearableMonitor = wearableMonitor
        )
        exportManager = ExportManager(this)
        gpxLibraryRepository = GpxLibraryRepository(this, database)
    }

    private fun configureOsmdroid() {
        runCatching {
            val osmConfig = Configuration.getInstance()
            osmConfig.userAgentValue = "$packageName/1.0 (SmartGpsTracker by Morepp)"
            val basePath = File(cacheDir, "osmdroid").apply { mkdirs() }
            osmConfig.osmdroidBasePath = basePath
            osmConfig.osmdroidTileCache = File(basePath, "tiles").apply { mkdirs() }
        }
    }
}
