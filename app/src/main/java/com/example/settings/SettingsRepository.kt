package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.GpsProfile
import com.example.model.NotificationInterval
import com.example.model.TtsLanguage
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_gps_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GPS_PROFILE = stringPreferencesKey("gps_profile")
        val NOTIFICATION_INTERVAL = stringPreferencesKey("notification_interval")
        val AUTO_PAUSE = booleanPreferencesKey("auto_pause_enabled")
        val AUTO_RESUME = booleanPreferencesKey("auto_resume_enabled")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val TTS_LANGUAGE = stringPreferencesKey("tts_language")
        val TTS_SPEAK_DURATION = booleanPreferencesKey("tts_speak_duration")
        val TTS_SPEAK_DISTANCE = booleanPreferencesKey("tts_speak_distance")
        val TTS_SPEAK_CURRENT_SPEED = booleanPreferencesKey("tts_speak_current_speed")
        val TTS_SPEAK_AVERAGE_SPEED = booleanPreferencesKey("tts_speak_average_speed")
        val TTS_SPEAK_ON_PAUSE = booleanPreferencesKey("tts_speak_on_pause")
        val ACTIVE_JOURNEY_ID = longPreferencesKey("active_journey_id")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.SYSTEM,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.SYSTEM,
            gpsProfile = prefs[Keys.GPS_PROFILE]?.let { runCatching { GpsProfile.valueOf(it) }.getOrNull() }
                ?: GpsProfile.BALANCED,
            notificationInterval = prefs[Keys.NOTIFICATION_INTERVAL]?.let { runCatching { NotificationInterval.valueOf(it) }.getOrNull() }
                ?: NotificationInterval.ONE_MINUTE,
            autoPauseEnabled = prefs[Keys.AUTO_PAUSE] ?: true,
            autoResumeEnabled = prefs[Keys.AUTO_RESUME] ?: true,
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: false,
            ttsLanguage = prefs[Keys.TTS_LANGUAGE]?.let { runCatching { TtsLanguage.valueOf(it) }.getOrNull() }
                ?: TtsLanguage.INDONESIAN,
            ttsSpeakDuration = prefs[Keys.TTS_SPEAK_DURATION] ?: true,
            ttsSpeakDistance = prefs[Keys.TTS_SPEAK_DISTANCE] ?: true,
            ttsSpeakCurrentSpeed = prefs[Keys.TTS_SPEAK_CURRENT_SPEED] ?: true,
            ttsSpeakAverageSpeed = prefs[Keys.TTS_SPEAK_AVERAGE_SPEED] ?: false,
            ttsSpeakOnPause = prefs[Keys.TTS_SPEAK_ON_PAUSE] ?: false
        )
    }

    val activeJourneyIdFlow: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_JOURNEY_ID]?.takeIf { it > 0L }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(themeMode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun setGpsProfile(profile: GpsProfile) {
        context.dataStore.edit { it[Keys.GPS_PROFILE] = profile.name }
    }

    suspend fun setNotificationInterval(interval: NotificationInterval) {
        context.dataStore.edit { it[Keys.NOTIFICATION_INTERVAL] = interval.name }
    }

    suspend fun setAutoPauseEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PAUSE] = enabled }
    }

    suspend fun setAutoResumeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RESUME] = enabled }
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_ENABLED] = enabled }
    }

    suspend fun setTtsLanguage(language: TtsLanguage) {
        context.dataStore.edit { it[Keys.TTS_LANGUAGE] = language.name }
    }

    suspend fun setTtsSpeakDuration(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_SPEAK_DURATION] = enabled }
    }

    suspend fun setTtsSpeakDistance(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_SPEAK_DISTANCE] = enabled }
    }

    suspend fun setTtsSpeakCurrentSpeed(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_SPEAK_CURRENT_SPEED] = enabled }
    }

    suspend fun setTtsSpeakAverageSpeed(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_SPEAK_AVERAGE_SPEED] = enabled }
    }

    suspend fun setTtsSpeakOnPause(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_SPEAK_ON_PAUSE] = enabled }
    }

    suspend fun setActiveJourneyId(journeyId: Long?) {
        context.dataStore.edit {
            if (journeyId == null || journeyId <= 0L) {
                it.remove(Keys.ACTIVE_JOURNEY_ID)
            } else {
                it[Keys.ACTIVE_JOURNEY_ID] = journeyId
            }
        }
    }
}
