package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.JourneyStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface JourneyDao {
    @Query("SELECT * FROM journeys WHERE status = 'COMPLETED' ORDER BY startTimestampMs DESC")
    fun observeCompletedJourneys(): Flow<List<JourneyEntity>>

    @Query("SELECT * FROM journeys ORDER BY startTimestampMs DESC")
    fun observeAllJourneys(): Flow<List<JourneyEntity>>

    @Query("SELECT * FROM journeys WHERE id = :id")
    fun observeJourneyById(id: Long): Flow<JourneyEntity?>

    @Query("SELECT * FROM journeys WHERE id = :id")
    suspend fun getJourneyById(id: Long): JourneyEntity?

    @Query(
        "SELECT * FROM journeys WHERE status IN ('TRACKING', 'PAUSED_MANUAL', 'PAUSED_AUTO', 'INTERRUPTED') ORDER BY startTimestampMs DESC LIMIT 1"
    )
    suspend fun getLatestUnfinishedJourney(): JourneyEntity?

    @Query(
        "UPDATE journeys SET status = 'INTERRUPTED' WHERE status IN ('TRACKING', 'PAUSED_MANUAL', 'PAUSED_AUTO')"
    )
    suspend fun markActiveJourneysInterrupted()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(journey: JourneyEntity): Long

    @Update
    suspend fun update(journey: JourneyEntity)

    @Query("UPDATE journeys SET name = :name WHERE id = :id")
    suspend fun updateName(id: Long, name: String)

    @Query("UPDATE journeys SET notes = :notes WHERE id = :id")
    suspend fun updateNotes(id: Long, notes: String)

    @Query("UPDATE journeys SET status = :status, endTimestampMs = :endTimestampMs WHERE id = :id")
    suspend fun updateStatus(id: Long, status: JourneyStatus, endTimestampMs: Long?)

    @Query("DELETE FROM journeys WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM journeys")
    suspend fun deleteAll()
}

@Dao
interface LocationSampleDao {
    @Query("SELECT * FROM location_samples WHERE journeyId = :journeyId ORDER BY timestampMs ASC")
    fun observeSamplesForJourney(journeyId: Long): Flow<List<LocationSampleEntity>>

    @Query("SELECT * FROM location_samples WHERE journeyId = :journeyId ORDER BY timestampMs ASC")
    suspend fun getSamplesForJourney(journeyId: Long): List<LocationSampleEntity>

    @Query(
        "SELECT * FROM location_samples WHERE journeyId = :journeyId AND isValid = 1 ORDER BY timestampMs ASC"
    )
    suspend fun getValidSamplesForJourney(journeyId: Long): List<LocationSampleEntity>

    @Query(
        "SELECT s.* FROM location_samples AS s INNER JOIN journeys AS j ON j.id = s.journeyId WHERE j.status = 'COMPLETED' ORDER BY s.journeyId ASC, s.timestampMs ASC"
    )
    suspend fun getSamplesForCompletedJourneys(): List<LocationSampleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sample: LocationSampleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(samples: List<LocationSampleEntity>)
}

@Dao
interface JourneySegmentDao {
    @Query("SELECT * FROM journey_segments ORDER BY startTimestampMs ASC")
    fun observeAllSegments(): Flow<List<JourneySegmentEntity>>

    @Query("SELECT * FROM journey_segments WHERE journeyId = :journeyId ORDER BY startTimestampMs ASC")
    fun observeSegmentsForJourney(journeyId: Long): Flow<List<JourneySegmentEntity>>

    @Query("SELECT * FROM journey_segments WHERE journeyId = :journeyId ORDER BY startTimestampMs ASC")
    suspend fun getSegmentsForJourney(journeyId: Long): List<JourneySegmentEntity>

    @Query(
        "SELECT * FROM journey_segments WHERE journeyId = :journeyId AND endTimestampMs IS NULL ORDER BY startTimestampMs DESC LIMIT 1"
    )
    suspend fun getOpenSegment(journeyId: Long): JourneySegmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(segment: JourneySegmentEntity): Long

    @Update
    suspend fun update(segment: JourneySegmentEntity)

    @Query("UPDATE journey_segments SET endTimestampMs = :endMs WHERE journeyId = :journeyId AND endTimestampMs IS NULL")
    suspend fun closeOpenSegments(journeyId: Long, endMs: Long)
}
