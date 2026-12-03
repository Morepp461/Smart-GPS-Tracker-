package com.example.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.model.JourneyStatus
import com.example.util.Formatters

class LargeTrackingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargeTrackingWidget()
}

class LargeTrackingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = WidgetUpdater.readSnapshot(context)
        val statusLabel = when {
            !snap.isActive -> context.getString(R.string.status_idle)
            snap.status == JourneyStatus.PAUSED_MANUAL -> context.getString(R.string.status_paused_manual)
            snap.status == JourneyStatus.PAUSED_AUTO -> context.getString(R.string.status_paused_auto)
            else -> context.getString(R.string.status_tracking)
        }
        val statusColor = when {
            !snap.isActive -> Color(0xFF9CA3AF)
            snap.status == JourneyStatus.TRACKING -> Color(0xFFE53935)
            else -> Color(0xFFF59E0B)
        }
        val unitKmh = context.getString(R.string.unit_kmh)
        val unavailable = context.getString(R.string.unavailable)
        val currentSpeedText = snap.currentSpeedKmh?.let { "${Formatters.formatSpeedKmh(it)} $unitKmh" } ?: unavailable
        val avgSpeedText = snap.averageSpeedKmh.takeIf { it > 0.0 }?.let { "${Formatters.formatSpeedKmh(it)} $unitKmh" } ?: unavailable

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFF12141A))
                    .clickable(actionStartActivity<MainActivity>())
                    .padding(14.dp)
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = context.getString(R.string.app_name),
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF9CA3AF)),
                                fontSize = 11.sp
                            )
                        )
                        Text(
                            text = statusLabel,
                            style = TextStyle(
                                color = ColorProvider(statusColor),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Button(
                        text = context.getString(R.string.widget_open),
                        onClick = actionStartActivity<MainActivity>(),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = ColorProvider(Color(0xFFE53935)),
                            contentColor = ColorProvider(Color.White)
                        )
                    )
                }

                Spacer(GlanceModifier.height(10.dp))

                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = context.getString(R.string.metric_total_duration),
                            style = TextStyle(color = ColorProvider(Color(0xFF9CA3AF)), fontSize = 10.sp)
                        )
                        Text(
                            text = Formatters.formatDurationHms(snap.totalDurationMs),
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = context.getString(R.string.metric_distance),
                            style = TextStyle(color = ColorProvider(Color(0xFF9CA3AF)), fontSize = 10.sp)
                        )
                        Text(
                            text = Formatters.formatDistanceKm(snap.totalDistanceMeters),
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(GlanceModifier.height(8.dp))

                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = context.getString(R.string.metric_current_speed),
                            style = TextStyle(color = ColorProvider(Color(0xFF9CA3AF)), fontSize = 10.sp)
                        )
                        Text(
                            text = currentSpeedText,
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFD1D5DB)),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = context.getString(R.string.metric_avg_speed),
                            style = TextStyle(color = ColorProvider(Color(0xFF9CA3AF)), fontSize = 10.sp)
                        )
                        Text(
                            text = avgSpeedText,
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFD1D5DB)),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}
