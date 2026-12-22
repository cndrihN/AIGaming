package com.cndrih.aigaming

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertExists
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityComposeSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesWithFivePrimaryDestinations() {
        composeRule.onNodeWithText("AIGaming").assertExists()
        composeRule.onNodeWithText("Home").assertExists()
        composeRule.onNodeWithText("Sports").assertExists()
        composeRule.onNodeWithText("Predictions").assertExists()
        composeRule.onNodeWithText("Strategies").assertExists()
        composeRule.onNodeWithText("Statistics").assertExists()
    }

    @Test
    fun sportsCatalogueDisplaysAllSupportedCategories() {
        composeRule.onNodeWithContentDescription("Sports").performClick()
        composeRule.onNodeWithText("36 supported sports and competitions").assertExists()
    }

    @Test
    fun strategiesScreenShowsResponsibleEducationalGuidance() {
        composeRule.onNodeWithContentDescription("Strategies").performClick()
        composeRule.onNodeWithText("Recommended Strategies").assertExists()
        composeRule.onNodeWithText("AI Strategy Insights").assertExists()
    }

    @Test
    fun statisticsScreenUsesRecordedPredictionHistory() {
        composeRule.onNodeWithContentDescription("Statistics").performClick()
        composeRule.onNodeWithText("Prediction accuracy").assertExists()
        composeRule.onNodeWithText("7 days").assertExists()
    }

    @Test
    fun settingsAreReachableFromToolbar() {
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Appearance").assertExists()
        composeRule.onNodeWithText("Data Preferences").assertExists()
    }
}
