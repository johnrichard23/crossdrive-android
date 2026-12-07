package com.crossdrivemissions.crossdrive.features.registration

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.RegistrationResult
import com.crossdrivemissions.crossdrive.networking.EventsApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PayProgress {
    ToPay,
    Sent,
    Paid,
}

enum class PayToast {
    Copied,
    SendFailed,
    Offline,
}

@Immutable
data class PayTripUiState(
    val progress: PayProgress,
    val isSending: Boolean = false,
    val isShowingHowToPayAgain: Boolean = false,
    val showGCash: Boolean = false,
    val isOffline: Boolean = false,
    val toast: PayToast? = null,
) {
    val showsHowToPay: Boolean
        get() = progress == PayProgress.ToPay || isShowingHowToPayAgain
}

class PayTripViewModel(
    detail: EventDetail,
    private val registration: RegistrationResult,
    private val eventsApi: EventsApi,
    private val dispatchers: DispatcherProvider,
    initialOffline: Boolean = false,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            PayTripUiState(
                progress =
                    if (detail.registration?.isPaid == true) PayProgress.Paid else PayProgress.ToPay,
                isOffline = initialOffline,
            ),
        )
    val uiState: StateFlow<PayTripUiState> = _uiState.asStateFlow()

    fun setOffline(offline: Boolean) {
        _uiState.update { it.copy(isOffline = offline) }
    }

    fun revealGCash() {
        _uiState.update { it.copy(showGCash = true) }
    }

    fun showHowToPayAgain() {
        _uiState.update { it.copy(isShowingHowToPayAgain = true) }
    }

    fun onCopied() {
        _uiState.update { it.copy(toast = PayToast.Copied) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toast = null) }
    }

    fun markSent() {
        val current = _uiState.value
        if (current.isSending || current.progress != PayProgress.ToPay) return
        if (current.isOffline) {
            _uiState.update { it.copy(toast = PayToast.Offline) }
            return
        }
        _uiState.update { it.copy(isSending = true, toast = null) }
        viewModelScope.launch(dispatchers.main) {
            try {
                eventsApi.markPaymentSent(registration.id)
                _uiState.update { it.copy(isSending = false, progress = PayProgress.Sent) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: NetworkError.Offline) {
                _uiState.update { it.copy(isSending = false, toast = PayToast.Offline) }
            } catch (_: NetworkError) {
                AppLog.warn(domain = "pay", code = "mark_sent_failed")
                _uiState.update { it.copy(isSending = false, toast = PayToast.SendFailed) }
            }
        }
    }

    companion object {
        fun factory(
            detail: EventDetail,
            registration: RegistrationResult,
            eventsApi: EventsApi,
            dispatchers: DispatcherProvider,
            initialOffline: Boolean = false,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    requireNotNull(
                        modelClass.cast(
                            PayTripViewModel(
                                detail = detail,
                                registration = registration,
                                eventsApi = eventsApi,
                                dispatchers = dispatchers,
                                initialOffline = initialOffline,
                            ),
                        ),
                    )
            }
    }
}
