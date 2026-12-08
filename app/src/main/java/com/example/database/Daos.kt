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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sample: LocationSampleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(samples: List<LocationSampleEntity>)
}

@Dao
interface JourneySegmentDao {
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


@Dao
interface ImportedRouteDao {
    @Query("SELECT * FROM imported_routes ORDER BY importedAtMs DESC")
    fun observeAll(): Flow<List<ImportedRouteEntity>>

    @Query("SELECT * FROM imported_routes WHERE id = :id")
    suspend fun getById(id: Long): ImportedRouteEntity?

    @Query("SELECT * FROM imported_route_points WHERE routeId = :routeId ORDER BY sequenceIndex ASC")
    suspend fun getPoints(routeId: Long): List<ImportedRoutePointEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRoute(route: ImportedRouteEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPoints(points: List<ImportedRoutePointEntity>)

    @Query("UPDATE imported_routes SET name = :name WHERE id = :routeId")
    suspend fun rename(routeId: Long, name: String)

    @Query("DELETE FROM imported_routes WHERE id = :routeId")
    suspend fun delete(routeId: Long)
}

@Dao
interface EnvironmentalSampleDao {
    @Query("SELECT * FROM environmental_samples WHERE journeyId = :journeyId ORDER BY timestampMs ASC")
    fun observeForJourney(journeyId: Long): Flow<List<EnvironmentalSampleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sample: EnvironmentalSampleEntity): Long
}

@Dao
interface WearableSampleDao {
    @Query("SELECT * FROM wearable_samples WHERE journeyId = :journeyId ORDER BY measuredAtMs ASC")
    fun observeForJourney(journeyId: Long): Flow<List<WearableSampleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sample: WearableSampleEntity): Long
}
