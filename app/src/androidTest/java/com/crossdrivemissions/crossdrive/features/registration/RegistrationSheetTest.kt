package com.crossdrivemissions.crossdrive.features.registration

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.EventPay
import com.crossdrivemissions.crossdrive.models.EventRole
import com.crossdrivemissions.crossdrive.models.EventWaiver
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.RegistrationResult
import com.crossdrivemissions.crossdrive.models.RegistrationStatus
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class RegistrationSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersRoleStepAndDisablesFullTeam() {
        composeRule.setContent {
            CrossdriveTheme {
                RegistrationSheetBody(
                    state =
                        RegistrationUiState(
                            detail = sampleDetail(),
                            steps = RegistrationStep.stepsFor(EventKind.Trip),
                        ),
                    payState = null,
                    onAction = {},
                    onPayMarkSent = {},
                    onPayShowAgain = {},
                    onPayRevealGCash = {},
                    onPayCopied = {},
                    onPayDismissToast = {},
                    onClose = {},
                )
            }
        }

        composeRule.onNodeWithText("Join the trip").assertIsDisplayed()
        composeRule.onNodeWithText("How will you help?").assertIsDisplayed()
        composeRule.onNodeWithText("Wherever I'm needed").assertIsDisplayed()
        composeRule.onNodeWithText("Logistics").assertIsNotEnabled()
        composeRule.onNodeWithText("Continue").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun rendersWaiverAndLastSlotTakenRecovery() {
        var state by mutableStateOf(
            RegistrationUiState(
                detail = sampleDetail(),
                steps = RegistrationStep.stepsFor(EventKind.Trip),
                stepIndex = 2,
            ),
        )

        composeRule.setContent {
            CrossdriveTheme {
                RegistrationSheetBody(
                    state = state,
                    payState = null,
                    onAction = {},
                    onPayMarkSent = {},
                    onPayShowAgain = {},
                    onPayRevealGCash = {},
                    onPayCopied = {},
                    onPayDismissToast = {},
                    onClose = {},
                )
            }
        }

        composeRule.onNodeWithText("Sign with your full name").assertIsDisplayed()
        composeRule.onNodeWithText("Sample waiver text.").assertIsDisplayed()
        composeRule.onNodeWithText("Sign and continue").assertHeightIsAtLeast(48.dp)

        composeRule.runOnUiThread {
            state = state.copy(sendState = RegistrationSendState.LastSlotTaken)
        }
        composeRule.onNodeWithText("Sorry, the last slot was just taken").assertIsDisplayed()
        composeRule.onNodeWithText("Join the waiting list").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun rendersDetailsStepWithEmergencyCardAndHelperText() {
        composeRule.setContent {
            CrossdriveTheme {
                RegistrationSheetBody(
                    state =
                        RegistrationUiState(
                            detail = sampleDetail(),
                            steps = RegistrationStep.stepsFor(EventKind.Trip),
                            stepIndex = 1,
                        ),
                    payState = null,
                    onAction = {},
                    onPayMarkSent = {},
                    onPayShowAgain = {},
                    onPayRevealGCash = {},
                    onPayCopied = {},
                    onPayDismissToast = {},
                    onClose = {},
                )
            }
        }

        composeRule.onNodeWithText("How the coordinators reach you").assertIsDisplayed()
        composeRule
            .onNodeWithText("The coordinators text trip updates to this number.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("If something happens").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun rendersDoneAndPayTripScreenWithCopyableFields() {
        val result = RegistrationResult("reg-1", RegistrationStatus.Going, "BEHIA-4821", false)
        var regState by mutableStateOf(
            RegistrationUiState(
                detail = sampleDetail(),
                steps = RegistrationStep.stepsFor(EventKind.Trip),
                stepIndex = 3,
                result = result,
            ),
        )
        var payState by mutableStateOf(PayTripUiState(progress = PayProgress.ToPay))

        composeRule.setContent {
            CrossdriveTheme {
                RegistrationSheetBody(
                    state = regState,
                    payState = payState,
                    onAction = {},
                    onPayMarkSent = {},
                    onPayShowAgain = {},
                    onPayRevealGCash = {},
                    onPayCopied = {},
                    onPayDismissToast = {},
                    onClose = {},
                )
            }
        }

        composeRule.onNodeWithText("You're registered").assertIsDisplayed()
        composeRule.onNodeWithText("Your trip chat").assertIsDisplayed()
        composeRule.onNodeWithText("See how to pay").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Go to My trip").assertHeightIsAtLeast(48.dp)

        composeRule.runOnUiThread {
            regState = regState.copy(showPayScreen = true)
        }
        composeRule.onNodeWithText("Pay for the trip").assertIsDisplayed()
        composeRule.onNodeWithText("BEHIA-4821").assertIsDisplayed()
        composeRule.onNodeWithText("0917 000 0000").assertIsDisplayed()
        composeRule.onNodeWithText("I've sent it").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Pay later").assertHeightIsAtLeast(48.dp)

        composeRule.runOnUiThread {
            payState = payState.copy(progress = PayProgress.Sent)
        }
        composeRule.onNodeWithText("We got your note").assertIsDisplayed()
        val doneButtons = composeRule.onAllNodesWithText("Done")
        doneButtons.assertCountEquals(2)
        doneButtons.onLast().assertHeightIsAtLeast(48.dp)
    }

    private fun sampleDetail(): EventDetail =
        EventDetail(
            event =
                Event(
                    id = "behia-2026",
                    kind = EventKind.Trip,
                    title = "Behia Mission Trip",
                    place = "Bagatao Island",
                    startsAt = Instant.parse("2026-12-12T00:00:00Z"),
                    endsAt = Instant.parse("2026-12-14T00:00:00Z"),
                    travelTime = "1 hr by boat",
                    fee = Money(150_000, "PHP"),
                    capacity = 30,
                    registeredCount = 18,
                    isClosed = false,
                ),
            summary = "Summary",
            background = "Background",
            photoUrls = emptyList(),
            roles =
                listOf(
                    EventRole("cooking", "Cooking", "Cook meals", "cooking", 4),
                    EventRole("logistics", "Logistics", "Boats", "logistics", 0),
                ),
            peopleCount = 1200,
            location = null,
            covers = emptyList(),
            notCovered = null,
            bringList = emptyList(),
            registration = null,
            meetup = null,
            waiver = EventWaiver("Sample waiver text.", null),
            pay = EventPay(qrUrl = null, gcashNumber = "0917 000 0000"),
        )
}
