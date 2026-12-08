package com.example.gpx

data class GpxPoint(
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double? = null,
    val timestampMs: Long? = null,
    val name: String? = null,
    val description: String? = null
)

data class GpxSegment(
    val points: List<GpxPoint>
)

data class GpxRoute(
    val name: String?,
    val points: List<GpxPoint>
)

data class GpxDocument(
    val version: String,
    val creator: String?,
    val waypoints: List<GpxPoint>,
    val routes: List<GpxRoute>,
    val tracks: List<GpxTrack>
)

data class GpxTrack(
    val name: String?,
    val segments: List<GpxSegment>
) {
    val points: List<GpxPoint> get() = segments.flatMap(GpxSegment::points)
}
