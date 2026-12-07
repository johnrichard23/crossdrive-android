package com.crossdrivemissions.crossdrive.models

import androidx.compose.runtime.Immutable

@Immutable
sealed interface RegistrationRoleChoice {
    data object Anywhere : RegistrationRoleChoice

    data class Team(
        val id: String,
    ) : RegistrationRoleChoice
}

@Immutable
data class RegistrationSubmission(
    val role: String?,
    val phone: String,
    val messenger: String?,
    val isMinor: Boolean,
    val emergencyName: String,
    val emergencyPhone: String,
    val notes: String?,
    val signature: String,
    val guardianName: String?,
    val guardianPhone: String?,
    val waitlist: Boolean,
)

@Immutable
data class RegistrationResult(
    val id: String,
    val status: RegistrationStatus,
    val reference: String?,
    val permitRequired: Boolean,
)
