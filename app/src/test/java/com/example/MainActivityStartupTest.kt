package com.example

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityStartupTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app launches cleanly through splash onboarding home and all 15 screens`() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1500L)
        composeRule.waitForIdle()

        // Onboarding -> Skip -> Home
        composeRule.onNodeWithTag("onboarding_skip_button").performClick()
        composeRule.waitForIdle()

        // Home screen primary cards
        composeRule.onNodeWithTag("home_phone_mode_card").assertExists()
        composeRule.onNodeWithTag("home_external_mode_card").assertExists()

        // Phone Detection screen
        composeRule.onNodeWithTag("home_phone_mode_card").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("phone_calibrate_button"))
        composeRule.onNodeWithTag("phone_calibrate_button").assertExists()

        // External Detection screen
        composeRule.onNodeWithTag("bottom_nav_external_detection").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("external_start_stop_button"))
        composeRule.onNodeWithTag("external_start_stop_button").assertExists()

        // Meteorite Guide
        composeRule.onNodeWithTag("bottom_nav_meteorite_guide").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_meteorite_note_button").assertExists()

        // History
        composeRule.onNodeWithTag("bottom_nav_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_search_input").assertExists()

        // Home -> Device Connection -> Back
        composeRule.onNodeWithTag("bottom_nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("home_connection_tile"))
        composeRule.onNodeWithTag("home_connection_tile").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("bt_scan_button"))
        composeRule.onNodeWithTag("bt_scan_button").assertExists()
        composeRule.onNodeWithTag("topbar_back_button").performClick()
        composeRule.waitForIdle()

        // Home -> Device Profiles -> Back
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("home_profiles_tile"))
        composeRule.onNodeWithTag("home_profiles_tile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_profile_fab").assertExists()
        composeRule.onNodeWithTag("topbar_back_button").performClick()
        composeRule.waitForIdle()

        // Home -> Metal Analysis -> Back
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("home_analysis_tile"))
        composeRule.onNodeWithTag("home_analysis_tile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("topbar_back_button").performClick()
        composeRule.waitForIdle()

        // Home -> Calibration -> Back
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("home_calibration_tile"))
        composeRule.onNodeWithTag("home_calibration_tile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calibration_run_button").assertExists()
        composeRule.onNodeWithTag("topbar_back_button").performClick()
        composeRule.waitForIdle()

        // Home -> Settings -> Auth -> Back -> About -> Back -> Privacy
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("home_settings_button"))
        composeRule.onNodeWithTag("home_settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_sound_switch").assertExists()
        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("settings_account_button"))
        composeRule.onNodeWithTag("settings_account_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_username_input").assertExists()
        composeRule.onNodeWithTag("topbar_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("settings_about_button"))
        composeRule.onNodeWithTag("settings_about_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("topbar_back_button").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("settings_privacy_button"))
        composeRule.onNodeWithTag("settings_privacy_button").performClick()
        composeRule.waitForIdle()
    }
}
