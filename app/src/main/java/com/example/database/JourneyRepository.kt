package com.example.database

import androidx.room.withTransaction
import com.example.model.JourneyStatus
import com.example.model.TransportMode
import kotlinx.coroutines.flow.Flow

data class JourneyDetails(
    val journey: JourneyEntity,
    val samples: List<LocationSampleEntity>,
    val segments: List<JourneySegmentEntity>
)

/** Valid route samples exclude fixes captured while a manual or automatic pause was active. */
fun JourneyDetails.recordedRouteSamples(): List<LocationSampleEntity> {
    val pausedSegments = segments.filter {
        it.segmentType == "PAUSED_MANUAL" || it.segmentType == "PAUSED_AUTO"
    }
    return samples.filter { sample ->
        sample.isValid && pausedSegments.none { paused ->
            sample.timestampMs > paused.startTimestampMs &&
                sample.timestampMs < (paused.endTimestampMs ?: Long.MAX_VALUE)
        }
    }
}

/** True when the map/export must start a new polyline instead of drawing an inferred route. */
fun JourneyDetails.hasRouteGapBefore(
    current: LocationSampleEntity,
    previous: LocationSampleEntity?
): Boolean {
    if (previous == null) return false
    if (current.timestampMs - previous.timestampMs > ROUTE_GAP_THRESHOLD_MS) return true
    val crossedPause = segments.any { segment ->
        (segment.segmentType == "PAUSED_MANUAL" || segment.segmentType == "PAUSED_AUTO") &&
            segment.startTimestampMs >= previous.timestampMs &&
            (segment.endTimestampMs ?: Long.MAX_VALUE) <= current.timestampMs
    }
    if (crossedPause) return true

    // Recovery closes the previous ACTIVE interval and opens a new adjacent
    // ACTIVE interval with the same mode. That boundary marks an interruption
    // even when the device was unavailable for less than the GPS-gap threshold.
    return segments.zipWithNext().any { (before, after) ->
        before.segmentType == "ACTIVE" &&
            after.segmentType == "ACTIVE" &&
            before.endTimestampMs != null &&
            before.endTimestampMs == after.startTimestampMs &&
            before.transportMode == after.transportMode &&
            before.customModeName == after.customModeName &&
            previous.timestampMs <= before.endTimestampMs &&
            current.timestampMs >= after.startTimestampMs
    }
}

private const val ROUTE_GAP_THRESHOLD_MS = 30_000L

class JourneyRepository(
    private val database: SmartGpsDatabase
) {
    private val journeyDao = database.journeyDao()
    private val sampleDao = database.locationSampleDao()
    private val segmentDao = database.journeySegmentDao()

    val completedJourneys: Flow<List<JourneyEntity>> = journeyDao.observeCompletedJourneys()
    val allJourneys: Flow<List<JourneyEntity>> = journeyDao.observeAllJourneys()
    val allSegments: Flow<List<JourneySegmentEntity>> = segmentDao.observeAllSegments()

    fun observeJourney(id: Long): Flow<JourneyEntity?> = journeyDao.observeJourneyById(id)

    fun observeSamples(journeyId: Long): Flow<List<LocationSampleEntity>> =
        sampleDao.observeSamplesForJourney(journeyId)

    fun observeSegments(journeyId: Long): Flow<List<JourneySegmentEntity>> =
        segmentDao.observeSegmentsForJourney(journeyId)

    suspend fun createJourney(
        name: String,
        mode: TransportMode,
        customModeName: String?,
        startTimestampMs: Long
    ): Long {
        return database.withTransaction {
            val journeyId = journeyDao.insert(
                JourneyEntity(
                    name = name,
                    transportMode = mode,
                    customModeName = customModeName,
                    startTimestampMs = startTimestampMs,
                    status = JourneyStatus.TRACKING,
                    lastUpdatedAtMs = startTimestampMs
                )
            )
            segmentDao.insert(
                JourneySegmentEntity(
                    journeyId = journeyId,
                    segmentType = "ACTIVE",
                    transportMode = mode,
                    customModeName = customModeName,
                    startTimestampMs = startTimestampMs
                )
            )
            journeyId
        }
    }

    suspend fun getJourneyDetails(journeyId: Long): JourneyDetails? {
        val journey = journeyDao.getJourneyById(journeyId) ?: return null
        val samples = sampleDao.getSamplesForJourney(journeyId)
        val segments = segmentDao.getSegmentsForJourney(journeyId)
        return JourneyDetails(journey, samples, segments)
    }

    suspend fun getValidSamples(journeyId: Long): List<LocationSampleEntity> =
        sampleDao.getValidSamplesForJourney(journeyId)

    suspend fun getSamplesForCompletedJourneys(): List<LocationSampleEntity> =
        sampleDao.getSamplesForCompletedJourneys()

    suspend fun getSegments(journeyId: Long): List<JourneySegmentEntity> =
        segmentDao.getSegmentsForJourney(journeyId)

    suspend fun updateJourney(journey: JourneyEntity) {
        journeyDao.update(journey.copy(lastUpdatedAtMs = System.currentTimeMillis()))
    }

    suspend fun insertSample(sample: LocationSampleEntity): Long = sampleDao.insert(sample)

    suspend fun insertSamples(samples: List<LocationSampleEntity>) {
        if (samples.isNotEmpty()) sampleDao.insertAll(samples)
    }

    suspend fun switchSegment(
        journeyId: Long,
        segmentType: String,
        mode: TransportMode,
        customModeName: String?,
        timestampMs: Long
    ) {
        database.withTransaction {
            segmentDao.closeOpenSegments(journeyId, timestampMs)
            segmentDao.insert(
                JourneySegmentEntity(
                    journeyId = journeyId,
                    segmentType = segmentType,
                    transportMode = mode,
                    customModeName = customModeName,
                    startTimestampMs = timestampMs
                )
            )
        }
    }

    suspend fun closeOpenSegments(journeyId: Long, timestampMs: Long) {
        segmentDao.closeOpenSegments(journeyId, timestampMs)
    }

    suspend fun getLatestUnfinishedJourney(): JourneyEntity? =
        journeyDao.getLatestUnfinishedJourney()

    suspend fun markActiveJourneysInterrupted() {
        journeyDao.markActiveJourneysInterrupted()
    }

    suspend fun renameJourney(id: Long, newName: String) {
        journeyDao.updateName(id, newName.trim())
    }

    suspend fun updateNotes(id: Long, notes: String) {
        journeyDao.updateNotes(id, notes)
    }

    suspend fun deleteJourney(id: Long) {
        journeyDao.deleteById(id)
    }

    suspend fun deleteAllData() {
        journeyDao.deleteAll()
    }
}
