package com.example.gpx

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteMatcherTest {
    @Test fun findsNearestPointOnSegment() {
        val route = listOf(
            GpxPoint(0.0, 0.0),
            GpxPoint(0.0, 0.01),
            GpxPoint(0.0, 0.02)
        )
        val match = RouteMatcher.match(0.001, 0.005, route)
        assertNotNull(match)
        assertTrue(match!!.nearestDistanceMeters in 100.0..120.0)
        assertTrue(match.progressFraction in 0.20..0.30)
    }

    @Test fun rejectsInsufficientRoute() {
        assertTrue(RouteMatcher.match(0.0, 0.0, listOf(GpxPoint(0.0, 0.0))) == null)
    }
}
