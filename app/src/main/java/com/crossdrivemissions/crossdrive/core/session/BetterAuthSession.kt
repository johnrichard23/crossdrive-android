package com.crossdrivemissions.crossdrive.core.session

import com.crossdrivemissions.crossdrive.networking.AccountApi
import com.crossdrivemissions.crossdrive.networking.AuthUserDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Better-auth session backed by encrypted SecretStore and AccountApi (TRD §5).
 * Cold start reads SecretStore locally so offline users stay signed in.
 */
class BetterAuthSession(
    private val accountApi: AccountApi,
    private val secretStore: SecretStore,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : AuthSession {
    private val _state = MutableStateFlow<SessionState>(SessionState.SignedOut)
    override val state: StateFlow<SessionState> = _state.asStateFlow()

    override suspend fun restore() {
        val token = secretStore.get(KEY_TOKEN)?.trim()?.takeIf { it.isNotEmpty() }
        val userRaw = secretStore.get(KEY_USER)?.trim()?.takeIf { it.isNotEmpty() }
        val user = userRaw?.let { decodeUser(json, it) }
        if (token != null && user != null) {
            _state.value = SessionState.SignedIn(user)
        } else {
            secretStore.clear()
            _state.value = SessionState.SignedOut
        }
    }

    override suspend fun refreshIfNeeded() {
        val token = secretStore.get(KEY_TOKEN)?.trim()?.takeIf { it.isNotEmpty() }
        if (token == null) {
            _state.value = SessionState.SignedOut
            return
        }
        try {
            val user = accountApi.getSession(token)
            if (user == null) {
                secretStore.clear()
                _state.value = SessionState.SignedOut
            } else {
                saveSession(token = token, user = user)
                _state.value = SessionState.SignedIn(user)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: AuthError.Offline) {
            // Keep local session when offline (docs/security.md §2.3).
        } catch (_: AuthError) {
            // Transient server errors do not sign the user out.
        }
    }

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<AuthUser> =
        try {
            val result = accountApi.signIn(email = email, password = password)
            saveSession(token = result.token, user = result.user)
            _state.value = SessionState.SignedIn(result.user)
            Result.success(result.user)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: AuthError) {
            Result.failure(error)
        }

    override suspend fun signIn(credential: SocialCredential): Result<AuthUser> =
        try {
            val result = accountApi.signInSocial(credential)
            saveSession(token = result.token, user = result.user)
            _state.value = SessionState.SignedIn(result.user)
            Result.success(result.user)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: AuthError) {
            Result.failure(error)
        }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
        hasAgreed: Boolean,
    ): Result<SignUpOutcome> =
        try {
            when (
                val outcome =
                    accountApi.signUp(
                        name = name,
                        email = email,
                        password = password,
                        hasAgreed = hasAgreed,
                    )
            ) {
                is SignUpResult.SignedIn -> {
                    saveSession(token = outcome.result.token, user = outcome.result.user)
                    _state.value = SessionState.SignedIn(outcome.result.user)
                    Result.success(SignUpOutcome.SignedIn)
                }
                SignUpResult.VerificationRequired -> Result.success(SignUpOutcome.VerificationRequired)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: AuthError) {
            Result.failure(error)
        }

    override suspend fun sendVerificationLink(email: String): Result<Unit> =
        try {
            accountApi.sendVerificationLink(email = email)
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: AuthError) {
            Result.failure(error)
        }

    override suspend fun sendResetLink(email: String): Result<Unit> =
        try {
            accountApi.sendResetLink(email = email)
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: AuthError) {
            Result.failure(error)
        }

    override suspend fun signOut() {
        val token = secretStore.get(KEY_TOKEN)
        if (!token.isNullOrBlank()) {
            try {
                accountApi.signOut(token)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                // Local sign-out always completes even when server is unreachable (Constitution §7).
            }
        }
        secretStore.clear()
        _state.value = SessionState.SignedOut
    }

    override suspend fun accessToken(): String? =
        secretStore.get(KEY_TOKEN)?.trim()?.takeIf { it.isNotEmpty() }

    private suspend fun saveSession(
        token: String,
        user: AuthUser,
    ) {
        // Two separate writes: drop the old user first so a cut-off write can't pair the new token with it.
        secretStore.remove(KEY_USER)
        secretStore.put(KEY_TOKEN, token)
        secretStore.put(
            KEY_USER,
            json.encodeToString(AuthUserDto(id = user.id, email = user.email, name = user.name)),
        )
    }

    private companion object {
        const val KEY_TOKEN = "auth_session_token"
        const val KEY_USER = "auth_session_user"
    }
}

private fun decodeUser(
    json: Json,
    raw: String,
): AuthUser? =
    runCatching { json.decodeFromString<AuthUserDto>(raw) }.getOrNull()?.let { dto ->
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val email = dto.email?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        AuthUser(id = id, email = email, name = dto.name?.trim().orEmpty())
    }
