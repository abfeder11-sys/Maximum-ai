package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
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
@Config(sdk = [36])
class MaximumUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboarding_skip_and_bottomNavigation_acrossAllFiveTabs() {
        // First launch shows Onboarding
        if (composeRule.onAllNodesWithTag("onboarding_skip_button").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("onboarding_skip_button").performClick()
            composeRule.waitForIdle()
        }

        // Verify Home screen rendered
        composeRule.onNodeWithTag("daily_checkin_card").assertIsDisplayed()

        // Navigate across all 5 main tabs
        composeRule.onNodeWithTag("nav_tab_goals").performClick()
        composeRule.onNodeWithTag("add_goal_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_coach").performClick()
        composeRule.onNodeWithTag("coach_message_input").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_performance").performClick()
        composeRule.onNodeWithTag("open_daily_summary_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_profile").performClick()
        composeRule.onNodeWithTag("open_settings_button").assertIsDisplayed()

        // Navigate back to Home, scroll to Daily 3 Future slot, and add an action
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("daily3_slot_future"))
        composeRule.onNodeWithTag("daily3_slot_future").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("task_title_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("task_title_input").performTextInput("קריאת 10 עמודים")
        composeRule.onNodeWithTag("confirm_add_task_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("קריאת 10 עמודים").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("קריאת 10 עמודים").assertIsDisplayed()
    }
}
