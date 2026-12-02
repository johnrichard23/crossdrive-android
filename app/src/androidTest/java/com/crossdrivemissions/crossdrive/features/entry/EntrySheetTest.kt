package com.crossdrivemissions.crossdrive.features.entry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EntrySheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersEmailStepWithTripChipAndAccessibleTouchTargets() {
        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state = EntryUiState(),
                    trip = sampleTrip(),
                    onDismiss = {},
                    onEmailChanged = {},
                    onPasswordChanged = {},
                    onTogglePasswordVisibility = {},
                    onSubmitEmail = {},
                    onBackToEmail = {},
                    onSubmitPassword = {},
                    onCreateAccount = {},
                    onForgotPassword = {},
                    onDismissToast = {},
                )
            }
        }

        composeRule.onNodeWithText("Sign in").assertIsDisplayed()
        composeRule.onNodeWithText("Behia Mission Trip").assertIsDisplayed()
        composeRule.onNodeWithText("One more step before you register for Behia Mission Trip.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Continue").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Create an account").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Cancel").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun showsValidationErrorOnEmptyEmailThenAdvancesToPasswordStep() {
        var state by mutableStateOf(EntryUiState())

        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state = state,
                    trip = null,
                    onDismiss = {},
                    onEmailChanged = { state = state.copy(email = it, emailError = null) },
                    onPasswordChanged = { state = state.copy(password = it) },
                    onTogglePasswordVisibility = {
                        state = state.copy(passwordVisible = !state.passwordVisible)
                    },
                    onSubmitEmail = {
                        val error = EntryValidation.validateEmail(state.email)
                        state =
                            if (error != null) {
                                state.copy(emailError = error)
                            } else {
                                state.copy(step = EntryStep.Password, emailError = null)
                            }
                    },
                    onBackToEmail = { state = state.copy(step = EntryStep.Email) },
                    onSubmitPassword = {},
                    onCreateAccount = {},
                    onForgotPassword = {},
                    onDismissToast = {},
                )
            }
        }

        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Enter your email address.").assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performTextInput("joshua@example.com")
        composeRule.onNodeWithText("Continue").performClick()

        composeRule.onNodeWithText("Welcome back").assertIsDisplayed()
        composeRule.onNodeWithText("Enter your password for joshua@example.com.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Show").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun togglesPasswordVisibilityAndRendersInvalidCredentialsAndLockoutCallouts() {
        var state by mutableStateOf(
            EntryUiState(
                step = EntryStep.Password,
                email = "joshua@example.com",
                showInvalidCredentials = true,
            ),
        )

        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state = state,
                    trip = null,
                    onDismiss = {},
                    onEmailChanged = {},
                    onPasswordChanged = { state = state.copy(password = it) },
                    onTogglePasswordVisibility = {
                        state = state.copy(passwordVisible = !state.passwordVisible)
                    },
                    onSubmitEmail = {},
                    onBackToEmail = {},
                    onSubmitPassword = {},
                    onCreateAccount = {},
                    onForgotPassword = {},
                    onDismissToast = {},
                )
            }
        }

        composeRule.onNodeWithText(
            "That email or password doesn't match. Try again or reset your password.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Reset my password").assertHeightIsAtLeast(48.dp)

        composeRule.onNodeWithContentDescription("Show").performClick()
        composeRule.onNodeWithContentDescription("Hide").assertIsDisplayed()

        composeRule.runOnUiThread {
            state = state.copy(showInvalidCredentials = false, lockedMinutes = 15)
        }
        composeRule.onNodeWithText("Too many wrong passwords. Try again in 15 minutes.")
            .assertIsDisplayed()
    }

    @Test
    fun showsOfflineBannerAndDisablesContinueWhenOffline() {
        var continueClicked = false

        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state = EntryUiState(isOffline = true),
                    trip = null,
                    onDismiss = {},
                    onEmailChanged = {},
                    onPasswordChanged = {},
                    onTogglePasswordVisibility = {},
                    onSubmitEmail = { continueClicked = true },
                    onBackToEmail = {},
                    onSubmitPassword = {},
                    onCreateAccount = {},
                    onForgotPassword = {},
                    onDismissToast = {},
                )
            }
        }

        composeRule.onNodeWithText("You're offline").assertIsDisplayed()
        composeRule.onNodeWithText("Connect to the internet to sign in.").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        assertFalse(continueClicked)
        assertTrue(true)
    }

    private fun sampleTrip(): GateTripContext =
        GateTripContext(
            eventId = "behia-2026",
            title = "Behia Mission Trip",
            subtitle = "Oct 20 · Behia, Camarines Sur",
            heroImageUrl = null,
        )
}
