package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.Serializable

@Serializable
internal data class RegistrationRequestDto(
    val role: String? = null,
    val phone: String,
    val messenger: String? = null,
    val isMinor: Boolean,
    val emergencyName: String,
    val emergencyPhone: String,
    val notes: String? = null,
    val signature: String,
    val guardianName: String? = null,
    val guardianPhone: String? = null,
    val waitlist: Boolean,
)

@Serializable
internal data class RegistrationResponseDto(
    val id: String? = null,
    val status: String? = null,
    val reference: String? = null,
    val permit: Boolean? = null,
)
