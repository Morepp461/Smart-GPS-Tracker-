package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
  @Test
  fun useAppContext() {
    // Context of the app under test.
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
  }
  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun mainActivityLaunchesWithoutCrashing() {
    assertFalse(composeTestRule.activity.isFinishing)
  }

  @Test
  fun changingThemeAndLanguageRepeatedlyCanReturnToHome() {
    composeTestRule.onNodeWithTag("nav_settings").performClick()
    composeTestRule.waitForIdle()

    // Force a known starting locale so this verifies a real resource configuration change.
    composeTestRule.onNodeWithTag("lang_indonesian_option").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("Tampilan & Bahasa").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("Tampilan & Bahasa").assertIsDisplayed()

    composeTestRule.onNodeWithTag("theme_dark_option").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("lang_english_option").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("Appearance & Language").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("Appearance & Language").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_home").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("start_journey_button").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_settings").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_light_option").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("lang_indonesian_option").performClick()
    composeTestRule.waitUntil(5_000) {
      composeTestRule.onAllNodesWithText("Tampilan & Bahasa").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("Tampilan & Bahasa").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_home").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("start_journey_button").assertIsDisplayed()

    // Restore defaults so the test does not leak preferences into other tests.
    composeTestRule.onNodeWithTag("nav_settings").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("theme_system_option").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("lang_system_option").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_home").performClick()
    composeTestRule.waitForIdle()

    assertFalse(composeTestRule.activity.isFinishing)
  }
}
