package com.example.gpx

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GpxParserTest {
    @Test fun parsesGpx11TrackSegmentsAndElevation() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <gpx version="1.1" creator="test" xmlns="http://www.topografix.com/GPX/1/1">
              <trk><name>Mountain loop</name><trkseg>
                <trkpt lat="-7.9" lon="112.9"><ele>1200.5</ele><time>2026-12-08T08:00:00Z</time></trkpt>
                <trkpt lat="-7.901" lon="112.901"><ele>1210.0</ele></trkpt>
              </trkseg></trk>
              <wpt lat="-7.902" lon="112.902"><name>Camp</name></wpt>
            </gpx>
        """.trimIndent()
        val parsed = GpxParser().parse(xml.byteInputStream())
        assertEquals("1.1", parsed.version)
        assertEquals("Mountain loop", parsed.tracks.single().name)
        assertEquals(2, parsed.tracks.single().points.size)
        assertEquals(1200.5, parsed.tracks.single().points.first().elevationMeters!!, 0.001)
        assertEquals("Camp", parsed.waypoints.single().name)
    }

    @Test fun rejectsInvalidCoordinates() {
        val xml = """<gpx version="1.1"><wpt lat="120" lon="1"/></gpx>"""
        val error = runCatching { GpxParser().parse(xml.byteInputStream()) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test fun rejectsUnsupportedVersion() {
        val xml = """<gpx version="2.0"><wpt lat="1" lon="1"/></gpx>"""
        val error = runCatching { GpxParser().parse(xml.byteInputStream()) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
