package com.jw.dailyledger

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun defaultsHomeAndNavigationOpensThreeTabs() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("onboarding_screen").fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithTag("currency_CNY").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("currency_CNY").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        val fullBarVisible = composeRule
            .onAllNodesWithTag("floating_bottom_bar")
            .fetchSemanticsNodes()
            .isNotEmpty()
        assertTrue(fullBarVisible)
        composeRule.onNodeWithTag("tab_home").assertIsSelected()
        composeRule.onNodeWithTag("bottom_bar_selection_lens").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithTag("record_button").fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithTag("amount_input").performTextInput("9")
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("record_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("floating_bottom_bar").fetchSemanticsNodes().isEmpty()
        }
        composeRule.activityRule.scenario.onActivity {
            it.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("floating_bottom_bar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tab_history").performClick()
        composeRule.onNodeWithTag("history_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_history").assertIsSelected()
        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("amount_input").performTextClearance()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("record_button").fetchSemanticsNodes().isEmpty()
        }

        repeat(8) {
            composeRule.onNodeWithTag("amount_input").performTextInput("1")
            composeRule.onNodeWithTag("profit_input").performTextInput("1")
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithTag("record_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("record_button").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                composeRule.onAllNodesWithTag("record_button").fetchSemanticsNodes().isEmpty()
            }
        }

        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("floating_bottom_bar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag("sale_row", useUnmergedTree = true)
            .onFirst()
            .performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("swipe_edit").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithTag("swipe_delete").onFirst().assertIsDisplayed()
        composeRule.onAllNodesWithTag("swipe_edit").onFirst().performClick()
        composeRule.onNodeWithTag("edit_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_cancel").performClick()
        assertTrue(
            composeRule.onAllNodesWithTag("edit_sheet").fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onAllNodesWithTag("sale_row", useUnmergedTree = true)
            .onFirst()
            .performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag("swipe_delete").onFirst().performClick()
        composeRule.onNodeWithTag("delete_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_cancel").performClick()
        assertTrue(
            composeRule.onAllNodesWithTag("delete_sheet").fetchSemanticsNodes().isEmpty(),
        )

        composeRule.onNodeWithTag("tab_history").performClick()
        composeRule.onNodeWithTag("history_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("next_date").assertIsNotEnabled()
        assertTrue(
            composeRule.onAllNodesWithTag("record_button").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithTag("amount_input").performTextInput("1")
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("record_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("补录").assertIsDisplayed()
        composeRule.onNodeWithTag("amount_input").performTextClearance()
        composeRule.activityRule.scenario.onActivity {
            it.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithTag("floating_bottom_bar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("date_picker_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("选择补录日期")
                .fetchSemanticsNodes()
                .any { it.boundsInRoot.height > 0f }
        }
        assertTrue(
            composeRule.onAllNodesWithTag("history_calendar").fetchSemanticsNodes().isNotEmpty(),
        )
        composeRule.onNodeWithText("选择补录日期").assertIsDisplayed()
        composeRule.onNodeWithText("最近可选").performClick()
        composeRule.onNodeWithTag("history_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("clear_today_button")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("clear_today_button").performClick()
        composeRule.onNodeWithTag("clear_today_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("0 笔").assertIsDisplayed()
    }
}
