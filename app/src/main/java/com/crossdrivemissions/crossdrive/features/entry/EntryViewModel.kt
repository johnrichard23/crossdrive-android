package com.crossdrivemissions.crossdrive.features.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.session.AuthError
import com.crossdrivemissions.crossdrive.core.session.AuthSession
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

    fun setOffline(offline: Boolean) {
        _uiState.update { it.copy(isOffline = offline) }
    }

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value, emailError = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = null,
                showInvalidCredentials = false,
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun submitEmail() {
        val current = _uiState.value
        val trimmed = current.email.trim()
        val error = EntryValidation.validateEmail(trimmed)
        if (error != null) {
            _uiState.update { it.copy(emailError = error) }
            return
        }
        _uiState.update {
            it.copy(
                step = EntryStep.Password,
                email = trimmed,
                emailError = null,
                passwordError = null,
                showInvalidCredentials = false,
                lockedMinutes = null,
            )
        }
    }

    fun backToEmail() {
        _uiState.update {
            it.copy(
                step = EntryStep.Email,
                password = "",
                passwordVisible = false,
                passwordError = null,
                showInvalidCredentials = false,
                lockedMinutes = null,
            )
        }
    }

    fun submitPassword() {
        val current = _uiState.value
        val passwordError =
            EntryValidation.validatePassword(current.password, requireMinimumLength = false)
        when {
            current.lockedMinutes != null -> onForgotPassword()
            current.isSubmitting || current.isOffline -> Unit
            passwordError != null -> _uiState.update { it.copy(passwordError = passwordError) }
            else -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = true,
                        passwordError = null,
                        showInvalidCredentials = false,
                    )
                }
                viewModelScope.launch(dispatchers.main) {
                    authSession
                        .signIn(email = current.email, password = current.password)
                        .onSuccess {
                            _uiState.update { it.copy(isSubmitting = false) }
                            onAuthenticated()
                        }.onFailure { throwable ->
                            _uiState.update { mapSignInFailure(it, throwable) }
                        }
                }
            }
        }
    }

    fun onCreateAccount() {
        _uiState.update { it.copy(toast = EntryToast.CreateAccountComingSoon) }
    }

    fun onForgotPassword() {
        _uiState.update { it.copy(toast = EntryToast.ResetPasswordComingSoon) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toast = null) }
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

private fun mapSignInFailure(
    current: EntryUiState,
    throwable: Throwable,
): EntryUiState =
    when (throwable) {
        is AuthError.InvalidCredentials ->
            current.copy(isSubmitting = false, showInvalidCredentials = true)
        is AuthError.AccountLocked ->
            current.copy(isSubmitting = false, lockedMinutes = throwable.minutes)
        is AuthError.Offline ->
            current.copy(isSubmitting = false, isOffline = true)
        else -> {
            AppLog.warn(domain = "entry", code = "signin_failed")
            current.copy(isSubmitting = false, showInvalidCredentials = true)
        }
    }
