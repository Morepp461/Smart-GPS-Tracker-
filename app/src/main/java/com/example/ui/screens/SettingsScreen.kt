package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.GpsProfile
import com.example.model.NotificationInterval
import com.example.model.TtsLanguage
import com.example.model.UserPreferences
import com.example.speech.TtsEngineStatus
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.SignalGreen

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    ttsStatus: TtsEngineStatus,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onGpsProfileChange: (GpsProfile) -> Unit,
    onNotificationIntervalChange: (NotificationInterval) -> Unit,
    onAutoPauseChange: (Boolean) -> Unit,
    onAutoResumeChange: (Boolean) -> Unit,
    onTtsEnabledChange: (Boolean) -> Unit,
    onTtsLanguageChange: (TtsLanguage) -> Unit,
    onTtsSpeakDurationChange: (Boolean) -> Unit,
    onTtsSpeakDistanceChange: (Boolean) -> Unit,
    onTtsSpeakCurrentSpeedChange: (Boolean) -> Unit,
    onTtsSpeakAvgSpeedChange: (Boolean) -> Unit,
    onTtsSpeakOnPauseChange: (Boolean) -> Unit,
    onTestVoice: (TtsLanguage) -> Boolean,
    onDeleteAllData: (onResult: (Result<Unit>) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Appearance & Language
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.section_appearance),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.setting_language), style = MaterialTheme.typography.labelLarge)
                RadioOptionRow(
                    label = stringResource(R.string.lang_system),
                    selected = preferences.language == AppLanguage.SYSTEM,
                    onClick = { onLanguageChange(AppLanguage.SYSTEM) },
                    testTag = "lang_system_option"
                )
                RadioOptionRow(
                    label = stringResource(R.string.lang_indonesian),
                    selected = preferences.language == AppLanguage.INDONESIAN,
                    onClick = { onLanguageChange(AppLanguage.INDONESIAN) },
                    testTag = "lang_indonesian_option"
                )
                RadioOptionRow(
                    label = stringResource(R.string.lang_english),
                    selected = preferences.language == AppLanguage.ENGLISH,
                    onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                    testTag = "lang_english_option"
                )

                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.setting_theme), style = MaterialTheme.typography.labelLarge)
                RadioOptionRow(
                    label = stringResource(R.string.theme_system),
                    selected = preferences.themeMode == AppThemeMode.SYSTEM,
                    onClick = { onThemeChange(AppThemeMode.SYSTEM) },
                    testTag = "theme_system_option"
                )
                RadioOptionRow(
                    label = stringResource(R.string.theme_light),
                    selected = preferences.themeMode == AppThemeMode.LIGHT,
                    onClick = { onThemeChange(AppThemeMode.LIGHT) },
                    testTag = "theme_light_option"
                )
                RadioOptionRow(
                    label = stringResource(R.string.theme_dark),
                    selected = preferences.themeMode == AppThemeMode.DARK,
                    onClick = { onThemeChange(AppThemeMode.DARK) },
                    testTag = "theme_dark_option"
                )
            }

            // GPS & Auto Pause/Resume
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.section_gps),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.setting_gps_profile), style = MaterialTheme.typography.labelLarge)
                RadioOptionRow(
                    label = stringResource(R.string.gps_profile_balanced),
                    subtitle = stringResource(R.string.gps_profile_balanced_desc),
                    selected = preferences.gpsProfile == GpsProfile.BALANCED,
                    onClick = { onGpsProfileChange(GpsProfile.BALANCED) },
                    testTag = "gps_balanced_option"
                )
                RadioOptionRow(
                    label = stringResource(R.string.gps_profile_high),
                    subtitle = stringResource(R.string.gps_profile_high_desc),
                    selected = preferences.gpsProfile == GpsProfile.HIGH_ACCURACY,
                    onClick = { onGpsProfileChange(GpsProfile.HIGH_ACCURACY) },
                    testTag = "gps_high_option"
                )

                Spacer(Modifier.height(8.dp))
                SwitchSettingRow(
                    title = stringResource(R.string.setting_auto_pause),
                    subtitle = stringResource(R.string.setting_auto_pause_desc),
                    checked = preferences.autoPauseEnabled,
                    onCheckedChange = onAutoPauseChange,
                    testTag = "switch_auto_pause"
                )
                SwitchSettingRow(
                    title = stringResource(R.string.setting_auto_resume),
                    subtitle = stringResource(R.string.setting_auto_resume_desc),
                    checked = preferences.autoResumeEnabled,
                    onCheckedChange = onAutoResumeChange,
                    testTag = "switch_auto_resume"
                )
            }

            // Tracking notification frequency
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.section_notification),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.setting_notification_interval),
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = stringResource(R.string.setting_notification_interval_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                RadioOptionRow(
                    label = stringResource(R.string.notification_interval_1_minute),
                    selected = preferences.notificationInterval == NotificationInterval.ONE_MINUTE,
                    onClick = { onNotificationIntervalChange(NotificationInterval.ONE_MINUTE) },
                    testTag = "notification_interval_1"
                )
                RadioOptionRow(
                    label = stringResource(R.string.notification_interval_5_minutes),
                    selected = preferences.notificationInterval == NotificationInterval.FIVE_MINUTES,
                    onClick = { onNotificationIntervalChange(NotificationInterval.FIVE_MINUTES) },
                    testTag = "notification_interval_5"
                )
                RadioOptionRow(
                    label = stringResource(R.string.notification_interval_10_minutes),
                    selected = preferences.notificationInterval == NotificationInterval.TEN_MINUTES,
                    onClick = { onNotificationIntervalChange(NotificationInterval.TEN_MINUTES) },
                    testTag = "notification_interval_10"
                )
                RadioOptionRow(
                    label = stringResource(R.string.notification_interval_30_minutes),
                    selected = preferences.notificationInterval == NotificationInterval.THIRTY_MINUTES,
                    onClick = { onNotificationIntervalChange(NotificationInterval.THIRTY_MINUTES) },
                    testTag = "notification_interval_30"
                )
                RadioOptionRow(
                    label = stringResource(R.string.notification_interval_1_hour),
                    selected = preferences.notificationInterval == NotificationInterval.ONE_HOUR,
                    onClick = { onNotificationIntervalChange(NotificationInterval.ONE_HOUR) },
                    testTag = "notification_interval_60"
                )
            }

            // TTS
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.section_tts),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                SwitchSettingRow(
                    title = stringResource(R.string.setting_tts_enable),
                    checked = preferences.ttsEnabled,
                    onCheckedChange = onTtsEnabledChange,
                    testTag = "switch_tts_enabled"
                )

                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.setting_tts_language), style = MaterialTheme.typography.labelLarge)
                RadioOptionRow(
                    label = stringResource(R.string.lang_indonesian),
                    selected = preferences.ttsLanguage == TtsLanguage.INDONESIAN,
                    onClick = { onTtsLanguageChange(TtsLanguage.INDONESIAN) },
                    testTag = "tts_lang_id"
                )
                RadioOptionRow(
                    label = stringResource(R.string.lang_english),
                    selected = preferences.ttsLanguage == TtsLanguage.ENGLISH,
                    onClick = { onTtsLanguageChange(TtsLanguage.ENGLISH) },
                    testTag = "tts_lang_en"
                )

                SwitchSettingRow(
                    title = stringResource(R.string.tts_speak_duration),
                    checked = preferences.ttsSpeakDuration,
                    onCheckedChange = onTtsSpeakDurationChange
                )
                SwitchSettingRow(
                    title = stringResource(R.string.tts_speak_distance),
                    checked = preferences.ttsSpeakDistance,
                    onCheckedChange = onTtsSpeakDistanceChange
                )
                SwitchSettingRow(
                    title = stringResource(R.string.tts_speak_current_speed),
                    checked = preferences.ttsSpeakCurrentSpeed,
                    onCheckedChange = onTtsSpeakCurrentSpeedChange
                )
                SwitchSettingRow(
                    title = stringResource(R.string.tts_speak_avg_speed),
                    checked = preferences.ttsSpeakAverageSpeed,
                    onCheckedChange = onTtsSpeakAvgSpeedChange
                )
                SwitchSettingRow(
                    title = stringResource(R.string.tts_speak_on_pause),
                    checked = preferences.ttsSpeakOnPause,
                    onCheckedChange = onTtsSpeakOnPauseChange
                )

                Spacer(Modifier.height(8.dp))
                val ttsStatusText = if (ttsStatus == TtsEngineStatus.READY) {
                    stringResource(R.string.tts_status_ready)
                } else {
                    stringResource(R.string.tts_status_unavailable)
                }
                Text(
                    text = ttsStatusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ttsStatus == TtsEngineStatus.READY) SignalGreen else MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = {
                        val ok = onTestVoice(preferences.ttsLanguage)
                        if (!ok) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.tts_status_unavailable),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.testTag("tts_test_voice_button")
                ) {
                    Icon(Icons.Filled.RecordVoiceOver, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.tts_test_voice))
                }
            }

            // Privacy & Device Reliability
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.section_privacy_device),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = SignalGreen)
                    Text(
                        text = stringResource(R.string.privacy_notice),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.BatteryAlert, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.battery_optimization_title),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = stringResource(R.string.battery_optimization_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        runCatching { context.startActivity(intent) }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                )
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.open_battery_settings))
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = { showDeleteAllDialog = true },
                    modifier = Modifier.testTag("delete_all_data_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.delete_all_data))
                }
            }

            Text(
                text = "${stringResource(R.string.app_name)} • ${stringResource(R.string.developer_credit)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text(stringResource(R.string.delete_all_data)) },
            text = { Text(stringResource(R.string.delete_all_confirm)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteAllDialog = false
                        onDeleteAllData { result ->
                            val message = if (result.isSuccess) {
                                R.string.data_deleted
                            } else {
                                R.string.data_delete_failed
                            }
                            Toast.makeText(context, context.getString(message), Toast.LENGTH_LONG).show()
                        }
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun RadioOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(6.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
