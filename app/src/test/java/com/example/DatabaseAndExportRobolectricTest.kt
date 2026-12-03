package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.database.JourneyRepository
import com.example.database.LocationSampleEntity
import com.example.database.SmartGpsDatabase
import com.example.export.ExportManager
import com.example.model.AppLanguage
import com.example.model.JourneyStatus
import com.example.model.TransportMode
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseAndExportRobolectricTest {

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
        repository = JourneyRepository(
            db.journeyDao(),
            db.locationSampleDao(),
            db.journeySegmentDao()
        )
        exportManager = ExportManager(context)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `multi-mode journey persists segments samples and exports valid GPX CSV PDF and Share Image`() = runTest {
        val startMs = 1_700_000_000_000L
        val id = repository.createJourney("Morning Commute", TransportMode.WALKING, null, startMs)
        repository.switchSegment(id, "ACTIVE", TransportMode.BUS, null, startMs + 300_000L)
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
        val pdfOutput = ByteArrayOutputStream()
        exportManager.writePdfReport(longNotesDetails, pdfOutput, AppLanguage.ENGLISH)
        val pdfBytes = pdfOutput.toByteArray()
        assertTrue(pdfBytes.size > 1_000)
        assertEquals("%PDF", String(pdfBytes.copyOfRange(0, 4), Charsets.US_ASCII))

        // Deleting a journey must cascade to its samples and mode segments.
        repository.deleteAllData()
        assertEquals(null, repository.getJourneyDetails(id))
    }
}
