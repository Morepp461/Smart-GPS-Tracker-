package com.example.database

import com.example.model.JourneyStatus
import com.example.model.TransportMode
import kotlinx.coroutines.flow.Flow

data class JourneyDetails(
    val journey: JourneyEntity,
    val samples: List<LocationSampleEntity>,
    val segments: List<JourneySegmentEntity>
)

class JourneyRepository(
    private val journeyDao: JourneyDao,
    private val sampleDao: LocationSampleDao,
    private val segmentDao: JourneySegmentDao,
    private val databaseEnvironmentalSampleDao: EnvironmentalSampleDao,
    private val wearableSampleDao: WearableSampleDao
) {
    val completedJourneys: Flow<List<JourneyEntity>> = journeyDao.observeCompletedJourneys()
    val allJourneys: Flow<List<JourneyEntity>> = journeyDao.observeAllJourneys()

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
        return journeyId
    }

    suspend fun getJourneyDetails(journeyId: Long): JourneyDetails? {
        val journey = journeyDao.getJourneyById(journeyId) ?: return null
        val samples = sampleDao.getSamplesForJourney(journeyId)
        val segments = segmentDao.getSegmentsForJourney(journeyId)
        return JourneyDetails(journey, samples, segments)
    }

    suspend fun getValidSamples(journeyId: Long): List<LocationSampleEntity> =
        sampleDao.getValidSamplesForJourney(journeyId)

    suspend fun getSegments(journeyId: Long): List<JourneySegmentEntity> =
        segmentDao.getSegmentsForJourney(journeyId)

    suspend fun updateJourney(journey: JourneyEntity) {
        journeyDao.update(journey.copy(lastUpdatedAtMs = System.currentTimeMillis()))
    }

    suspend fun insertSample(sample: LocationSampleEntity): Long = sampleDao.insert(sample)

    suspend fun insertEnvironmentalSample(sample: EnvironmentalSampleEntity): Long =
        databaseEnvironmentalSampleDao.insert(sample)

    suspend fun insertWearableSample(sample: WearableSampleEntity): Long =
        wearableSampleDao.insert(sample)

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
