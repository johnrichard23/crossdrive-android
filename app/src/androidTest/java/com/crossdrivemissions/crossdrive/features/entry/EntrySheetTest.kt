package com.crossdrivemissions.crossdrive.features.entry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsToggleable
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EntrySheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun googleButtonShowsOnlyWhenSetUpAndOpensGoogle() {
        var googleTaps = 0
        var hasGoogle by mutableStateOf(false)
        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state = EntryUiState(),
                    trip = null,
                    onDismiss = {},
                    onAction = {},
                    onGoogle = if (hasGoogle) ({ googleTaps += 1 }) else null,
                )
            }
        }

        composeRule.onNodeWithContentDescription("Continue with Google").assertDoesNotExist()
        hasGoogle = true
        composeRule
            .onNodeWithContentDescription("Continue with Google")
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, googleTaps)
    }

    @Test
    fun facebookButtonShowsBesideGoogleAndOpensFacebook() {
        var facebookTaps = 0
        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state = EntryUiState(),
                    trip = null,
                    onDismiss = {},
                    onAction = {},
                    onGoogle = {},
                    onFacebook = { facebookTaps += 1 },
                )
            }
        }

        val googleNode = composeRule.onNodeWithContentDescription("Continue with Google")
        val facebookNode = composeRule.onNodeWithContentDescription("Continue with Facebook")

        googleNode.assertIsDisplayed()
        facebookNode.assertHeightIsAtLeast(48.dp)

        val googleBounds = googleNode.getUnclippedBoundsInRoot()
        val facebookBounds = facebookNode.getUnclippedBoundsInRoot()
        assertEquals(googleBounds.top, facebookBounds.top)
        assertTrue(facebookBounds.left >= googleBounds.right)

        facebookNode.performClick()

        assertEquals(1, facebookTaps)
    }

    @Test
    fun rendersEmailStepWithTripChipAndAccessibleTouchTargets() {
        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state = EntryUiState(),
                    trip = sampleTrip(),
                    onDismiss = {},
                    onAction = {},
                )
            }
        }

        composeRule.onNodeWithText("Sign in to join the trip").assertIsDisplayed()
        composeRule.onNodeWithText("Behia Mission Trip").assertIsDisplayed()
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
                    onAction = { action ->
                        when (action) {
                            is EntryAction.EmailChanged ->
                                state = state.copy(email = action.value, emailError = null)
                            EntryAction.SubmitEmail -> {
                                val error = EntryValidation.validateEmail(state.email)
                                state =
                                    if (error != null) {
                                        state.copy(emailError = error)
                                    } else {
                                        state.copy(step = EntryStep.Password, emailError = null)
                                    }
                            }
                            else -> Unit
                        }
                    },
                )
            }
        }

        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Enter your email address.").assertIsDisplayed()

        composeRule.onNode(hasSetTextAction()).performTextInput("joshua@example.com")
        composeRule.onNodeWithText("Continue").performClick()

        composeRule.onNodeWithText("Enter your password").assertIsDisplayed()
        composeRule.onNodeWithText("Enter the password for joshua@example.com to keep going.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Sign in and continue").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription("Show").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun togglesPasswordVisibilityAndRendersInvalidCredentialsAndLockoutErrorAndCta() {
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
                    onAction = { action ->
                        if (action is EntryAction.TogglePasswordVisibility) {
                            state = state.copy(passwordVisible = !state.passwordVisible)
                        }
                    },
                )
            }
        }

        composeRule.onNodeWithText(
            "That email or password doesn't match. Try again, or reset it.",
        ).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Show").performClick()
        composeRule.onNodeWithContentDescription("Hide").assertIsDisplayed()

        composeRule.runOnUiThread {
            state = state.copy(showInvalidCredentials = false, lockedMinutes = 15)
        }
        composeRule.onNodeWithText(
            "Too many tries, so sign-in is paused for 15 minutes. Reset your password to get back in now.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Reset my password").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun showsOfflineStatusLineAndDisablesSignInOnPasswordStep() {
        var submitClicked = false

        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state =
                        EntryUiState(
                            step = EntryStep.Password,
                            email = "joy@example.com",
                            isOffline = true,
                        ),
                    trip = null,
                    onDismiss = {},
                    onAction = { action ->
                        if (action is EntryAction.SubmitPassword) submitClicked = true
                    },
                )
            }
        }

        composeRule.onNodeWithText("You're offline. Connect to the internet to sign in.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Sign in and continue").performClick()
        assertFalse(submitClicked)
    }

    @Test
    fun rendersCreateAccountShortPasswordAndToggleablePrivacyCheckbox() {
        var state by mutableStateOf(
            EntryUiState(
                step = EntryStep.CreateAccount,
                email = "joy@example.com",
                name = "Joy Bañares",
                passwordError = PasswordValidationError.TooShort(5),
                privacyError = true,
            ),
        )

        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state = state,
                    trip = null,
                    onDismiss = {},
                    onAction = { action ->
                        if (action is EntryAction.TogglePrivacyAgreement) {
                            state =
                                state.copy(
                                    agreedToPrivacy = !state.agreedToPrivacy,
                                    privacyError = false,
                                )
                        }
                    },
                )
            }
        }

        composeRule.onNodeWithText("Create your account").assertIsDisplayed()
        composeRule.onNodeWithText("Use at least 8 characters. This one has 5.").assertIsDisplayed()
        composeRule.onNodeWithText("Agree to continue.").assertIsDisplayed()

        val checkboxNode =
            composeRule.onNodeWithText(
                "I agree that CrossDrive Missions keeps my details to run its trips.",
            )
        checkboxNode.assertIsToggleable().assertIsOff()
        checkboxNode.performClick()
        checkboxNode.assertIsOn()

        composeRule.onNodeWithText("Read how we use them").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Create account and continue").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun rendersCheckEmailAndInlineResetPasswordNotice() {
        var state by mutableStateOf(
            EntryUiState(
                step = EntryStep.CheckEmail,
                email = "joy@example.com",
                resetEmail = "joy@example.com",
            ),
        )

        var resumeDispatched = false
        composeRule.setContent {
            CrossdriveTheme {
                EntrySheetContent(
                    state = state,
                    trip = null,
                    onDismiss = {},
                    onAction = { action ->
                        if (action is EntryAction.ResumeAfterVerification) resumeDispatched = true
                    },
                )
            }
        }

        composeRule.onNodeWithText("Check your email").assertIsDisplayed()
        assertFalse(resumeDispatched)
        composeRule.onNodeWithText("Open Mail").assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Send the link again").assertHeightIsAtLeast(48.dp)

        composeRule.runOnUiThread {
            state =
                state.copy(
                    step = EntryStep.ResetPassword,
                    resetNoticeEmail = "joy@example.com",
                )
        }
        composeRule.onNodeWithText("Reset your password").assertIsDisplayed()
        composeRule.onNodeWithText("If joy@example.com has an account, a link is on its way.")
            .assertIsDisplayed()
    }

    private fun sampleTrip(): GateTripContext =
        GateTripContext(
            eventId = "behia-2026",
            title = "Behia Mission Trip",
            subtitle = "Oct 20 · Behia, Camarines Sur",
            heroImageUrl = null,
        )
}
