package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.JourneyStatus
import com.example.model.TransportMode

class RoomTypeConverters {
    @TypeConverter
    fun fromTransportMode(value: TransportMode): String = value.name

    @TypeConverter
    fun toTransportMode(value: String): TransportMode =
        runCatching { TransportMode.valueOf(value) }.getOrDefault(TransportMode.OTHER)

    @TypeConverter
    fun fromJourneyStatus(value: JourneyStatus): String = value.name

    @TypeConverter
    fun toJourneyStatus(value: String): JourneyStatus =
        runCatching { JourneyStatus.valueOf(value) }.getOrDefault(JourneyStatus.COMPLETED)
}

@Database(
    entities = [
        JourneyEntity::class,
        LocationSampleEntity::class,
        JourneySegmentEntity::class,
        ImportedRouteEntity::class,
        ImportedRoutePointEntity::class,
        EnvironmentalSampleEntity::class,
        WearableSampleEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomTypeConverters::class)
abstract class SmartGpsDatabase : RoomDatabase() {
    abstract fun journeyDao(): JourneyDao
    abstract fun locationSampleDao(): LocationSampleDao
    abstract fun journeySegmentDao(): JourneySegmentDao
    abstract fun importedRouteDao(): ImportedRouteDao
    abstract fun environmentalSampleDao(): EnvironmentalSampleDao
    abstract fun wearableSampleDao(): WearableSampleDao

    companion object {
        @Volatile
        private var INSTANCE: SmartGpsDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS imported_routes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        originalFileName TEXT NOT NULL,
                        privateFilePath TEXT NOT NULL,
                        importedAtMs INTEGER NOT NULL,
                        gpxVersion TEXT NOT NULL,
                        pointCount INTEGER NOT NULL,
                        routeDistanceMeters REAL NOT NULL,
                        hasElevation INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_imported_routes_importedAtMs ON imported_routes(importedAtMs)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS imported_route_points (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        routeId INTEGER NOT NULL,
                        sequenceIndex INTEGER NOT NULL,
                        segmentIndex INTEGER NOT NULL,
                        pointType TEXT NOT NULL,
                        latitude REAL NOT NULL,
                        longitude REAL NOT NULL,
                        elevationMeters REAL,
                        timestampMs INTEGER,
                        name TEXT,
                        description TEXT,
                        FOREIGN KEY(routeId) REFERENCES imported_routes(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_imported_route_points_routeId_sequenceIndex ON imported_route_points(routeId, sequenceIndex)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS environmental_samples (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        journeyId INTEGER NOT NULL,
                        timestampMs INTEGER NOT NULL,
                        temperatureCelsius REAL NOT NULL,
                        source TEXT NOT NULL,
                        sourceName TEXT,
                        measuredAtMs INTEGER NOT NULL,
                        accuracy REAL,
                        FOREIGN KEY(journeyId) REFERENCES journeys(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_environmental_samples_journeyId_timestampMs ON environmental_samples(journeyId, timestampMs)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS wearable_samples (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        journeyId INTEGER NOT NULL,
                        kind TEXT NOT NULL,
                        value REAL NOT NULL,
                        unit TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        measuredAtMs INTEGER NOT NULL,
                        receivedAtMs INTEGER NOT NULL,
                        FOREIGN KEY(journeyId) REFERENCES journeys(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_wearable_samples_journeyId_measuredAtMs ON wearable_samples(journeyId, measuredAtMs)")
            }
        }

        fun getInstance(context: Context): SmartGpsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartGpsDatabase::class.java,
                    "smart_gps_tracker.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
