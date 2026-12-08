package com.example.gpx

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import com.example.database.ImportedRouteDao
import com.example.database.ImportedRouteEntity
import com.example.database.ImportedRoutePointEntity
import com.example.database.SmartGpsDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ImportedRouteDetails(
    val route: ImportedRouteEntity,
    val points: List<ImportedRoutePointEntity>
)

class GpxLibraryRepository(
    private val context: Context,
    private val database: SmartGpsDatabase,
    private val routeDao: ImportedRouteDao = database.importedRouteDao(),
    private val parser: GpxParser = GpxParser()
) {
    val routes: Flow<List<ImportedRouteEntity>> = routeDao.observeAll()

    suspend fun import(uri: Uri): Long = withContext(Dispatchers.IO) {
        val fileName = resolveDisplayName(uri)
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                require(total <= 40L * 1024L * 1024L) { "GPX file exceeds the 40 MB import limit." }
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        } ?: error("Cannot open selected GPX file.")

        val document = parser.parse(bytes.inputStream())
        val routeSegments = buildSegments(document)
        val allPoints = routeSegments.flatMap { it.second }
        val routeDistance = routeSegments.filter { it.first != "WAYPOINT" }.sumOf { (_, points) ->
            points.zipWithNext().sumOf { (a, b) -> RouteMatcher.distance(a, b) }
        }
        val hasElevation = allPoints.any { it.elevationMeters != null }
        val folder = File(context.filesDir, "gpx-imports").apply { mkdirs() }
        val destination = File(folder, "route-${System.currentTimeMillis()}-${fileName.hashCode().toUInt().toString(16)}.gpx")
        FileOutputStream(destination).use { it.write(bytes) }

        try {
            database.withTransaction {
                val id = routeDao.insertRoute(
                    ImportedRouteEntity(
                        name = document.tracks.firstOrNull()?.name
                            ?: document.routes.firstOrNull()?.name
                            ?: fileName.substringBeforeLast('.').ifBlank { "Imported route" },
                        originalFileName = fileName,
                        privateFilePath = destination.absolutePath,
                        importedAtMs = System.currentTimeMillis(),
                        gpxVersion = document.version,
                        pointCount = allPoints.size,
                        routeDistanceMeters = routeDistance,
                        hasElevation = hasElevation
                    )
                )
                val entities = buildList {
                    var sequence = 0
                    routeSegments.forEachIndexed { segmentIndex, (type, points) ->
                        points.forEach { point ->
                            add(
                                ImportedRoutePointEntity(
                                    routeId = id,
                                    sequenceIndex = sequence++,
                                    segmentIndex = segmentIndex,
                                    pointType = type,
                                    latitude = point.latitude,
                                    longitude = point.longitude,
                                    elevationMeters = point.elevationMeters,
                                    timestampMs = point.timestampMs,
                                    name = point.name,
                                    description = point.description
                                )
                            )
                        }
                    }
                }
                if (entities.isNotEmpty()) routeDao.insertPoints(entities)
                id
            }
        } catch (error: Throwable) {
            destination.delete()
            throw error
        }
    }

    suspend fun details(routeId: Long): ImportedRouteDetails? = withContext(Dispatchers.IO) {
        val route = routeDao.getById(routeId) ?: return@withContext null
        ImportedRouteDetails(route, routeDao.getPoints(routeId))
    }

    suspend fun rename(routeId: Long, name: String) {
        require(name.isNotBlank()) { "Route name cannot be empty." }
        routeDao.rename(routeId, name.trim())
    }

    suspend fun delete(routeId: Long) = withContext(Dispatchers.IO) {
        val route = routeDao.getById(routeId) ?: return@withContext
        database.withTransaction { routeDao.delete(routeId) }
        File(route.privateFilePath).delete()
    }

    private fun buildSegments(document: GpxDocument): List<Pair<String, List<GpxPoint>>> = buildList {
        document.routes.forEach { route ->
            if (route.points.isNotEmpty()) add("ROUTE" to route.points)
        }
        document.tracks.forEach { track ->
            track.segments.forEach { segment ->
                if (segment.points.isNotEmpty()) add("TRACK" to segment.points)
            }
        }
        if (document.waypoints.isNotEmpty()) add("WAYPOINT" to document.waypoints)
    }

    private fun resolveDisplayName(uri: Uri): String {
        val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return it.getString(index) ?: "route.gpx"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "route.gpx"
    }
}
