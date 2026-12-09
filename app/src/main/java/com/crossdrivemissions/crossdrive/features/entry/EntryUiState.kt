package com.crossdrivemissions.crossdrive.features.entry

import androidx.compose.runtime.Immutable

enum class EntryStep {
    Email,
    Password,
    CreateAccount,
    CheckEmail,
    ResetPassword,
}

enum class EntryToast {
    PrivacyInfo,
    NoMailApp,
    VerificationResent,
    ServerError,
    SocialFailed,
}

sealed interface EntryAction {
    data class EmailChanged(
        val value: String,
    ) : EntryAction

    data class PasswordChanged(
        val value: String,
    ) : EntryAction

    data object TogglePasswordVisibility : EntryAction

    data object SubmitEmail : EntryAction

    data object BackToEmail : EntryAction

    data object SubmitPassword : EntryAction

    data object OpenCreateAccount : EntryAction

    data class NameChanged(
        val value: String,
    ) : EntryAction

    data object TogglePrivacyAgreement : EntryAction

    data object SubmitCreateAccount : EntryAction

    data object ResendVerification : EntryAction

    data object ResumeAfterVerification : EntryAction

    data object OpenForgotPassword : EntryAction

    data class ResetEmailChanged(
        val value: String,
    ) : EntryAction

    data object BackToSignIn : EntryAction

    data object SubmitResetPassword : EntryAction

    data object ShowPrivacyInfo : EntryAction

    data object NoMailApp : EntryAction

    data object ConsumeToast : EntryAction
}

@Immutable
data class EntryUiState(
    val step: EntryStep = EntryStep.Email,
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val name: String = "",
    val agreedToPrivacy: Boolean = false,
    val resetEmail: String = "",
    val resetNoticeEmail: String? = null,
    val emailError: EmailValidationError? = null,
    val passwordError: PasswordValidationError? = null,
    val nameError: NameValidationError? = null,
    val privacyError: Boolean = false,
    val resetEmailError: EmailValidationError? = null,
    val showInvalidCredentials: Boolean = false,
    val lockedMinutes: Int? = null,
    val isSubmitting: Boolean = false,
    val isOffline: Boolean = false,
    val toast: EntryToast? = null,
)
