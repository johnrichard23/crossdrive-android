package com.crossdrivemissions.crossdrive.features.onboarding

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class OnboardingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun splashScreenShowsBrandLockup() {
        composeRule.setContent {
            CrossdriveTheme {
                SplashScreen()
            }
        }

        composeRule.onNodeWithContentDescription("CrossDrive Missions").assertIsDisplayed()
    }

    @Test
    fun onboardingSkipHasAccessibleTargetAndCompletes() {
        var completedCount = 0

        composeRule.setContent {
            CrossdriveTheme {
                OnboardingScreen(onComplete = { completedCount += 1 })
            }
        }

        composeRule.onNodeWithText("Bringing the gospel").assertIsDisplayed()
        composeRule.onNodeWithText("1 of 3").assertIsDisplayed()
        composeRule
            .onNodeWithText("Skip")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, completedCount)
    }

    @Test
    fun onboardingAdvancesThroughThreePagesAndCompletesOnFinalCta() {
        var completedCount = 0

        composeRule.setContent {
            CrossdriveTheme {
                OnboardingScreen(onComplete = { completedCount += 1 })
            }
        }

        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitForIdle()
        assertEquals(0, completedCount)
        composeRule.onNodeWithText("2 of 3").assertIsDisplayed()
        composeRule.onNodeWithText("Where the need is deepest").assertIsDisplayed()

        composeRule.onNodeWithText("Continue").performClick()
        composeRule.waitForIdle()
        assertEquals(0, completedCount)
        composeRule.onNodeWithText("3 of 3").assertIsDisplayed()
        composeRule.onNodeWithText("One trip at a time.").assertIsDisplayed()
        composeRule.onNodeWithText("Skip").assertDoesNotExist()

        composeRule
            .onNodeWithText("Show me the trips")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, completedCount)
    }
}
