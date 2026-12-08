package com.crossdrivemissions.crossdrive.features.profile

import androidx.compose.runtime.Immutable

@Immutable
data class ProfileUiState(
    val isLoading: Boolean = false,
    val showSignIn: Boolean = true,
    val hasMessengerLink: Boolean = true,
) {
    companion object {
        fun forSession(
            authenticationOptional: Boolean,
            isSignedIn: Boolean,
            isLoading: Boolean = false,
        ): ProfileUiState =
            ProfileUiState(
                isLoading = isLoading,
                showSignIn = authenticationOptional && !isSignedIn,
            )
    }
}
