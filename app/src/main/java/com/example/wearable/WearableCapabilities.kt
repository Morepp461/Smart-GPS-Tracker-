package com.example.wearable

import java.util.UUID

enum class WearableDataKind { HEART_RATE, BATTERY_LEVEL, AMBIENT_TEMPERATURE, ACTIVITY_FILE }
enum class WearableAvailability { LIVE, SYNCED, FILE_IMPORT, UNAVAILABLE }

data class WearableCapability(
    val kind: WearableDataKind,
    val availability: WearableAvailability,
    val sourceName: String,
    val lastUpdatedAtMs: Long?,
    val limitation: String? = null
)

data class WearableReading<T>(
    val value: T,
    val unit: String,
    val sourceName: String,
    val measuredAtMs: Long,
    val receivedAtMs: Long
)

object StandardBleProfiles {
    val HEART_RATE_SERVICE: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
    val HEART_RATE_MEASUREMENT: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
    val BATTERY_SERVICE: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    val BATTERY_LEVEL: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
    val HEALTH_THERMOMETER_SERVICE: UUID = UUID.fromString("00001809-0000-1000-8000-00805f9b34fb")
    val TEMPERATURE_MEASUREMENT: UUID = UUID.fromString("00002a1c-0000-1000-8000-00805f9b34fb")
}

/**
 * Capability-based abstraction: a paired watch is not assumed to expose proprietary
 * health sensors. Vendor adapters must be based on official documented APIs.
 */
interface WearableAdapter {
    val adapterName: String
    suspend fun discover(): List<WearableCapability>
    suspend fun disconnect()
}
