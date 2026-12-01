package com.crossdrivemissions.crossdrive.components

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CDStatePanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingStateDisplaysAccessibleSkeleton() {
        composeRule.setContent {
            CrossdriveTheme {
                CDStatePanel(state = DataStateUi.Loading)
            }
        }

        composeRule.onNodeWithContentDescription("Loading content").assertIsDisplayed()
    }

    @Test
    fun errorStateDisplaysRetryButtonWithMinimum48dpTouchTarget() {
        var retried = false
        composeRule.setContent {
            CrossdriveTheme {
                CDStatePanel(
                    state =
                        DataStateUi.Error(
                            title = "Something went wrong",
                            body = "Check your connection and try again.",
                            retryLabel = "Try again",
                            onRetry = { retried = true },
                        ),
                )
            }
        }

        composeRule.onNodeWithText("Something went wrong").assertIsDisplayed()
        composeRule
            .onNodeWithText("Try again")
            .assertIsDisplayed()
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(retried)
    }
}
