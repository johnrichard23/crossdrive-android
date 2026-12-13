package com.crossdrivemissions.crossdrive.features.profile

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val HTTP_UNAUTHORIZED = 401

@Immutable
data class PrivacyDataUiState(
    val isDeleting: Boolean = false,
    val deleteFailed: Boolean = false,
)

/**
 * ViewModel for Privacy and data (S29 / iOS PrivacyDataViewModel.swift).
 */
class PrivacyDataViewModel(
    private val deleteAccountAction: suspend () -> Unit,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PrivacyDataUiState())
    val uiState: StateFlow<PrivacyDataUiState> = _uiState.asStateFlow()

    fun deleteAccount() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true, deleteFailed = false) }
        viewModelScope.launch(dispatchers.main) {
            try {
                deleteAccountAction()
                _uiState.update { it.copy(isDeleting = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: NetworkError.Http) {
                val failed = error.statusCode != HTTP_UNAUTHORIZED
                _uiState.update { it.copy(isDeleting = false, deleteFailed = failed) }
            } catch (
                @Suppress("TooGenericExceptionCaught")
                _: Throwable,
            ) {
                _uiState.update { it.copy(isDeleting = false, deleteFailed = true) }
            }
        }
    }

    companion object {
        fun dataRequestMailto(address: String?): String? {
            val base = ContactLegalLinks.mailto(address) ?: return null
            return "$base?subject=Data%20request"
        }

        fun factory(
            deleteAccountAction: suspend () -> Unit,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PrivacyDataViewModel(
                        deleteAccountAction = deleteAccountAction,
                        dispatchers = dispatchers,
                    ) as T
            }
    }
}
