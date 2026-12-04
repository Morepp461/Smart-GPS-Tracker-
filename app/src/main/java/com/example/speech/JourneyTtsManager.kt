package com.example.speech

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.model.JourneyStatus
import com.example.model.TtsLanguage
import com.example.model.UserPreferences
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

enum class TtsEngineStatus {
    INITIALIZING,
    READY,
    LANGUAGE_UNAVAILABLE,
    ENGINE_UNAVAILABLE
}

internal fun shouldAnnounceMinuteUpdate(
    preferences: UserPreferences,
    status: JourneyStatus
): Boolean {
    if (!preferences.ttsEnabled) return false
    val isPaused = status == JourneyStatus.PAUSED_MANUAL || status == JourneyStatus.PAUSED_AUTO
    return !isPaused || preferences.ttsSpeakOnPause
}

class JourneyTtsManager(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private val isSpeakingAtom = AtomicBoolean(false)
    private var desiredLanguage: TtsLanguage = TtsLanguage.INDONESIAN

    private val _engineStatus = MutableStateFlow(TtsEngineStatus.INITIALIZING)
    val engineStatus: StateFlow<TtsEngineStatus> = _engineStatus.asStateFlow()

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext, this)
        }.onFailure {
            _engineStatus.value = TtsEngineStatus.ENGINE_UNAVAILABLE
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            _engineStatus.value = TtsEngineStatus.ENGINE_UNAVAILABLE
            return
        }
        runCatching {
            tts?.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                isSpeakingAtom.set(true)
            }

            override fun onDone(utteranceId: String?) {
                isSpeakingAtom.set(false)
            }

            @Deprecated("Deprecated in API 21")
            override fun onError(utteranceId: String?) {
                isSpeakingAtom.set(false)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                isSpeakingAtom.set(false)
            }
        })
        applyLanguage(desiredLanguage)
    }

    fun applyLanguage(language: TtsLanguage) {
        desiredLanguage = language
        val engine = tts ?: return
        val candidates = when (language) {
            TtsLanguage.INDONESIAN -> listOf(
                Locale.forLanguageTag("id-ID"),
                Locale("in", "ID"),
                Locale.forLanguageTag("id")
            )
            TtsLanguage.ENGLISH -> listOf(
                Locale.US,
                Locale.UK,
                Locale.ENGLISH
            )
        }
        var applied = false
        for (locale in candidates) {
            val result = runCatching { engine.setLanguage(locale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                applied = true
                break
            }
        }
        _engineStatus.value = if (applied) TtsEngineStatus.READY else TtsEngineStatus.LANGUAGE_UNAVAILABLE
    }

    fun announceMinuteUpdate(
        preferences: UserPreferences,
        status: JourneyStatus,
        totalDurationMs: Long,
        distanceMeters: Double,
        currentSpeedKmh: Double?,
        averageSpeedKmh: Double?
    ) {
        if (!shouldAnnounceMinuteUpdate(preferences, status)) return
        if (isAudioOutputBlocked()) return

        val engine = tts ?: return
        if (_engineStatus.value == TtsEngineStatus.ENGINE_UNAVAILABLE) return
        applyLanguage(preferences.ttsLanguage)
        if (_engineStatus.value != TtsEngineStatus.READY) return

        // Avoid overlapping speech
        if (isSpeakingAtom.get() || engine.isSpeaking) return

        val message = buildAnnouncementText(
            preferences = preferences,
            status = status,
            totalDurationMs = totalDurationMs,
            distanceMeters = distanceMeters,
            currentSpeedKmh = currentSpeedKmh,
            averageSpeedKmh = averageSpeedKmh
        )
        if (message.isBlank()) return

        speakSafely(message)
    }

    fun testVoice(language: TtsLanguage): Boolean {
        if (isAudioOutputBlocked()) return false
        val engine = tts ?: return false
        applyLanguage(language)
        if (_engineStatus.value != TtsEngineStatus.READY) return false

        val sample = if (language == TtsLanguage.INDONESIAN) {
            "Smart GPS Tracker siap memantau perjalanan Anda."
        } else {
            "Smart GPS Tracker voice updates are ready."
        }
        engine.stop()
        isSpeakingAtom.set(false)
        return speakSafely(sample)
    }

    fun buildAnnouncementText(
        preferences: UserPreferences,
        status: JourneyStatus,
        totalDurationMs: Long,
        distanceMeters: Double,
        currentSpeedKmh: Double?,
        averageSpeedKmh: Double?
    ): String {
        val isIndo = preferences.ttsLanguage == TtsLanguage.INDONESIAN
        val parts = mutableListOf<String>()

        if ((status == JourneyStatus.PAUSED_MANUAL || status == JourneyStatus.PAUSED_AUTO) && preferences.ttsSpeakOnPause) {
            parts += if (isIndo) {
                if (status == JourneyStatus.PAUSED_AUTO) "Perjalanan dijeda otomatis." else "Perjalanan sedang dijeda."
            } else {
                if (status == JourneyStatus.PAUSED_AUTO) "Journey is auto-paused." else "Journey is paused."
            }
        }

        if (preferences.ttsSpeakDuration) {
            val durWords = Formatters.formatSpokenDuration(totalDurationMs, isIndo)
            parts += if (isIndo) {
                "Perjalanan sudah berlangsung selama $durWords."
            } else {
                "Journey duration is $durWords."
            }
        }

        if (preferences.ttsSpeakDistance) {
            val distWords = Formatters.formatSpokenDecimal(distanceMeters / 1000.0, isIndo)
            parts += if (isIndo) {
                "Total jarak $distWords kilometer."
            } else {
                "Total distance is $distWords kilometers."
            }
        }

        if (preferences.ttsSpeakCurrentSpeed && currentSpeedKmh != null && status == JourneyStatus.TRACKING) {
            val rounded = currentSpeedKmh.roundToInt()
            val speedWords = if (isIndo) {
                Formatters.numberToIndonesianWords(rounded)
            } else {
                Formatters.numberToEnglishWords(rounded)
            }
            parts += if (isIndo) {
                "Kecepatan saat ini $speedWords kilometer per jam."
            } else {
                "Current speed is $speedWords kilometers per hour."
            }
        }

        if (preferences.ttsSpeakAverageSpeed && averageSpeedKmh != null) {
            val avgWords = Formatters.formatSpokenDecimal(averageSpeedKmh, isIndo)
            parts += if (isIndo) {
                "Kecepatan rata-rata $avgWords kilometer per jam."
            } else {
                "Average speed is $avgWords kilometers per hour."
            }
        }

        return parts.joinToString(" ")
    }

    private fun speakSafely(text: String): Boolean {
        val engine = tts ?: return false
        val params = Bundle()
        val utteranceId = UUID.randomUUID().toString()
        isSpeakingAtom.set(true)
        val res = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_ADD, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (res != TextToSpeech.SUCCESS) {
            isSpeakingAtom.set(false)
            return false
        }
        return true
    }

    private fun isAudioOutputBlocked(): Boolean {
        return isPhoneCallActive() || isMediaVolumeMuted() || isDoNotDisturbActive()
    }

    private fun isMediaVolumeMuted(): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return runCatching {
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) <= 0
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    private fun isDoNotDisturbActive(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return runCatching {
            notificationManager.isNotificationPolicyAccessGranted &&
                notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }.getOrDefault(false)
    }

    private fun isPhoneCallActive(): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return when (audioManager.mode) {
            AudioManager.MODE_IN_CALL,
            AudioManager.MODE_IN_COMMUNICATION,
            AudioManager.MODE_RINGTONE -> true
            else -> false
        }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
