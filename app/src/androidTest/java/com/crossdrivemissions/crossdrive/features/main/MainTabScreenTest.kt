package com.crossdrivemissions.crossdrive.features.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MainTabScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersAllFiveTabsSwitchesContentAndHandlesReselectAndOfflineBanner() {
        var selected by mutableStateOf(MainTab.Home)
        var popCount by mutableIntStateOf(0)
        var offline by mutableStateOf(false)

        composeRule.setContent {
            CrossdriveTheme {
                MainTabScreen(
                    selectedTab = selected,
                    onSelectTab = { tapped ->
                        if (tapped == selected) {
                            popCount += 1
                        } else {
                            selected = tapped
                        }
                    },
                    isOffline = offline,
                    tabPopRootCounter = popCount,
                )
            }
        }

        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Events").assertIsDisplayed()
        composeRule.onNodeWithText("Ministries").assertIsDisplayed()
        composeRule.onNodeWithText("Pray").assertIsDisplayed()
        composeRule.onNodeWithText("Profile").assertIsDisplayed()
        composeRule.onNodeWithText("Welcome to Crossdrive").assertIsDisplayed()

        composeRule.onNodeWithText("Events").performClick()
        composeRule.onNodeWithText("No events yet").assertIsDisplayed()

        composeRule.onNodeWithText("Events").performClick()
        assertEquals(1, popCount)

        offline = true
        composeRule.waitForIdle()
        composeRule
            .onNodeWithText("You are offline. Saved trips still open; new changes wait for a connection.")
            .assertIsDisplayed()
    }
}
