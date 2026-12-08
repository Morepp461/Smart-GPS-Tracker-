package com.example.wearable

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant

enum class HealthConnectAvailability {
    AVAILABLE,
    PROVIDER_UPDATE_REQUIRED,
    UNAVAILABLE
}

/**
 * Cross-vendor historical sync adapter. Health Connect is on-device and asynchronous;
 * it is not treated as a live watch sensor transport.
 */
class HealthConnectAdapter(context: Context) {
    private val appContext = context.applicationContext

    fun availability(): HealthConnectAvailability = when (
        HealthConnectClient.getSdkStatus(appContext, PROVIDER_PACKAGE)
    ) {
        HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
        else -> HealthConnectAvailability.UNAVAILABLE
    }

    fun requiredPermissions(): Set<String> = setOf(
        HealthPermission.getReadPermission(HeartRateRecord::class)
    )

    suspend fun hasPermissions(): Boolean {
        if (availability() != HealthConnectAvailability.AVAILABLE) return false
        return client().permissionController.getGrantedPermissions().containsAll(requiredPermissions())
    }

    suspend fun readHeartRate(
        start: Instant,
        end: Instant,
        pageSize: Int = 1000
    ): List<WearableReading<Int>> {
        require(start < end) { "Start time must be earlier than end time." }
        require(pageSize in 1..1000) { "Page size must be between 1 and 1000." }
        check(hasPermissions()) { "Health Connect heart-rate permission has not been granted." }

        val client = client()
        val result = mutableListOf<WearableReading<Int>>()
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = HeartRateRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    pageSize = pageSize,
                    pageToken = pageToken
                )
            )
            response.records.forEach { record ->
                record.samples.forEach { sample ->
                    result += WearableReading(
                        value = sample.beatsPerMinute.toInt(),
                        unit = "bpm",
                        sourceName = record.metadata.dataOrigin.packageName,
                        measuredAtMs = sample.time.toEpochMilli(),
                        receivedAtMs = System.currentTimeMillis()
                    )
                }
            }
            pageToken = response.pageToken
        } while (pageToken != null)
        return result.sortedBy { it.measuredAtMs }
    }

    private fun client(): HealthConnectClient = HealthConnectClient.getOrCreate(appContext)

    companion object {
        const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
    }
}
