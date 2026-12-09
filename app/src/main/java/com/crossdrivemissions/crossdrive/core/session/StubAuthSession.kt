package com.crossdrivemissions.crossdrive.core.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory stub AuthSession for previews and isolated unit tests (TRD §5).
 */
class StubAuthSession(
    initial: SessionState = SessionState.SignedOut,
) : AuthSession {
    private val _state = MutableStateFlow(initial)
    override val state: StateFlow<SessionState> = _state.asStateFlow()

    override suspend fun restore() = Unit

    override suspend fun refreshIfNeeded() = Unit

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<AuthUser> {
        val user = AuthUser(id = "stub-user", email = email.trim(), name = "CrossDrive Member")
        _state.value = SessionState.SignedIn(user)
        return Result.success(user)
    }

    override suspend fun signIn(credential: SocialCredential): Result<AuthUser> {
        val user = AuthUser(id = "stub-user", email = "member@example.com", name = "CrossDrive Member")
        _state.value = SessionState.SignedIn(user)
        return Result.success(user)
    }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
        hasAgreed: Boolean,
    ): Result<SignUpOutcome> {
        val user = AuthUser(id = "stub-user", email = email.trim(), name = name.trim())
        _state.value = SessionState.SignedIn(user)
        return Result.success(SignUpOutcome.SignedIn)
    }

    override suspend fun sendVerificationLink(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun sendResetLink(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun signOut() {
        _state.value = SessionState.SignedOut
    }
}
