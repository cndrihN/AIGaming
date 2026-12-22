package com.cndrih.aigaming

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityComposeSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesWithPrimaryNavigation() {
        composeRule.onNodeWithText("AIGAMING").assertExists()
        composeRule.onNodeWithText("Home").assertExists()
        composeRule.onNodeWithText("Predict").assertExists()
    }

    @Test
    fun insightsNavigationRendersPerformanceCentre() {
        composeRule.onNodeWithText("Insights").performClick()
        composeRule.onNodeWithText("Performance centre").assertExists()
        composeRule.onNodeWithText("Recent scenarios").assertExists()
    }

    @Test
    fun settingsNavigationRendersAppearanceControls() {
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Dark theme").assertExists()
    }
}
