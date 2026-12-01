package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class EventsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun filtersEventsAndSwitchesBetweenUpcomingAndMineScopes() {
        var state by mutableStateOf(EventsUiState(loadState = LoadState.Loaded(sampleEvents())))

        composeRule.setContent {
            CrossdriveTheme {
                EventsScreen(
                    state = state,
                    onSelectScope = { scope -> state = state.copy(scope = scope) },
                    onSelectKind = { kind -> state = state.copy(selectedKind = kind) },
                    onRefresh = {},
                    onRetry = {},
                    onDismissToast = { state = state.copy(toast = null) },
                    onEventClick = {},
                )
            }
        }

        composeRule.onNodeWithText("Behia Mission Trip").assertIsDisplayed()
        composeRule.onNodeWithText("Young Missionaries Camp").assertIsDisplayed()

        composeRule.onNodeWithText("Mission trips").assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithText("Behia Mission Trip").assertIsDisplayed()
        composeRule.onNodeWithText("Young Missionaries Camp").assertDoesNotExist()

        composeRule.onNodeWithText("Camps").performClick()
        composeRule.onNodeWithText("Young Missionaries Camp").assertIsDisplayed()
        composeRule.onNodeWithText("Behia Mission Trip").assertDoesNotExist()

        composeRule.onNodeWithText("My events").performClick()
        composeRule.onNodeWithText("No saved events yet").assertIsDisplayed()
        composeRule.onNodeWithText("See open events").performClick()
        composeRule.onNodeWithText("Young Missionaries Camp").assertIsDisplayed()
    }

    @Test
    fun rendersLoadingErrorWithRetryAndOfflineStates() {
        var retried = false
        var state by mutableStateOf(EventsUiState(loadState = LoadState.Loading))

        composeRule.setContent {
            CrossdriveTheme {
                EventsScreen(
                    state = state,
                    onSelectScope = {},
                    onSelectKind = {},
                    onRefresh = {},
                    onRetry = { retried = true },
                    onDismissToast = {},
                    onEventClick = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Loading content").assertIsDisplayed()

        state = EventsUiState(loadState = LoadState.Failed("Error"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Something went wrong").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        assertTrue(retried)

        state = EventsUiState(loadState = LoadState.Offline)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No internet connection").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").assertIsDisplayed()
    }

    @Test
    fun rendersEmptyFilteredEmptyAndToastWithDismiss() {
        var state by mutableStateOf(EventsUiState(loadState = LoadState.Loaded(emptyList())))

        composeRule.setContent {
            CrossdriveTheme {
                EventsScreen(
                    state = state,
                    onSelectScope = {},
                    onSelectKind = { kind -> state = state.copy(selectedKind = kind) },
                    onRefresh = {},
                    onRetry = {},
                    onDismissToast = { state = state.copy(toast = null) },
                    onEventClick = { state = state.copy(toast = EventsToast.DetailComingSoon) },
                )
            }
        }

        composeRule.onNodeWithText("No events yet.").assertIsDisplayed()
        composeRule.onNodeWithText("The next one will show here.").assertIsDisplayed()

        state = EventsUiState(loadState = LoadState.Loaded(listOf(sampleEvents().first())))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Camps").performClick()
        composeRule.onNodeWithText("Nothing here yet.").assertIsDisplayed()
        composeRule.onNodeWithText("No events of this kind right now.").assertIsDisplayed()

        composeRule.onNodeWithText("All").performClick()
        composeRule.onNodeWithText("Behia Mission Trip").performClick()
        composeRule.onNodeWithText("Trip detail is coming in the next update.").assertIsDisplayed()
        composeRule.onNodeWithText("Dismiss").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Trip detail is coming in the next update.").assertDoesNotExist()
    }

    private fun sampleEvents(): List<Event> =
        listOf(
            Event(
                id = "behia",
                kind = EventKind.Trip,
                title = "Behia Mission Trip",
                place = "Bagatao Island",
                startsAt = Instant.parse("2026-12-11T22:00:00Z"),
                endsAt = Instant.parse("2026-12-14T10:00:00Z"),
                travelTime = "1 hr by boat",
                fee = Money(150_000L),
                capacity = 34,
                registeredCount = 22,
                isClosed = false,
            ),
            Event(
                id = "camp-feb",
                kind = EventKind.Camp,
                title = "Young Missionaries Camp",
                place = "Venue to be announced",
                startsAt = Instant.parse("2027-02-19T22:00:00Z"),
                endsAt = Instant.parse("2027-02-22T04:00:00Z"),
                travelTime = null,
                fee = Money(100_000L),
                capacity = 30,
                registeredCount = 12,
                isClosed = false,
            ),
        )
}
