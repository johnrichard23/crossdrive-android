package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventCover
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.EventLocation
import com.crossdrivemissions.crossdrive.models.EventMeetup
import com.crossdrivemissions.crossdrive.models.EventRegistration
import com.crossdrivemissions.crossdrive.models.EventRole
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.RegistrationStatus
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class EventDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersGuestSectionsBarAndAccessibleFloatingControls() {
        var registerClicked = false
        var mapClicked = false

        composeRule.setContent {
            CrossdriveTheme {
                EventDetailScreen(
                    state = EventDetailUiState(loadState = LoadState.Loaded(sampleDetail())),
                    source = EventDetailSource.Events,
                    onBack = {},
                    onRetry = {},
                    onShare = {},
                    onOpenLocation = { mapClicked = true },
                    onRegister = { registerClicked = true },
                    onOpenTrip = {},
                    onDismissToast = {},
                )
            }
        }

        composeRule
            .onNodeWithContentDescription("Back to Events")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeRule
            .onNodeWithContentDescription("Share this trip")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithText("Behia Mission Trip").assertIsDisplayed()
        composeRule.onNodeWithText("Where we're going").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Open in Maps").performScrollTo().performClick()
        assertTrue(mapClicked)

        composeRule.onNodeWithText("Why we go").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("What ₱1,500 covers").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Roles you can take").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("What to bring").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Register").assertHeightIsAtLeast(48.dp).performClick()
        assertTrue(registerClicked)
    }

    @Test
    fun rendersGoingStateMeetupAndWaiverWithOpenMyTripAction() {
        var openedTrip = false
        val going =
            sampleDetail(
                registration =
                    EventRegistration(
                        status = RegistrationStatus.Going,
                        waiverSigned = false,
                        isPaid = false,
                    ),
                meetup = EventMeetup("Magallanes port", "5:30 AM"),
            )

        composeRule.setContent {
            CrossdriveTheme {
                EventDetailScreen(
                    state =
                        EventDetailUiState(
                            loadState = LoadState.Loaded(going),
                            countdownLabel = "Starts in 16 days",
                        ),
                    source = EventDetailSource.Events,
                    onBack = {},
                    onRetry = {},
                    onShare = {},
                    onOpenLocation = {},
                    onRegister = {},
                    onOpenTrip = { openedTrip = true },
                    onDismissToast = {},
                )
            }
        }

        composeRule.onNodeWithText("Going").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Starts in 16 days").assertIsDisplayed()
        composeRule.onNodeWithText("Magallanes port").assertIsDisplayed()
        composeRule.onNodeWithText("Waiver not signed yet").assertIsDisplayed()
        composeRule.onNodeWithText("Open my trip").performClick()
        assertTrue(openedTrip)
    }

    @Test
    fun rendersFullWaitlistedAndClosedBarStates() {
        var state by mutableStateOf(EventDetailUiState(loadState = LoadState.Loaded(sampleDetail(isFull = true))))

        composeRule.setContent {
            CrossdriveTheme {
                EventDetailScreen(
                    state = state,
                    source = EventDetailSource.Events,
                    onBack = {},
                    onRetry = {},
                    onShare = {},
                    onOpenLocation = {},
                    onRegister = {},
                    onOpenTrip = {},
                    onDismissToast = {},
                )
            }
        }

        composeRule.onNodeWithText("Trip is full").assertIsDisplayed()
        composeRule.onNodeWithText("Join the waitlist").assertIsDisplayed()

        state =
            EventDetailUiState(
                loadState =
                    LoadState.Loaded(
                        sampleDetail(
                            registration =
                                EventRegistration(
                                    status = RegistrationStatus.Waitlisted,
                                    waiverSigned = false,
                                    isPaid = false,
                                ),
                        ),
                    ),
            )
        composeRule.waitForIdle()
        composeRule.onNodeWithText("You're on the waitlist").assertIsDisplayed()

        state = EventDetailUiState(loadState = LoadState.Loaded(sampleDetail(isClosed = true)))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Registration closed").assertIsDisplayed()
        composeRule.onNodeWithText("Register").assertDoesNotExist()
    }

    @Test
    fun rendersLoadingUnavailableErrorWithRetryAndOfflineStates() {
        var backCalled = false
        var retried = false
        var state by mutableStateOf(EventDetailUiState(loadState = LoadState.Loading))

        composeRule.setContent {
            CrossdriveTheme {
                EventDetailScreen(
                    state = state,
                    source = EventDetailSource.Events,
                    onBack = { backCalled = true },
                    onRetry = { retried = true },
                    onShare = {},
                    onOpenLocation = {},
                    onRegister = {},
                    onOpenTrip = {},
                    onDismissToast = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Loading content").assertIsDisplayed()

        state = EventDetailUiState(loadState = LoadState.Failed("404"), isUnavailable = true)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("This trip isn't available.").assertIsDisplayed()
        composeRule.onNodeWithText("See events").performClick()
        assertTrue(backCalled)

        state = EventDetailUiState(loadState = LoadState.Failed("500"), isUnavailable = false)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Something went wrong").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        assertTrue(retried)

        state = EventDetailUiState(loadState = LoadState.Offline)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No internet connection").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").assertIsDisplayed()
    }

    @Test
    fun rendersToastAboveBarAndDismissesWhenClicked() {
        var dismissed = false

        composeRule.setContent {
            CrossdriveTheme {
                EventDetailScreen(
                    state =
                        EventDetailUiState(
                            loadState = LoadState.Loaded(sampleDetail()),
                            toast = EventDetailToast.RegisterComingSoon,
                        ),
                    source = EventDetailSource.Events,
                    onBack = {},
                    onRetry = {},
                    onShare = {},
                    onOpenLocation = {},
                    onRegister = {},
                    onOpenTrip = {},
                    onDismissToast = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithText("Registration is coming in the next update.").assertIsDisplayed()
        composeRule.onNodeWithText("Register").assertIsDisplayed()
        composeRule
            .onNodeWithText("Dismiss")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(dismissed)
    }

    private fun sampleDetail(
        isFull: Boolean = false,
        isClosed: Boolean = false,
        registration: EventRegistration? = null,
        meetup: EventMeetup? = null,
    ): EventDetail =
        EventDetail(
            event =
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
                    registeredCount = if (isFull) 34 else 22,
                    isClosed = isClosed,
                    isFull = isFull,
                ),
            summary = "Many families here have not heard the good news about Jesus yet.",
            background = "Most families fish for a living.",
            photoUrls = emptyList(),
            roles = listOf(EventRole("kids", "Kids' camp", "Songs, stories and games", "kids", 3)),
            peopleCount = 1200,
            location = EventLocation("Bagatao Island", "Magallanes, Sorsogon", 12.8075, 123.8761),
            covers =
                listOf(
                    EventCover("boat", "Boat", "boat"),
                    EventCover("meals", "Meals", "meals"),
                ),
            notCovered = "fare to Magallanes",
            bringList = listOf("Bible and notebook"),
            registration = registration,
            meetup = meetup,
            waiver = null,
            pay = null,
        )
}
