package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.database.JourneyRepository
import com.example.database.SmartGpsDatabase
import com.example.export.ExportManager
import com.example.model.AppLanguage
import com.example.model.JourneyStatus
import com.example.model.TransportMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class PdfExportInstrumentedTest {
    @Test
    fun writesMultiPagePdfForLongJourneyNotes() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, SmartGpsDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repository = JourneyRepository(
                database.journeyDao(),
                database.locationSampleDao(),
                database.journeySegmentDao()
            )
            val startMs = System.currentTimeMillis()
            val journeyId = repository.createJourney(
                name = "PDF export verification",
                mode = TransportMode.WALKING,
                customModeName = null,
                startTimestampMs = startMs
            )
            val endMs = startMs + 900_000L
            repository.closeOpenSegments(journeyId, endMs)

            val journey = repository.getJourneyDetails(journeyId)!!.journey
            repository.updateJourney(
                journey.copy(
                    status = JourneyStatus.COMPLETED,
                    endTimestampMs = endMs,
                    totalDurationMs = 900_000L,
                    movingTimeMs = 800_000L,
                    totalDistanceMeters = 1_450.0
                )
            )
            repository.updateNotes(
                journeyId,
                "A long journey note that must be preserved across PDF pages. ".repeat(400)
            )

            val details = repository.getJourneyDetails(journeyId)!!
            val output = ByteArrayOutputStream()
            ExportManager(context).writePdfReport(details, output, AppLanguage.ENGLISH)

            val pdfBytes = output.toByteArray()
            assertTrue("PDF output should contain the complete report", pdfBytes.size > 1_000)
            assertEquals("%PDF", String(pdfBytes.copyOfRange(0, 4), Charsets.US_ASCII))

            val pdfText = String(pdfBytes, Charsets.ISO_8859_1)
            val pageCount = Regex("/Type\\s*/Page(?!s)").findAll(pdfText).count()
            assertTrue("Long notes should create more than one PDF page", pageCount >= 2)
        } finally {
            database.close()
        }
    }
}
