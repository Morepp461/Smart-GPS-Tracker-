package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.TransportMode
import com.example.tracking.ActiveTrackingState
import com.example.ui.screens.HomeTrackingScreen
import com.example.ui.theme.SmartGpsTrackerTheme
import com.example.ui.theme.DarkTextPrimary
import com.example.ui.theme.LightTextPrimary
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `dark theme provides readable default content color`() {
        var observedColor: Color? = null
        composeRule.setContent {
            SmartGpsTrackerTheme(themeMode = AppThemeMode.DARK) {
                observedColor = LocalContentColor.current
            }
        }
        composeRule.waitForIdle()
        assertEquals(DarkTextPrimary, observedColor)
    }

    @Test
    fun `light theme provides readable default content color`() {
        var observedColor: Color? = null
        composeRule.setContent {
            SmartGpsTrackerTheme(themeMode = AppThemeMode.LIGHT) {
                observedColor = LocalContentColor.current
            }
        }
        composeRule.waitForIdle()
        assertEquals(LightTextPrimary, observedColor)
    }

    @Test
    fun `app name matches Smart GPS Tracker in English and Indonesian`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Smart GPS Tracker", context.getString(R.string.app_name))
        assertEquals("Walking", context.getString(R.string.mode_walking))

        val idConfig = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("id-ID"))
        }
        val idContext = context.createConfigurationContext(idConfig)
        assertEquals("Smart GPS Tracker", idContext.getString(R.string.app_name))
        assertEquals("Jalan Kaki", idContext.getString(R.string.mode_walking))
    }

    @Test
    fun `home tracking screen renders transport modes and active dashboard`() {
        var startedMode: TransportMode? = null
        composeRule.setContent {
            SmartGpsTrackerTheme {
                HomeTrackingScreen(
                    trackingState = ActiveTrackingState(isActive = false),
                    onStartJourney = { _, mode, _ -> startedMode = mode },
                    onPause = {},
                    onResume = {},
                    onStopConfirmed = {},
                    onSwitchMode = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mode_chip_train").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("start_journey_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `active tracking dashboard renders stopwatch distance and controls`() {
        composeRule.setContent {
            SmartGpsTrackerTheme {
                HomeTrackingScreen(
                    trackingState = ActiveTrackingState(
                        isActive = true,
                        journeyId = 1L,
                        status = com.example.model.JourneyStatus.TRACKING,
                        currentMode = TransportMode.BICYCLE,
                        totalDurationMs = 125_000L,
                        totalDistanceMeters = 1_250.0,
                        currentSpeedKmh = 21.4,
                        averageSpeedMovingKmh = 19.8,
                        maxSpeedKmh = 28.0
                    ),
                    onStartJourney = { _, _, _ -> },
                    onPause = {},
                    onResume = {},
                    onStopConfirmed = {},
                    onSwitchMode = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_stopwatch_text").assertIsDisplayed()
        composeRule.onNodeWithTag("live_distance_text").assertIsDisplayed()
        composeRule.onNodeWithTag("pause_resume_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("stop_journey_button").performScrollTo().assertIsDisplayed()
    }
}
