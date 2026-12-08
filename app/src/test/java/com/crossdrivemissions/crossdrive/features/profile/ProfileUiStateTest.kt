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
}
