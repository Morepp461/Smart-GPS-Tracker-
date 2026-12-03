package com.example.tracking

import com.example.model.NotificationInterval
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationIntervalTest {

    @Test
    fun eachSupportedIntervalUsesItsOwnMinuteBoundary() {
        val cases = listOf(
            NotificationInterval.ONE_MINUTE to 1L,
            NotificationInterval.FIVE_MINUTES to 5L,
            NotificationInterval.TEN_MINUTES to 10L,
            NotificationInterval.THIRTY_MINUTES to 30L,
            NotificationInterval.ONE_HOUR to 60L
        )

        cases.forEach { (interval, minutes) ->
            val boundaryMs = minutes * 60_000L
            assertEquals(0L, notificationIntervalBucket(boundaryMs - 1L, interval))
            assertEquals(1L, notificationIntervalBucket(boundaryMs, interval))
            assertEquals(1L, notificationIntervalBucket(boundaryMs + 1L, interval))
            assertEquals(2L, notificationIntervalBucket((minutes * 2L) * 60_000L, interval))
        }
    }

    @Test
    fun zeroOrNegativeDurationNeverSchedulesAnUpdate() {
        assertEquals(0L, notificationIntervalBucket(0L, NotificationInterval.ONE_MINUTE))
        assertEquals(0L, notificationIntervalBucket(-1L, NotificationInterval.ONE_HOUR))
    }
}
