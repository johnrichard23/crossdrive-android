package com.crossdrivemissions.crossdrive.features.registration

import androidx.compose.runtime.Immutable
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.RegistrationRoleChoice
import com.crossdrivemissions.crossdrive.models.RegistrationSubmission

enum class RegistrationStep {
    Role,
    Details,
    Waiver,
    Done,
    ;

    companion object {
        fun stepsFor(kind: EventKind): List<RegistrationStep> =
            if (kind == EventKind.Camp) {
                listOf(Details, Waiver, Done)
            } else {
                listOf(Role, Details, Waiver, Done)
            }
    }
}

enum class RegistrationField {
    Phone,
    EmergencyName,
    EmergencyPhone,
    Signature,
    GuardianName,
    GuardianPhone,
}

enum class RegistrationFieldError {
    EmptyPhone,
    InvalidPhone,
    EmptyEmergencyName,
    EmptyEmergencyPhone,
    InvalidEmergencyPhone,
    EmptySignature,
    EmptyGuardianName,
    EmptyGuardianPhone,
    InvalidGuardianPhone,
}

@Immutable
data class RegistrationForm(
    val role: RegistrationRoleChoice = RegistrationRoleChoice.Anywhere,
    val phone: String = "",
    val messenger: String = "",
    val isMinor: Boolean = false,
    val emergencyName: String = "",
    val emergencyPhone: String = "",
    val notes: String = "",
    val signature: String = "",
    val guardianName: String = "",
    val guardianPhone: String = "",
) {
    fun validate(
        step: RegistrationStep,
        kind: EventKind,
    ): Map<RegistrationField, RegistrationFieldError> =
        when (step) {
            RegistrationStep.Role, RegistrationStep.Done -> emptyMap()
            RegistrationStep.Details -> validateDetails()
            RegistrationStep.Waiver -> validateWaiver(kind)
        }

    fun toSubmission(
        kind: EventKind,
        waitlist: Boolean,
    ): RegistrationSubmission {
        val roleValue =
            if (kind == EventKind.Camp) {
                null
            } else {
                when (role) {
                    RegistrationRoleChoice.Anywhere -> "anywhere"
                    is RegistrationRoleChoice.Team -> role.id
                }
            }
        val includeGuardian = (kind == EventKind.Trip && isMinor) || kind == EventKind.Camp
        return RegistrationSubmission(
            role = roleValue,
            phone = normalizedDigits(phone),
            messenger = messenger.trim().takeIf { it.isNotEmpty() },
            isMinor = kind == EventKind.Trip && isMinor,
            emergencyName = emergencyName.trim(),
            emergencyPhone = normalizedDigits(emergencyPhone),
            notes = notes.trim().takeIf { it.isNotEmpty() },
            signature = signature.trim(),
            guardianName = if (includeGuardian) guardianName.trim().takeIf { it.isNotEmpty() } else null,
            guardianPhone =
                if (includeGuardian) {
                    normalizedDigits(guardianPhone).takeIf { it.isNotEmpty() }
                } else {
                    null
                },
            waitlist = waitlist,
        )
    }

    private fun validateDetails(): Map<RegistrationField, RegistrationFieldError> =
        buildMap {
            val phoneDigits = normalizedDigits(phone)
            when {
                phoneDigits.isEmpty() -> put(RegistrationField.Phone, RegistrationFieldError.EmptyPhone)
                !isPhilippineMobile(phoneDigits) ->
                    put(RegistrationField.Phone, RegistrationFieldError.InvalidPhone)
            }
            if (emergencyName.trim().isEmpty()) {
                put(RegistrationField.EmergencyName, RegistrationFieldError.EmptyEmergencyName)
            }
            val emergencyDigits = normalizedDigits(emergencyPhone)
            when {
                emergencyDigits.isEmpty() ->
                    put(RegistrationField.EmergencyPhone, RegistrationFieldError.EmptyEmergencyPhone)
                !isPhilippineMobile(emergencyDigits) ->
                    put(
                        RegistrationField.EmergencyPhone,
                        RegistrationFieldError.InvalidEmergencyPhone,
                    )
            }
        }

    private fun validateWaiver(kind: EventKind): Map<RegistrationField, RegistrationFieldError> =
        buildMap {
            if (signature.trim().isEmpty()) {
                put(RegistrationField.Signature, RegistrationFieldError.EmptySignature)
            }
            val requireGuardian = kind == EventKind.Trip && isMinor
            val guardianDigits = normalizedDigits(guardianPhone)
            if (requireGuardian && guardianName.trim().isEmpty()) {
                put(RegistrationField.GuardianName, RegistrationFieldError.EmptyGuardianName)
            }
            if (requireGuardian && guardianDigits.isEmpty()) {
                put(RegistrationField.GuardianPhone, RegistrationFieldError.EmptyGuardianPhone)
            } else if (guardianDigits.isNotEmpty() && !isPhilippineMobile(guardianDigits)) {
                put(RegistrationField.GuardianPhone, RegistrationFieldError.InvalidGuardianPhone)
            }
        }

    companion object {
        private const val PH_MOBILE_LENGTH = 11

        fun normalizedDigits(raw: String): String = raw.filter { it.isDigit() }

        fun isPhilippineMobile(raw: String): Boolean {
            val digits = normalizedDigits(raw)
            return digits.length == PH_MOBILE_LENGTH && digits.startsWith("09")
        }
    }
}

internal fun reduceRegistrationSyncAction(
    current: RegistrationUiState,
    action: RegistrationAction,
): RegistrationUiState =
    when (action) {
        is RegistrationAction.ChooseRole -> reduceChooseRole(current, action.choice)
        is RegistrationAction.PhoneChanged ->
            current.copy(form = current.form.copy(phone = action.value))
        is RegistrationAction.MessengerChanged ->
            current.copy(form = current.form.copy(messenger = action.value))
        is RegistrationAction.ToggleMinor ->
            current.copy(form = current.form.copy(isMinor = action.isMinor))
        is RegistrationAction.EmergencyNameChanged ->
            current.copy(form = current.form.copy(emergencyName = action.value))
        is RegistrationAction.EmergencyPhoneChanged ->
            current.copy(form = current.form.copy(emergencyPhone = action.value))
        is RegistrationAction.NotesChanged ->
            current.copy(form = current.form.copy(notes = action.value))
        is RegistrationAction.SignatureChanged ->
            current.copy(form = current.form.copy(signature = action.value))
        is RegistrationAction.GuardianNameChanged ->
            current.copy(form = current.form.copy(guardianName = action.value))
        is RegistrationAction.GuardianPhoneChanged ->
            current.copy(form = current.form.copy(guardianPhone = action.value))
        else -> reduceRegistrationNavAction(current, action)
    }

private fun reduceChooseRole(
    current: RegistrationUiState,
    choice: RegistrationRoleChoice,
): RegistrationUiState {
    val isFullTeam =
        choice is RegistrationRoleChoice.Team &&
            current.detail.roles.firstOrNull { it.id == choice.id }?.isFull == true
    return if (isFullTeam) current else current.copy(form = current.form.copy(role = choice))
}

private fun reduceRegistrationNavAction(
    current: RegistrationUiState,
    action: RegistrationAction,
): RegistrationUiState =
    when (action) {
        RegistrationAction.Back ->
            if (current.previousStep != null && current.sendState != RegistrationSendState.Sending) {
                current.copy(
                    stepIndex = current.stepIndex - 1,
                    sendState = RegistrationSendState.Idle,
                )
            } else {
                current
            }
        RegistrationAction.RequestCancel -> current.copy(showDiscardDialog = true)
        RegistrationAction.DismissCancelDialog -> current.copy(showDiscardDialog = false)
        RegistrationAction.OpenPay ->
            if (current.result != null) current.copy(showPayScreen = true) else current
        RegistrationAction.ClosePay -> current.copy(showPayScreen = false)
        else -> current
    }
