package com.crossdrivemissions.crossdrive.features.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.session.AuthError
import com.crossdrivemissions.crossdrive.core.session.AuthSession
import com.crossdrivemissions.crossdrive.core.session.SignUpOutcome
import com.crossdrivemissions.crossdrive.core.session.SocialCredential
import com.crossdrivemissions.crossdrive.core.session.SocialSignInError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EntryViewModel(
    private val authSession: AuthSession,
    private val dispatchers: DispatcherProvider,
    private val onAuthenticated: () -> Unit,
    initialOffline: Boolean = false,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EntryUiState(isOffline = initialOffline))
    val uiState: StateFlow<EntryUiState> = _uiState.asStateFlow()

    // Held only in memory while awaiting email verification; never exposed in UiState.
    private var unverifiedCredentials: Pair<String, String>? = null

    fun setOffline(offline: Boolean) {
        _uiState.update { it.copy(isOffline = offline) }
    }

    fun onAction(action: EntryAction) {
        when (action) {
            EntryAction.SubmitPassword -> handleSignIn()
            EntryAction.SubmitCreateAccount -> handleCreateAccount()
            EntryAction.ResendVerification -> handleResendVerification()
            EntryAction.ResumeAfterVerification -> handleResumeAfterVerification()
            EntryAction.SubmitResetPassword -> handleResetPassword()
            EntryAction.BackToEmail -> {
                unverifiedCredentials = null
                _uiState.update(::reduceBackToEmail)
            }
            else -> _uiState.update { reduceSyncAction(it, action) }
        }
    }

    /** Runs [obtain] (the provider's own screen), then signs in with what it gave. */
    fun onSocialSignIn(obtain: suspend () -> SocialCredential) {
        val current = _uiState.value
        if (current.isSubmitting || current.isOffline) return
        _uiState.update { it.copy(isSubmitting = true, showInvalidCredentials = false, toast = null) }
        launchEntryRequest(
            onError = { state, error ->
                when (error) {
                    is SocialSignInError.Cancelled -> state.copy(isSubmitting = false)
                    is SocialSignInError, is AuthError.InvalidCredentials, is AuthError.AccountLocked ->
                        state.copy(isSubmitting = false, toast = EntryToast.SocialFailed)
                    else -> mapEntryFailure(state, error, "social_failed")
                }
            },
            block = {
                try {
                    authSession.signIn(obtain())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: SocialSignInError) {
                    Result.failure(error)
                } catch (
                    @Suppress("TooGenericExceptionCaught") error: Exception,
                ) {
                    // A vendor SDK can throw its own types; never let one crash the sheet.
                    AppLog.warn(domain = "social_sign_in", code = error::class.simpleName ?: "unexpected")
                    Result.failure(SocialSignInError.Failed(cause = error))
                }
            },
            onSuccess = {
                unverifiedCredentials = null
                onAuthenticated()
            },
        )
    }

    override fun onCleared() {
        unverifiedCredentials = null
        super.onCleared()
    }

    private fun handleSignIn() {
        val current = _uiState.value
        val passwordError =
            EntryValidation.validatePassword(current.password, requireMinimumLength = false)
        when {
            current.lockedMinutes != null -> _uiState.update(::reduceOpenForgotPassword)
            current.isSubmitting || current.isOffline -> Unit
            passwordError != null -> _uiState.update { it.copy(passwordError = passwordError) }
            else -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = true,
                        passwordError = null,
                        showInvalidCredentials = false,
                        toast = null,
                    )
                }
                launchEntryRequest(
                    onError = { state, error ->
                        mapEntryFailure(state, error, "signin_failed", treatOtherAsInvalidCredentials = true)
                    },
                    block = {
                        authSession.signIn(
                            email = current.email.trim(),
                            password = current.password,
                        )
                    },
                    onSuccess = {
                        unverifiedCredentials = null
                        onAuthenticated()
                    },
                )
            }
        }
    }

    private fun handleCreateAccount() {
        val current = _uiState.value
        val validated = validateCreateAccount(current)
        if (current.isSubmitting || current.isOffline) return
        if (validated != null) {
            _uiState.update { validated }
            return
        }
        val email = current.email.trim()
        val password = current.password
        _uiState.update {
            it.copy(
                isSubmitting = true,
                nameError = null,
                passwordError = null,
                privacyError = false,
                toast = null,
            )
        }
        launchEntryRequest(
            onError = { state, error -> mapEntryFailure(state, error, "signup_failed") },
            block = {
                authSession.signUp(current.name.trim(), email, password, hasAgreed = true)
            },
            onSuccess = { outcome ->
                when (outcome) {
                    SignUpOutcome.SignedIn -> {
                        unverifiedCredentials = null
                        onAuthenticated()
                    }
                    SignUpOutcome.VerificationRequired -> {
                        unverifiedCredentials = email to password
                        _uiState.update {
                            it.copy(step = EntryStep.CheckEmail, password = "", passwordVisible = false)
                        }
                    }
                }
            },
        )
    }

    private fun handleResendVerification() {
        val current = _uiState.value
        if (current.isSubmitting || current.isOffline) return
        _uiState.update { it.copy(isSubmitting = true, toast = null) }
        launchEntryRequest(
            onError = { state, error -> mapEntryFailure(state, error, "resend_failed") },
            block = { authSession.sendVerificationLink(email = current.email.trim()) },
            onSuccess = { _uiState.update { it.copy(toast = EntryToast.VerificationResent) } },
        )
    }

    private fun handleResumeAfterVerification() {
        val current = _uiState.value
        val credentials = unverifiedCredentials
        val canResume =
            current.step == EntryStep.CheckEmail && !current.isSubmitting && !current.isOffline
        if (!canResume || credentials == null) {
            return
        }
        _uiState.update { it.copy(isSubmitting = true) }
        launchEntryRequest(
            onError = { state, _ -> state.copy(isSubmitting = false) },
            block = { authSession.signIn(email = credentials.first, password = credentials.second) },
            onSuccess = {
                unverifiedCredentials = null
                onAuthenticated()
            },
        )
    }

    private fun handleResetPassword() {
        val current = _uiState.value
        val trimmed = current.resetEmail.trim()
        val emailError = EntryValidation.validateEmail(trimmed)
        when {
            current.isSubmitting || current.isOffline -> Unit
            emailError != null -> _uiState.update { it.copy(resetEmailError = emailError) }
            else -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = true,
                        resetEmail = trimmed,
                        resetEmailError = null,
                        resetNoticeEmail = null,
                        toast = null,
                    )
                }
                launchEntryRequest(
                    onError = { state, error -> mapEntryFailure(state, error, "reset_failed") },
                    block = { authSession.sendResetLink(email = trimmed) },
                    onSuccess = { _uiState.update { it.copy(resetNoticeEmail = trimmed) } },
                )
            }
        }
    }

    private fun <T> launchEntryRequest(
        onError: (EntryUiState, Throwable) -> EntryUiState,
        block: suspend () -> Result<T>,
        onSuccess: (T) -> Unit,
    ) {
        viewModelScope.launch(dispatchers.main) {
            block()
                .onSuccess { value ->
                    _uiState.update { it.copy(isSubmitting = false) }
                    onSuccess(value)
                }.onFailure { throwable ->
                    _uiState.update { onError(it, throwable) }
                }
        }
    }

    companion object {
        fun factory(
            authSession: AuthSession,
            dispatchers: DispatcherProvider,
            onAuthenticated: () -> Unit,
            initialOffline: Boolean = false,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    requireNotNull(
                        modelClass.cast(
                            EntryViewModel(
                                authSession = authSession,
                                dispatchers = dispatchers,
                                onAuthenticated = onAuthenticated,
                                initialOffline = initialOffline,
                            ),
                        ),
                    )
            }
    }
}
