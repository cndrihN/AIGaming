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
        composeRule.onNodeWithText("Sports").performClick()
        composeRule.onNodeWithText("36 supported sports and competitions").assertExists()
    }

    @Test
    fun strategiesScreenShowsResponsibleEducationalGuidance() {
        composeRule.onNodeWithText("Strategies").performClick()
        composeRule.onNodeWithText("Recommended Strategies").assertExists()
        composeRule.onNodeWithText("Responsible Betting").assertExists()
        composeRule.onNodeWithText("Never chase losses", substring = true).assertExists()
    }

    @Test
    fun statisticsScreenUsesRecordedPredictionHistory() {
        composeRule.onNodeWithText("Statistics").performClick()
        composeRule.onNodeWithText("Prediction accuracy").assertExists()
        composeRule.onNodeWithText("No sport-level model history yet").assertExists()
    }

    @Test
    fun settingsAreReachableFromToolbar() {
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Appearance").assertExists()
        composeRule.onNodeWithText("Data Preferences").assertExists()
    }
}
