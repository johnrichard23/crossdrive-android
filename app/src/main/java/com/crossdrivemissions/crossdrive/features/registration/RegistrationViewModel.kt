package com.crossdrivemissions.crossdrive.features.registration

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.models.EventBar
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventRole
import com.crossdrivemissions.crossdrive.models.RegistrationResult
import com.crossdrivemissions.crossdrive.models.RegistrationRoleChoice
import com.crossdrivemissions.crossdrive.networking.EventsApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
sealed interface RegistrationSendState {
    data object Idle : RegistrationSendState

    data object Sending : RegistrationSendState

    data class Failed(
        val isOffline: Boolean,
    ) : RegistrationSendState

    data object LastSlotTaken : RegistrationSendState
}

@Immutable
data class RegistrationUiState(
    val detail: EventDetail,
    val steps: List<RegistrationStep>,
    val stepIndex: Int = 0,
    val form: RegistrationForm = RegistrationForm(),
    val checkedSteps: Set<RegistrationStep> = emptySet(),
    val sendState: RegistrationSendState = RegistrationSendState.Idle,
    val result: RegistrationResult? = null,
    val joinsWaitlist: Boolean = false,
    val isOffline: Boolean = false,
    val showDiscardDialog: Boolean = false,
    val showPayScreen: Boolean = false,
) {
    val step: RegistrationStep
        get() = steps[stepIndex]

    val stepNumber: Int
        get() = stepIndex + 1

    val isDone: Boolean
        get() = step == RegistrationStep.Done

    val previousStep: RegistrationStep?
        get() = if (stepIndex > 0 && !isDone) steps[stepIndex - 1] else null

    val hasUnsavedChanges: Boolean
        get() = result == null && form != RegistrationForm()

    val errors: Map<RegistrationField, RegistrationFieldError>
        get() =
            if (checkedSteps.contains(step)) {
                form.validate(step, detail.event.kind)
            } else {
                emptyMap()
            }

    val selectedTeam: EventRole?
        get() =
            (form.role as? RegistrationRoleChoice.Team)?.let { choice ->
                detail.roles.firstOrNull { it.id == choice.id }
            }
}

sealed interface RegistrationAction {
    data class ChooseRole(
        val choice: RegistrationRoleChoice,
    ) : RegistrationAction

    data class PhoneChanged(
        val value: String,
    ) : RegistrationAction

    data class MessengerChanged(
        val value: String,
    ) : RegistrationAction

    data class ToggleMinor(
        val isMinor: Boolean,
    ) : RegistrationAction

    data class EmergencyNameChanged(
        val value: String,
    ) : RegistrationAction

    data class EmergencyPhoneChanged(
        val value: String,
    ) : RegistrationAction

    data class NotesChanged(
        val value: String,
    ) : RegistrationAction

    data class SignatureChanged(
        val value: String,
    ) : RegistrationAction

    data class GuardianNameChanged(
        val value: String,
    ) : RegistrationAction

    data class GuardianPhoneChanged(
        val value: String,
    ) : RegistrationAction

    data object Continue : RegistrationAction

    data object Back : RegistrationAction

    data object JoinWaitingList : RegistrationAction

    data object RequestCancel : RegistrationAction

    data object DismissCancelDialog : RegistrationAction

    data object OpenPay : RegistrationAction

    data object ClosePay : RegistrationAction
}

class RegistrationViewModel(
    detail: EventDetail,
    private val eventsApi: EventsApi,
    private val dispatchers: DispatcherProvider,
    initialOffline: Boolean = false,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            RegistrationUiState(
                detail = detail,
                steps = RegistrationStep.stepsFor(detail.event.kind),
                joinsWaitlist = detail.bar == EventBar.Full,
                isOffline = initialOffline,
            ),
        )
    val uiState: StateFlow<RegistrationUiState> = _uiState.asStateFlow()

    private var idempotencyKey: String = UUID.randomUUID().toString()

    fun setOffline(offline: Boolean) {
        _uiState.update { it.copy(isOffline = offline) }
    }

    fun onAction(action: RegistrationAction) {
        when (action) {
            RegistrationAction.Continue -> handleContinue()
            RegistrationAction.JoinWaitingList -> handleJoinWaitingList()
            else -> _uiState.update { reduceRegistrationSyncAction(it, action) }
        }
    }

    private fun handleContinue() {
        val current = _uiState.value
        val step = current.step
        _uiState.update { it.copy(checkedSteps = it.checkedSteps + step) }
        if (current.form.validate(step, current.detail.event.kind).isNotEmpty()) {
            return
        }
        if (step == RegistrationStep.Waiver) {
            send()
        } else {
            _uiState.update {
                it.copy(stepIndex = (it.stepIndex + 1).coerceAtMost(it.steps.lastIndex))
            }
        }
    }

    private fun handleJoinWaitingList() {
        idempotencyKey = UUID.randomUUID().toString()
        _uiState.update { it.copy(joinsWaitlist = true) }
        send()
    }

    private fun send() {
        val current = _uiState.value
        if (current.sendState == RegistrationSendState.Sending || current.result != null) return
        if (current.isOffline) {
            _uiState.update { it.copy(sendState = RegistrationSendState.Failed(isOffline = true)) }
            return
        }
        _uiState.update { it.copy(sendState = RegistrationSendState.Sending) }
        val submission = current.form.toSubmission(current.detail.event.kind, current.joinsWaitlist)
        val requestKey = idempotencyKey

        viewModelScope.launch(dispatchers.main) {
            try {
                val created =
                    eventsApi.register(
                        eventId = current.detail.event.id,
                        submission = submission,
                        idempotencyKey = requestKey,
                    )
                _uiState.update {
                    it.copy(
                        result = created,
                        sendState = RegistrationSendState.Idle,
                        stepIndex = it.steps.lastIndex,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: NetworkError.Http) {
                if (error.statusCode == HTTP_CONFLICT) {
                    _uiState.update { it.copy(sendState = RegistrationSendState.LastSlotTaken) }
                } else {
                    AppLog.warn(domain = "registration", code = "submit_http_${error.statusCode}")
                    _uiState.update {
                        it.copy(sendState = RegistrationSendState.Failed(isOffline = false))
                    }
                }
            } catch (_: NetworkError.Offline) {
                _uiState.update {
                    it.copy(sendState = RegistrationSendState.Failed(isOffline = true))
                }
            } catch (_: NetworkError) {
                AppLog.warn(domain = "registration", code = "submit_failed")
                _uiState.update {
                    it.copy(sendState = RegistrationSendState.Failed(isOffline = false))
                }
            }
        }
    }

    companion object {
        private const val HTTP_CONFLICT = 409

        fun factory(
            detail: EventDetail,
            eventsApi: EventsApi,
            dispatchers: DispatcherProvider,
            initialOffline: Boolean = false,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    requireNotNull(
                        modelClass.cast(
                            RegistrationViewModel(
                                detail = detail,
                                eventsApi = eventsApi,
                                dispatchers = dispatchers,
                                initialOffline = initialOffline,
                            ),
                        ),
                    )
            }
    }
}
