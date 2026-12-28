package com.cndrih.aigaming

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SportsAppUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeShowsOnlySupportedSportsAndBottomNavigation() {
        composeRule.onNodeWithText("AI Sports").assertIsDisplayed()
        composeRule.onNodeWithText("Today's predictions").assertIsDisplayed()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Stats").assertIsDisplayed()
        composeRule.onNodeWithText("Strategies").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Basketball").assertDoesNotExist()
    }

    @Test
    fun bottomNavigationOpensStatsAndStrategies() {
        composeRule.onNodeWithText("Stats").performClick()
        composeRule.onNodeWithText("Stats & Analytics").assertIsDisplayed()

        composeRule.onNodeWithText("Strategies").performClick()
        composeRule.onNodeWithText("Betting Strategies").assertIsDisplayed()
    }

    @Test
    fun settingsScreenRendersPersistentPreferences() {
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Prediction notifications").assertIsDisplayed()
        composeRule.onNodeWithText("Always enabled").assertIsDisplayed()
    }
}
