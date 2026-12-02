package com.crossdrivemissions.crossdrive.features.entry

import androidx.compose.runtime.Immutable

enum class EntryStep {
    Email,
    Password,
}

enum class EntryToast {
    CreateAccountComingSoon,
    ResetPasswordComingSoon,
}

@Immutable
data class EntryUiState(
    val step: EntryStep = EntryStep.Email,
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val emailError: EmailValidationError? = null,
    val passwordError: PasswordValidationError? = null,
    val showInvalidCredentials: Boolean = false,
    val lockedMinutes: Int? = null,
    val isSubmitting: Boolean = false,
    val isOffline: Boolean = false,
    val toast: EntryToast? = null,
)
