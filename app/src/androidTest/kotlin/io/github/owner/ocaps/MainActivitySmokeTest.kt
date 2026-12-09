package io.github.owner.ocaps

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented smoke test verifying [MainActivity] launches cleanly, allows skipping or completing
 * onboarding, renders the main dashboard, and switches across all four primary tabs.
 */
@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivityLaunchesAndSwitchesTabs() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            val hasSkip = composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()
            val hasHome = composeRule.onAllNodesWithText("Ocaps Capsule").fetchSemanticsNodes().isNotEmpty()
            hasSkip || hasHome
        }

        if (composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip").performClick()
        }

        composeRule.onNodeWithText("Ocaps").assertIsDisplayed()
        composeRule.onNodeWithText("Timer").performClick()
        composeRule.onNodeWithText("Apps").performClick()
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Home").performClick()
        composeRule.onNodeWithText("Ocaps Capsule").assertIsDisplayed()
    }
}
