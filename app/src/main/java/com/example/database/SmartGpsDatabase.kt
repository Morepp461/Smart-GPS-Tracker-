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
        JourneySegmentEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoomTypeConverters::class)
abstract class SmartGpsDatabase : RoomDatabase() {
    abstract fun journeyDao(): JourneyDao
    abstract fun locationSampleDao(): LocationSampleDao
    abstract fun journeySegmentDao(): JourneySegmentDao

    companion object {
        @Volatile
        private var INSTANCE: SmartGpsDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserved schema migration hook for future upgrades without losing journey data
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
