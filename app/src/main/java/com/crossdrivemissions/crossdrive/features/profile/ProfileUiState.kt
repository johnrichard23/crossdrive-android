package com.crossdrivemissions.crossdrive.features.profile

import androidx.compose.runtime.Immutable
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.ProfileSummary
import java.time.Instant

@Immutable
data class ProfileUiState(
    val isLoading: Boolean = false,
    val isSignedIn: Boolean = false,
    val showSignIn: Boolean = true,
    val hasMessengerLink: Boolean = true,
    val isSigningOut: Boolean = false,
    val summary: ProfileSummary? = null,
    val tripsLoadState: LoadState<List<MyTrip>> = LoadState.Loaded(emptyList()),
) {
    companion object {
        fun forSession(
            authenticationOptional: Boolean,
            isSignedIn: Boolean,
            userName: String? = null,
            tripsLoadState: LoadState<List<MyTrip>> = LoadState.Loaded(emptyList()),
            isSigningOut: Boolean = false,
            isLoading: Boolean = false,
            now: Instant = Instant.now(),
        ): ProfileUiState =
            ProfileUiState(
                isLoading = isLoading,
                isSignedIn = isSignedIn,
                showSignIn = authenticationOptional && !isSignedIn,
                isSigningOut = isSigningOut,
                summary =
                    if (isSignedIn) {
                        ProfileSummary.from(
                            userName = userName,
                            trips = tripsLoadState.valueOrNull.orEmpty(),
                            now = now,
                        )
                    } else {
                        null
                    },
                tripsLoadState = tripsLoadState,
            )
    }
}
