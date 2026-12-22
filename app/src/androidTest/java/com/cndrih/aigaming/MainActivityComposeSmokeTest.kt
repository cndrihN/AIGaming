package com.cndrih.aigaming

import androidx.test.ext.junit.runners.AndroidJUnit4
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
        composeRule.onNodeWithText("Racing").assertExists()
        composeRule.onNodeWithText("Insights").assertExists()
    }

    @Test
    fun insightsNavigationRendersStrategyHub() {
        composeRule.onNodeWithText("Insights").performClick()
        composeRule.onNodeWithText("Performance centre").assertExists()
        composeRule.onNodeWithText("Strategy notes").assertExists()
    }

    @Test
    fun racingNavigationRendersNextToJump() {
        composeRule.onNodeWithText("Racing").performClick()
        composeRule.onNodeWithText("NEXT TO JUMP").assertExists()
    }

    @Test
    fun statisticalLabToggleRendersPredictionWorkspace() {
        composeRule.onNodeWithText("Open Statistical Prediction Lab  ›").performClick()
        composeRule.onNodeWithText("AIGAMING").assertExists()
        composeRule.onNodeWithText("Predict").assertExists()
    }
}
