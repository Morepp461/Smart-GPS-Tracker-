package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import com.example.database.JourneyDetails
import com.example.database.recordedRouteSamples
import com.example.database.hasRouteGapBefore
import com.example.database.JourneyEntity
import com.example.database.LocationSampleEntity
import com.example.model.AppLanguage
import com.example.model.TransportMode
import com.example.util.Formatters
import com.example.util.LocaleHelper
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

class ExportManager(private val context: Context) {

    fun buildGpxString(details: JourneyDetails): String {
        val journey = details.journey
        val validSamples = details.recordedRouteSamples()
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine(
                """<gpx version="1.1" creator="Smart GPS Tracker by Morepp" xmlns="http://www.topografix.com/GPX/1/1">"""
            )
            appendLine("  <metadata>")
            appendLine("    <name>${escapeXml(journey.name)}</name>")
            appendLine("    <time>${isoFormat.format(Date(journey.startTimestampMs))}</time>")
            appendLine("  </metadata>")
            appendLine("  <trk>")
            appendLine("    <name>${escapeXml(journey.name)}</name>")
            appendLine("    <type>${escapeXml(journey.customModeName ?: journey.transportMode.name)}</type>")
            var previous: LocationSampleEntity? = null
            var segmentOpen = false
            for (sample in validSamples) {
                if (!segmentOpen || details.hasRouteGapBefore(sample, previous)) {
                    if (segmentOpen) appendLine("    </trkseg>")
                    appendLine("    <trkseg>")
                    segmentOpen = true
                }
                appendLine("""      <trkpt lat="${sample.latitude}" lon="${sample.longitude}">""")
                sample.altitudeMeters?.let { appendLine("        <ele>$it</ele>") }
                appendLine("        <time>${isoFormat.format(Date(sample.timestampMs))}</time>")
                appendLine("      </trkpt>")
                previous = sample
            }
            if (segmentOpen) appendLine("    </trkseg>")
            appendLine("  </trk>")
            appendLine("</gpx>")
        }
    }

    fun buildCsvString(details: JourneyDetails): String {
        val j = details.journey
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        return buildString {
            appendLine("# Smart GPS Tracker by Morepp - Local Journey Export")
            appendLine("metric,value,unit")
            appendLine("journey_name,${escapeCsv(j.name)},text")
            appendLine("transport_mode,${escapeCsv(j.customModeName ?: j.transportMode.name)},enum")
            appendLine("start_timestamp,${isoFormat.format(Date(j.startTimestampMs))},iso8601_utc")
            appendLine("end_timestamp,${j.endTimestampMs?.let { isoFormat.format(Date(it)) } ?: "N/A"},iso8601_utc")
            appendLine("total_distance_km,${String.format(Locale.US, "%.4f", j.totalDistanceMeters / 1000.0)},km")
            appendLine("total_duration_ms,${j.totalDurationMs},ms")
            appendLine("moving_time_ms,${j.movingTimeMs},ms")
            appendLine("stopped_time_ms,${j.stoppedTimeMs},ms")
            appendLine("manual_paused_time_ms,${j.manualPausedTimeMs},ms")
            appendLine("auto_paused_time_ms,${j.autoPausedTimeMs},ms")
            appendLine("avg_speed_moving_kmh,${if (j.totalDistanceMeters > 0.0 && j.movingTimeMs > 1_000L) String.format(Locale.US, "%.2f", j.averageSpeedMovingKmh) else "Unavailable"},km/h")
            appendLine("avg_speed_total_kmh,${if (j.totalDistanceMeters > 0.0 && j.totalDurationMs > 1_000L) String.format(Locale.US, "%.2f", j.averageSpeedTotalKmh) else "Unavailable"},km/h")
            appendLine("max_speed_kmh,${j.maxSpeedKmh.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.2f", it) } ?: "Unavailable"},km/h")
            appendLine("elevation_gain_m,${j.elevationGainMeters?.let { String.format(Locale.US, "%.1f", it) } ?: "Unavailable"},m")
            appendLine("estimated_calories_kcal,${String.format(Locale.US, "%.1f", j.estimatedCaloriesKcal)},kcal_estimate")
            appendLine()
            appendLine("# LOCATION SAMPLES")
            appendLine("sample_index,timestamp_iso,latitude,longitude,horizontal_accuracy_m,altitude_m,vertical_accuracy_m,speed_kmh,bearing_deg,segment_type,is_valid,rejection_reason")
            details.samples.forEachIndexed { idx, s ->
                val speedKmh = s.speedMps?.let { String.format(Locale.US, "%.2f", it * 3.6) } ?: ""
                val segmentType = details.segments.lastOrNull { segment ->
                    s.timestampMs >= segment.startTimestampMs &&
                        (segment.endTimestampMs == null || s.timestampMs < segment.endTimestampMs)
                }?.segmentType ?: "UNKNOWN"
                appendLine(
                    listOf(
                        (idx + 1).toString(),
                        isoFormat.format(Date(s.timestampMs)),
                        s.latitude.toString(),
                        s.longitude.toString(),
                        s.horizontalAccuracyMeters.toString(),
                        s.altitudeMeters?.toString() ?: "",
                        s.verticalAccuracyMeters?.toString() ?: "",
                        speedKmh,
                        s.bearingDeg?.toString() ?: "",
                        escapeCsv(segmentType),
                        s.isValid.toString(),
                        escapeCsv(s.rejectionReason ?: "")
                    ).joinToString(",")
                )
            }
        }
    }

    fun writePdfReport(details: JourneyDetails, outputStream: OutputStream, language: AppLanguage) {
        val resCtx = LocaleHelper.localizedContext(context, language)
        val locale = LocaleHelper.resolveLocale(language)
        val j = details.journey
        val validSamples = details.recordedRouteSamples()

        val pdf = PdfDocument()
        var pageNumber = 0
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNumber).create())
        var canvas = page.canvas
        var y = 122f

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#14171D") }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E53935") }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1D5DB")
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E53935")
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4B5563")
            textSize = 10.5f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        }

        fun drawPageHeader(target: Canvas) {
            target.drawColor(Color.WHITE)
            target.drawRect(0f, 0f, 595f, 92f, headerPaint)
            target.drawRect(0f, 88f, 595f, 92f, accentPaint)
            target.drawText(resCtx.getString(R.string.app_name), 32f, 38f, titlePaint)
            val safeName = if (j.name.length > 48) j.name.take(47) + "…" else j.name
            target.drawText("$safeName  •  ${resCtx.getString(R.string.developer_credit)}", 32f, 64f, subtitlePaint)
            target.drawText(
                "${resCtx.getString(R.string.metric_start_time)}: ${Formatters.formatDateTime(j.startTimestampMs, locale)}",
                32f,
                820f,
                labelPaint
            )
            target.drawText(" ${pageNumber}", 550f, 820f, labelPaint)
        }

        fun startNextPage() {
            pdf.finishPage(page)
            pageNumber += 1
            page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            canvas = page.canvas
            drawPageHeader(canvas)
            y = 122f
        }

        fun ensureSpace(requiredHeight: Float) {
            if (y + requiredHeight > 800f) startNextPage()
        }

        try {
            drawPageHeader(canvas)

            val modeLabel = if (j.transportMode == TransportMode.OTHER && !j.customModeName.isNullOrBlank()) {
                j.customModeName
            } else {
                resCtx.getString(j.transportMode.labelResId)
            }
            val unavailable = resCtx.getString(R.string.unavailable)

            val rows = listOf(
                resCtx.getString(R.string.select_transport_mode) to modeLabel,
                resCtx.getString(R.string.metric_start_time) to Formatters.formatDateTime(j.startTimestampMs, locale),
                resCtx.getString(R.string.metric_end_time) to (j.endTimestampMs?.let { Formatters.formatDateTime(it, locale) } ?: unavailable),
                resCtx.getString(R.string.metric_distance) to Formatters.formatDistanceKm(j.totalDistanceMeters),
                resCtx.getString(R.string.metric_total_duration) to Formatters.formatDurationHms(j.totalDurationMs),
                resCtx.getString(R.string.metric_moving_time) to Formatters.formatDurationHms(j.movingTimeMs),
                resCtx.getString(R.string.metric_stopped_time) to Formatters.formatDurationHms(j.stoppedTimeMs),
                resCtx.getString(R.string.metric_paused_time) to Formatters.formatDurationHms(j.manualPausedTimeMs),
                resCtx.getString(R.string.metric_avg_speed_moving) to "${Formatters.formatSpeedKmh(j.averageSpeedMovingKmh.takeIf { j.totalDistanceMeters > 0.0 && j.movingTimeMs > 1_000L }, unavailable)}${if (j.totalDistanceMeters > 0.0 && j.movingTimeMs > 1_000L) " ${resCtx.getString(R.string.unit_kmh)}" else ""}",
                resCtx.getString(R.string.metric_avg_speed_total) to "${Formatters.formatSpeedKmh(j.averageSpeedTotalKmh.takeIf { j.totalDistanceMeters > 0.0 && j.totalDurationMs > 1_000L }, unavailable)}${if (j.totalDistanceMeters > 0.0 && j.totalDurationMs > 1_000L) " ${resCtx.getString(R.string.unit_kmh)}" else ""}",
                resCtx.getString(R.string.metric_max_speed) to "${Formatters.formatSpeedKmh(j.maxSpeedKmh.takeIf { it > 0.0 }, unavailable)}${if (j.maxSpeedKmh > 0.0) " ${resCtx.getString(R.string.unit_kmh)}" else ""}",
                resCtx.getString(R.string.metric_elevation_gain) to Formatters.formatElevationMeters(j.elevationGainMeters, unavailable),
                resCtx.getString(R.string.metric_calories) to "${String.format(Locale.US, "%.0f", j.estimatedCaloriesKcal)} ${resCtx.getString(R.string.unit_kcal)}",
                resCtx.getString(R.string.metric_start_location) to Formatters.formatCoordinates(j.startLatitude, j.startLongitude, unavailable),
                resCtx.getString(R.string.metric_end_location) to Formatters.formatCoordinates(j.endLatitude, j.endLongitude, unavailable)
            )

            canvas.drawText(resCtx.getString(R.string.journey_details).uppercase(locale), 32f, y, sectionPaint)
            y += 22f
            rows.chunked(2).forEach { pair ->
                ensureSpace(38f)
                pair.forEachIndexed { idx, (label, value) ->
                    val x = if (idx == 0) 32f else 310f
                    canvas.drawText(label, x, y, labelPaint)
                    canvas.drawText(value, x, y + 15f, valuePaint)
                }
                y += 38f
            }

            ensureSpace(220f)
            y += 6f
            canvas.drawText(resCtx.getString(R.string.route_map).uppercase(locale), 32f, y, sectionPaint)
            y += 12f
            val mapRect = RectF(32f, y, 563f, y + 185f)
            drawRouteOnAndroidCanvas(canvas, mapRect, details, isDark = false)
            y += 206f

            if (j.notes.isNotBlank()) {
                ensureSpace(40f)
                canvas.drawText(resCtx.getString(R.string.notes_label).uppercase(locale), 32f, y, sectionPaint)
                y += 18f

                val notePaint = android.text.TextPaint(valuePaint)
                val layout = android.text.StaticLayout.Builder
                    .obtain(j.notes, 0, j.notes.length, notePaint, 531)
                    .setAlignment(android.text.Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false)
                    .build()

                var line = 0
                while (line < layout.lineCount) {
                    if (y + 18f > 800f) {
                        startNextPage()
                        canvas.drawText(resCtx.getString(R.string.notes_label).uppercase(locale), 32f, y, sectionPaint)
                        y += 18f
                    }
                    val availableHeight = (800f - y).coerceAtLeast(18f)
                    val firstLineTop = layout.getLineTop(line)
                    var lastLine = line
                    while (
                        lastLine + 1 < layout.lineCount &&
                        layout.getLineBottom(lastLine + 1) - firstLineTop <= availableHeight
                    ) {
                        lastLine += 1
                    }
                    val chunkBottom = layout.getLineBottom(lastLine)
                    val chunkHeight = (chunkBottom - firstLineTop).toFloat()

                    canvas.save()
                    canvas.clipRect(32f, y, 563f, 800f)
                    canvas.translate(32f, y - firstLineTop.toFloat())
                    layout.draw(canvas)
                    canvas.restore()

                    y += chunkHeight + 6f
                    line = lastLine + 1
                }
            }

            pdf.finishPage(page)
            pdf.writeTo(outputStream)
        } finally {
            pdf.close()
        }
    }

    fun generateShareImageBitmap(details: JourneyDetails, language: AppLanguage): Bitmap {
        val resCtx = LocaleHelper.localizedContext(context, language)
        val locale = LocaleHelper.resolveLocale(language)
        val j = details.journey
        val validSamples = details.recordedRouteSamples()
        val unavailable = resCtx.getString(R.string.unavailable)

        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Sleek sporty black-red gradient background
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.parseColor("#0D0F14"),
                Color.parseColor("#1B1D24"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle red accent bar at top
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E53935") }
        canvas.drawRect(0f, 0f, width.toFloat(), 14f, redPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E53935")
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9CA3AF")
            textSize = 28f
        }

        canvas.drawText(resCtx.getString(R.string.app_name).uppercase(locale), 64f, 88f, brandPaint)
        val safeTitle = if (j.name.length > 28) j.name.take(27) + "…" else j.name
        canvas.drawText(safeTitle, 64f, 152f, titlePaint)
        val modeLabel = if (j.transportMode == TransportMode.OTHER && !j.customModeName.isNullOrBlank()) {
            j.customModeName
        } else {
            resCtx.getString(j.transportMode.labelResId)
        }
        canvas.drawText("$modeLabel  •  ${Formatters.formatDateTime(j.startTimestampMs, locale)}", 64f, 198f, subPaint)

        // Route Preview Card
        val routeRect = RectF(64f, 240f, width - 64f, 700f)
        drawRouteOnAndroidCanvas(canvas, routeRect, details, isDark = true)

        // Glass Stats Grid
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18FFFFFF")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#33FFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }

        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9CA3AF")
            textSize = 26f
        }
        val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
        }

        val stats = listOf(
            resCtx.getString(R.string.metric_distance) to Formatters.formatDistanceKm(j.totalDistanceMeters),
            resCtx.getString(R.string.metric_total_duration) to Formatters.formatDurationHms(j.totalDurationMs),
            resCtx.getString(R.string.metric_moving_time) to Formatters.formatDurationHms(j.movingTimeMs),
            resCtx.getString(R.string.metric_avg_speed_moving) to "${Formatters.formatSpeedKmh(j.averageSpeedMovingKmh.takeIf { j.totalDistanceMeters > 0.0 && j.movingTimeMs > 1_000L }, unavailable)}${if (j.totalDistanceMeters > 0.0 && j.movingTimeMs > 1_000L) " ${resCtx.getString(R.string.unit_kmh)}" else ""}",
            resCtx.getString(R.string.metric_max_speed) to "${Formatters.formatSpeedKmh(j.maxSpeedKmh.takeIf { it > 0.0 }, unavailable)}${if (j.maxSpeedKmh > 0.0) " ${resCtx.getString(R.string.unit_kmh)}" else ""}",
            resCtx.getString(R.string.metric_calories) to "${String.format(Locale.US, "%.0f", j.estimatedCaloriesKcal)} ${resCtx.getString(R.string.unit_kcal)}"
        )

        val cellW = (width - 128f - 28f) / 2f
        val cellH = 148f
        stats.forEachIndexed { idx, (lbl, valTxt) ->
            val col = idx % 2
            val row = idx / 2
            val left = 64f + col * (cellW + 28f)
            val top = 740f + row * (cellH + 24f)
            val rect = RectF(left, top, left + cellW, top + cellH)
            canvas.drawRoundRect(rect, 24f, 24f, cardPaint)
            canvas.drawRoundRect(rect, 24f, 24f, borderPaint)
            canvas.drawText(lbl, left + 28f, top + 52f, statLabelPaint)
            canvas.drawText(valTxt, left + 28f, top + 112f, statValPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 24f
        }
        canvas.drawText(resCtx.getString(R.string.developer_credit), 64f, height - 48f, footerPaint)
        return bitmap
    }

    fun saveShareImageAndGetUri(details: JourneyDetails, language: AppLanguage): Uri {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "journey_summary_${details.journey.id}.png")
        val bmp = generateShareImageBitmap(details, language)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun createShareText(journey: JourneyEntity, language: AppLanguage): String {
        val resCtx = LocaleHelper.localizedContext(context, language)
        val locale = LocaleHelper.resolveLocale(language)
        val modeLabel = if (journey.transportMode == TransportMode.OTHER && !journey.customModeName.isNullOrBlank()) {
            journey.customModeName
        } else {
            resCtx.getString(journey.transportMode.labelResId)
        }
        return buildString {
            appendLine("${journey.name} ($modeLabel)")
            appendLine("${resCtx.getString(R.string.metric_distance)}: ${Formatters.formatDistanceKm(journey.totalDistanceMeters)}")
            appendLine("${resCtx.getString(R.string.metric_total_duration)}: ${Formatters.formatDurationHms(journey.totalDurationMs)}")
            appendLine("${resCtx.getString(R.string.metric_moving_time)}: ${Formatters.formatDurationHms(journey.movingTimeMs)}")
            val hasMovingAverage = journey.totalDistanceMeters > 0.0 && journey.movingTimeMs > 1_000L
            appendLine("${resCtx.getString(R.string.metric_avg_speed_moving)}: ${Formatters.formatSpeedKmh(journey.averageSpeedMovingKmh.takeIf { hasMovingAverage }, resCtx.getString(R.string.unavailable))}${if (hasMovingAverage) " ${resCtx.getString(R.string.unit_kmh)}" else ""}")
            appendLine("${resCtx.getString(R.string.metric_max_speed)}: ${Formatters.formatSpeedKmh(journey.maxSpeedKmh.takeIf { it > 0.0 }, resCtx.getString(R.string.unavailable))}${if (journey.maxSpeedKmh > 0.0) " ${resCtx.getString(R.string.unit_kmh)}" else ""}")
            append("${resCtx.getString(R.string.metric_start_time)}: ${Formatters.formatDateTime(journey.startTimestampMs, locale)}")
        }
    }

    fun launchShareImageIntent(uri: Uri, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun launchShareTextIntent(text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun drawRouteOnAndroidCanvas(
        canvas: Canvas,
        rect: RectF,
        details: JourneyDetails,
        isDark: Boolean
    ) {
        val samples = details.recordedRouteSamples()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.parseColor("#161A22") else Color.parseColor("#F3F4F6")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.parseColor("#2D323E") else Color.parseColor("#D1D5DB")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(rect, 20f, 20f, bgPaint)
        canvas.drawRoundRect(rect, 20f, 20f, borderPaint)

        if (samples.isEmpty()) return

        val minLat = samples.minOf { it.latitude }
        val maxLat = samples.maxOf { it.latitude }
        val minLon = samples.minOf { it.longitude }
        val maxLon = samples.maxOf { it.longitude }
        val latSpan = max(maxLat - minLat, 0.0004)
        val lonSpan = max(maxLon - minLon, 0.0004)

        val pad = 32f
        val drawW = (rect.width() - pad * 2f).coerceAtLeast(10f)
        val drawH = (rect.height() - pad * 2f).coerceAtLeast(10f)

        val pts = samples.map { s ->
            val x = rect.left + pad + ((s.longitude - minLon) / lonSpan).toFloat() * drawW
            val y = rect.top + pad + (1f - ((s.latitude - minLat) / latSpan).toFloat()) * drawH
            x to y
        }

        if (pts.size >= 2) {
            val path = Path().apply {
                pts.forEachIndexed { index, point ->
                    val previous = samples.getOrNull(index - 1)
                    val gapBefore = details.hasRouteGapBefore(samples[index], previous)
                    if (index == 0 || gapBefore) moveTo(point.first, point.second)
                    else lineTo(point.first, point.second)
                }
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E53935")
                style = Paint.Style.STROKE
                strokeWidth = if (isDark) 8f else 4f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, linePaint)
        }

        val startDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#22C55E") }
        val endDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EF4444") }
        val radius = if (isDark) 11f else 6f
        canvas.drawCircle(pts.first().first, pts.first().second, radius, startDot)
        canvas.drawCircle(pts.last().first, pts.last().second, radius, endDot)
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun escapeCsv(input: String): String {
        val needsQuotes = input.contains(',') || input.contains('"') || input.contains('\n')
        val escaped = input.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }
}
