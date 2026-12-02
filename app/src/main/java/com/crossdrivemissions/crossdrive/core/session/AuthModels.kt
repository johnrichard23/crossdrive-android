package com.crossdrivemissions.crossdrive.core.session

import androidx.compose.runtime.Immutable

@Immutable
data class AuthUser(
    val id: String,
    val email: String,
    val name: String,
)

data class AuthResult(
    val token: String,
    val user: AuthUser,
)

enum class SignUpOutcome {
    SignedIn,
    VerificationRequired,
}

sealed interface SignUpResult {
    data class SignedIn(
        val result: AuthResult,
    ) : SignUpResult

    data object VerificationRequired : SignUpResult
}

sealed class AuthError(
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {
    class InvalidCredentials : AuthError("Invalid credentials")

    class AccountLocked(
        val minutes: Int,
    ) : AuthError("Account locked for $minutes minutes")

    class Offline(
        cause: Throwable? = null,
    ) : AuthError("Offline", cause)

    class ServerError(
        cause: Throwable? = null,
    ) : AuthError("Server error", cause)
}
