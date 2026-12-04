package com.example

import com.example.model.JourneyStatus
import com.example.model.UserPreferences
import com.example.speech.shouldAnnounceMinuteUpdate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TtsAnnouncementPolicyTest {

    @Test
    fun pauseAnnouncementsRequireExplicitPreferenceForManualAndAutoPause() {
        val defaults = UserPreferences().copy(
            ttsEnabled = true,
            ttsSpeakOnPause = false
        )

        assertTrue(shouldAnnounceMinuteUpdate(defaults, JourneyStatus.TRACKING))
        assertFalse(shouldAnnounceMinuteUpdate(defaults, JourneyStatus.PAUSED_MANUAL))
        assertFalse(shouldAnnounceMinuteUpdate(defaults, JourneyStatus.PAUSED_AUTO))

        val pauseAnnouncementsEnabled = defaults.copy(ttsSpeakOnPause = true)
        assertTrue(shouldAnnounceMinuteUpdate(pauseAnnouncementsEnabled, JourneyStatus.PAUSED_MANUAL))
        assertTrue(shouldAnnounceMinuteUpdate(pauseAnnouncementsEnabled, JourneyStatus.PAUSED_AUTO))
    }

    @Test
    fun disabledTtsNeverAnnounces() {
        val preferences = UserPreferences().copy(
            ttsEnabled = false,
            ttsSpeakOnPause = true
        )

        assertFalse(shouldAnnounceMinuteUpdate(preferences, JourneyStatus.TRACKING))
        assertFalse(shouldAnnounceMinuteUpdate(preferences, JourneyStatus.PAUSED_AUTO))
    }
}
