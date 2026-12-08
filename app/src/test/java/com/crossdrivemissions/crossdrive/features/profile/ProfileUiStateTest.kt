package com.crossdrivemissions.crossdrive.features.profile

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileUiStateTest {
    @Test
    fun `default ProfileUiState shows sign in and messenger without loading`() {
        val state = ProfileUiState()

        assertFalse(state.isLoading)
        assertTrue(state.showSignIn)
        assertTrue(state.hasMessengerLink)
    }

    @Test
    fun `forSession hides guest sign in when user is signed in`() {
        val state =
            ProfileUiState.forSession(
                authenticationOptional = true,
                isSignedIn = true,
            )

        assertFalse(state.showSignIn)
    }

    @Test
    fun `forSession shows guest sign in when optional auth and signed out`() {
        val state =
            ProfileUiState.forSession(
                authenticationOptional = true,
                isSignedIn = false,
            )

        assertTrue(state.showSignIn)
    }

    @Test
    fun `forSession hides guest sign in when auth is not optional`() {
        val state =
            ProfileUiState.forSession(
                authenticationOptional = false,
                isSignedIn = false,
            )

        assertFalse(state.showSignIn)
    }
}
