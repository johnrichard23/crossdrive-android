package com.crossdrivemissions.crossdrive.features.entry

import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.session.AuthError

internal fun reduceSyncAction(
    current: EntryUiState,
    action: EntryAction,
): EntryUiState =
    when (action) {
        is EntryAction.EmailChanged ->
            current.copy(email = action.value, emailError = null)
        is EntryAction.PasswordChanged -> reducePasswordChanged(current, action.value)
        EntryAction.TogglePasswordVisibility ->
            current.copy(passwordVisible = !current.passwordVisible)
        is EntryAction.NameChanged ->
            current.copy(name = action.value, nameError = null)
        EntryAction.TogglePrivacyAgreement ->
            current.copy(agreedToPrivacy = !current.agreedToPrivacy, privacyError = false)
        is EntryAction.ResetEmailChanged ->
            current.copy(
                resetEmail = action.value,
                resetEmailError = null,
                resetNoticeEmail = null,
            )
        else -> reduceNavigationOrToastAction(current, action)
    }

internal fun reduceNavigationOrToastAction(
    current: EntryUiState,
    action: EntryAction,
): EntryUiState =
    when (action) {
        EntryAction.SubmitEmail -> reduceSubmitEmail(current)
        EntryAction.OpenCreateAccount -> reduceOpenCreateAccount(current)
        EntryAction.OpenForgotPassword -> reduceOpenForgotPassword(current)
        EntryAction.BackToSignIn -> reduceBackToSignIn(current)
        EntryAction.ShowPrivacyInfo -> current.copy(toast = EntryToast.PrivacyInfo)
        EntryAction.NoMailApp -> current.copy(toast = EntryToast.NoMailApp)
        EntryAction.ConsumeToast -> current.copy(toast = null)
        else -> current
    }

internal fun reducePasswordChanged(
    current: EntryUiState,
    value: String,
): EntryUiState {
    val updatedError =
        if (current.step == EntryStep.CreateAccount && current.passwordError != null) {
            EntryValidation.validatePassword(value, requireMinimumLength = true)
        } else {
            null
        }
    return current.copy(
        password = value,
        passwordError = updatedError,
        showInvalidCredentials = false,
    )
}

internal fun reduceSubmitEmail(current: EntryUiState): EntryUiState {
    if (current.isSubmitting) return current
    val trimmed = current.email.trim()
    val error = EntryValidation.validateEmail(trimmed)
    return if (error != null) {
        current.copy(emailError = error)
    } else {
        current.copy(
            step = EntryStep.Password,
            email = trimmed,
            emailError = null,
            password = "",
            passwordVisible = false,
            passwordError = null,
            showInvalidCredentials = false,
            lockedMinutes = null,
            toast = null,
        )
    }
}

internal fun reduceBackToEmail(current: EntryUiState): EntryUiState =
    current.copy(
        step = EntryStep.Email,
        password = "",
        passwordVisible = false,
        passwordError = null,
        nameError = null,
        privacyError = false,
        showInvalidCredentials = false,
        lockedMinutes = null,
        resetNoticeEmail = null,
        toast = null,
    )

internal fun validateCreateAccount(current: EntryUiState): EntryUiState? {
    val nameError = EntryValidation.validateName(current.name)
    val passwordError =
        EntryValidation.validatePassword(current.password, requireMinimumLength = true)
    val privacyError = !current.agreedToPrivacy
    return if (nameError != null || passwordError != null || privacyError) {
        current.copy(
            nameError = nameError,
            passwordError = passwordError,
            privacyError = privacyError,
        )
    } else {
        null
    }
}

internal fun reduceOpenCreateAccount(current: EntryUiState): EntryUiState {
    val trimmed = current.email.trim()
    val emailError = EntryValidation.validateEmail(trimmed)
    return if (emailError != null) {
        current.copy(emailError = emailError)
    } else {
        current.copy(
            step = EntryStep.CreateAccount,
            email = trimmed,
            emailError = null,
            password = "",
            passwordVisible = false,
            passwordError = null,
            nameError = null,
            privacyError = false,
            toast = null,
        )
    }
}

internal fun reduceOpenForgotPassword(current: EntryUiState): EntryUiState =
    current.copy(
        step = EntryStep.ResetPassword,
        resetEmail = current.email.trim(),
        resetEmailError = null,
        resetNoticeEmail = null,
        toast = null,
    )

internal fun reduceBackToSignIn(current: EntryUiState): EntryUiState {
    val targetStep =
        if (current.email.trim().isNotEmpty()) EntryStep.Password else EntryStep.Email
    return current.copy(
        step = targetStep,
        resetEmailError = null,
        resetNoticeEmail = null,
        showInvalidCredentials = false,
        lockedMinutes = null,
        toast = null,
    )
}

internal fun mapEntryFailure(
    current: EntryUiState,
    throwable: Throwable,
    code: String,
    treatOtherAsInvalidCredentials: Boolean = false,
): EntryUiState =
    when (throwable) {
        is AuthError.InvalidCredentials ->
            current.copy(isSubmitting = false, showInvalidCredentials = true)
        is AuthError.AccountLocked ->
            current.copy(isSubmitting = false, lockedMinutes = throwable.minutes)
        is AuthError.Offline ->
            current.copy(isSubmitting = false, isOffline = true)
        else -> {
            AppLog.warn(domain = "entry", code = code)
            if (treatOtherAsInvalidCredentials) {
                current.copy(isSubmitting = false, showInvalidCredentials = true)
            } else {
                current.copy(isSubmitting = false, toast = EntryToast.ServerError)
            }
        }
    }
