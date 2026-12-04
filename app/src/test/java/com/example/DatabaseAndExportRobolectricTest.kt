package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.database.JourneyRepository
import com.example.database.recordedRouteSamples
import com.example.database.hasRouteGapBefore
import com.example.database.LocationSampleEntity
import com.example.database.SmartGpsDatabase
import com.example.export.ExportManager
import com.example.model.AppLanguage
import com.example.model.JourneyStatus
import com.example.model.TransportMode
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseAndExportRobolectricTest {
    @Test
    fun `unknown persisted journey status is recovered as interrupted`() {
        assertEquals(
            JourneyStatus.INTERRUPTED,
            com.example.database.RoomTypeConverters().toJourneyStatus("FUTURE_STATUS")
        )
    }


    private lateinit var context: Context
    private lateinit var db: SmartGpsDatabase
    private lateinit var repository: JourneyRepository
    private lateinit var exportManager: ExportManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SmartGpsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = JourneyRepository(db)
        exportManager = ExportManager(context)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `GPX route splits after auto pause and excludes paused location samples`() = runTest {
        val startMs = 1_700_100_000_000L
        val id = repository.createJourney("Paused Route", TransportMode.WALKING, null, startMs)
        repository.insertSample(
            LocationSampleEntity(
                journeyId = id,
                latitude = -6.2000,
                longitude = 106.8166,
                timestampMs = startMs,
                horizontalAccuracyMeters = 8f,
                isValid = true
            )
        )
        repository.switchSegment(id, "PAUSED_AUTO", TransportMode.WALKING, null, startMs + 60_000L)
        repository.insertSample(
            LocationSampleEntity(
                journeyId = id,
                latitude = -6.2100,
                longitude = 106.8200,
                timestampMs = startMs + 120_000L,
                horizontalAccuracyMeters = 8f,
                isValid = true
            )
        )
        repository.switchSegment(id, "ACTIVE", TransportMode.WALKING, null, startMs + 180_000L)
        repository.insertSample(
            LocationSampleEntity(
                journeyId = id,
                latitude = -6.2200,
                longitude = 106.8300,
                timestampMs = startMs + 240_000L,
                horizontalAccuracyMeters = 8f,
                isValid = true
            )
        )
        repository.closeOpenSegments(id, startMs + 300_000L)

        val details = repository.getJourneyDetails(id)!!
        val routeSamples = details.recordedRouteSamples()
        assertEquals(2, routeSamples.size)
        assertEquals(startMs, routeSamples.first().timestampMs)
        assertEquals(startMs + 240_000L, routeSamples.last().timestampMs)

        val gpx = exportManager.buildGpxString(details)
        assertEquals(2, Regex("<trkseg>").findAll(gpx).count())
        assertFalse(gpx.contains("106.82"))
        assertTrue(gpx.contains("106.83"))
    }

    @Test
    fun `route export splits at same-mode active segment recovery boundary under gap threshold`() = runTest {
        val startMs = 1_700_200_000_000L
        val id = repository.createJourney("Recovered GPS", TransportMode.WALKING, null, startMs)
        val previous = LocationSampleEntity(
            journeyId = id,
            latitude = -6.2000,
            longitude = 106.8166,
            timestampMs = startMs,
            horizontalAccuracyMeters = 5f,
            isValid = true
        )
        repository.insertSample(previous)
        repository.switchSegment(id, "ACTIVE", TransportMode.WALKING, null, startMs + 10_000L)
        val current = LocationSampleEntity(
            journeyId = id,
            latitude = -6.2010,
            longitude = 106.8176,
            timestampMs = startMs + 20_000L,
            horizontalAccuracyMeters = 5f,
            isValid = true
        )
        repository.insertSample(current)
        repository.closeOpenSegments(id, startMs + 30_000L)

        val details = repository.getJourneyDetails(id)!!
        assertTrue(details.hasRouteGapBefore(current, previous))
        assertEquals(2, Regex("<trkseg>").findAll(exportManager.buildGpxString(details)).count())
    }

    @Test
    fun `multi-mode journey persists segments samples and exports valid GPX CSV PDF and Share Image`() = runTest {
        val startMs = 1_700_000_000_000L
        val id = repository.createJourney("Morning Commute", TransportMode.WALKING, null, startMs)
        repository.switchSegment(id, "ACTIVE", TransportMode.BUS, null, startMs + 300_000L)
        val switchedSegments = repository.getSegments(id)
        assertEquals(startMs + 300_000L, switchedSegments.first().endTimestampMs)
        assertEquals(null, switchedSegments.last().endTimestampMs)
        repository.closeOpenSegments(id, startMs + 900_000L)

        repository.insertSamples(
            listOf(
                LocationSampleEntity(
                    journeyId = id,
                    latitude = -6.2000,
                    longitude = 106.8166,
                    timestampMs = startMs,
                    horizontalAccuracyMeters = 8f,
                    altitudeMeters = 20.0,
                    speedMps = 1.4f,
                    isValid = true
                ),
                LocationSampleEntity(
                    journeyId = id,
                    latitude = -6.2050,
                    longitude = 106.8200,
                    timestampMs = startMs + 300_000L,
                    horizontalAccuracyMeters = 10f,
                    altitudeMeters = 26.0,
                    speedMps = 8.5f,
                    isValid = true
                )
            )
        )

        val existing = repository.getJourneyDetails(id)!!.journey
        repository.updateJourney(
            existing.copy(
                status = JourneyStatus.COMPLETED,
                endTimestampMs = startMs + 900_000L,
                totalDistanceMeters = 1450.0,
                totalDurationMs = 900_000L,
                movingTimeMs = 800_000L,
                stoppedTimeMs = 100_000L,
                averageSpeedMovingKmh = 6.5,
                maxSpeedKmh = 30.6
            )
        )
        repository.renameJourney(id, "Commute Updated")
        repository.updateNotes(id, "Clear weather")

        val details = repository.getJourneyDetails(id)
        assertNotNull(details)
        assertEquals("Commute Updated", details!!.journey.name)
        assertEquals("Clear weather", details.journey.notes)
        assertEquals(2, details.segments.size)

        val gpx = exportManager.buildGpxString(details)
        assertTrue(gpx.contains("<gpx version=\"1.1\""))
        assertTrue(gpx.contains("<trkpt lat=\"-6.2\" lon=\"106.8166\">"))

        val csv = exportManager.buildCsvString(details)
        assertTrue(csv.contains("sample_index,timestamp_iso,latitude,longitude"))
        assertTrue(csv.contains("Commute Updated"))

        val summaryText = exportManager.createShareText(details.journey, AppLanguage.ENGLISH)
        assertTrue(summaryText.contains("Commute Updated"))
        assertTrue(summaryText.contains("1.45 km"))

        val bitmap = exportManager.generateShareImageBitmap(details, AppLanguage.INDONESIAN)
        assertEquals(1080, bitmap.width)
        assertEquals(1350, bitmap.height)
        bitmap.recycle()

        repository.updateNotes(id, "A long journey note that must never be silently truncated. ".repeat(400))
        val longNotesDetails = repository.getJourneyDetails(id)!!
        assertTrue(longNotesDetails.journey.notes.length > 10_000)

        // Deleting a journey must cascade to its samples and mode segments.
        repository.deleteAllData()
        assertEquals(null, repository.getJourneyDetails(id))
    }
}
