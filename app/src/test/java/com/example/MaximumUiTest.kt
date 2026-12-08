package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MaximumUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForTag(tag: String, timeoutMillis: Long = 15_000L) {
        composeRule.waitUntil(timeoutMillis = timeoutMillis) {
            composeRule.onAllNodesWithTag(tag)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun onboarding_skip_and_bottomNavigation_acrossAllFiveTabs() {
        // Wait until either Onboarding or Home has settled after DataStore initial read
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("daily_checkin_card").fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("onboarding_skip_button").performClick()
        }

        // Wait for async DataStore write to transition from Onboarding to Home
        waitForTag("daily_checkin_card", timeoutMillis = 15_000L)
        composeRule.onNodeWithTag("daily_checkin_card").assertIsDisplayed()

        // Verify Timeline and NLP quick bar exist on V2 Home
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("vertical_day_timeline"))
        composeRule.onNodeWithTag("vertical_day_timeline").assertIsDisplayed()

        // Navigate across all 5 main tabs
        composeRule.onNodeWithTag("nav_tab_goals").performClick()
        waitForTag("add_goal_button")
        composeRule.onNodeWithTag("add_goal_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_coach").performClick()
        waitForTag("coach_message_input")
        composeRule.onNodeWithTag("coach_message_input").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_performance").performClick()
        waitForTag("open_daily_summary_button")
        composeRule.onNodeWithTag("open_daily_summary_button").assertIsDisplayed()

        // Open End-of-Day Review screen and return cleanly via BackHandler
        composeRule.onNodeWithTag("progress_open_day_review_button").performClick()
        waitForTag("day_review_screen")
        composeRule.onNodeWithTag("day_review_screen").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity {
            it.onBackPressedDispatcher.onBackPressed()
        }
        waitForTag("open_daily_summary_button")

        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        waitForTag("open_settings_button")
        composeRule.onNodeWithTag("open_settings_button").assertIsDisplayed()

        // Navigate back to Home, scroll to Daily 3 Future slot, and add an action
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        waitForTag("home_lazy_column")
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("daily3_slot_future"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("daily3_slot_future").performClick()

        waitForTag("task_title_input")
        composeRule.onNodeWithTag("task_title_input").performTextInput("קריאת 10 עמודים")
        composeRule.onNodeWithTag("confirm_add_task_button").performClick()

        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithText("קריאת 10 עמודים").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasText("קריאת 10 עמודים"))
        composeRule.onNodeWithText("קריאת 10 עמודים").assertIsDisplayed()
    }
}
