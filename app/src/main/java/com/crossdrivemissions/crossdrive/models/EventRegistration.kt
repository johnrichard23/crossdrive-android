package com.crossdrivemissions.crossdrive.models

enum class RegistrationStatus {
    Going,
    Waitlisted,
}

data class EventRegistration(
    val status: RegistrationStatus,
    val waiverSigned: Boolean,
    val isPaid: Boolean,
)
