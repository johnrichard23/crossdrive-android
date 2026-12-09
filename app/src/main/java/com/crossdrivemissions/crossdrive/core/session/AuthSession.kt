package com.crossdrivemissions.crossdrive.core.session

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.StateFlow

@Immutable
sealed interface SessionState {
    data object SignedOut : SessionState

    data class SignedIn(
        val user: AuthUser,
    ) : SessionState
}

interface AuthSession {
    val state: StateFlow<SessionState>

    suspend fun restore()

    suspend fun refreshIfNeeded()

    suspend fun signIn(
        email: String,
        password: String,
    ): Result<AuthUser>

    /** Signs in with what a provider such as Google handed back. */
    suspend fun signIn(credential: SocialCredential): Result<AuthUser> =
        Result.failure(SocialSignInError.NotConfigured())

    suspend fun signUp(
        name: String,
        email: String,
        password: String,
        hasAgreed: Boolean,
    ): Result<SignUpOutcome>

    suspend fun sendVerificationLink(email: String): Result<Unit>

    suspend fun sendResetLink(email: String): Result<Unit>

    suspend fun signOut()

    suspend fun accessToken(): String? = null
}
