package com.crossdrivemissions.crossdrive.models

import androidx.compose.runtime.Immutable

enum class MemberProfileField {
    Name,
    Mobile,
    EmergencyName,
    EmergencyMobile,
}

enum class MemberProfileError {
    NameRequired,
    EmergencyNameRequired,
    InvalidMobile,
}

/**
 * The signed-in person's own details for Edit profile (S26 / iOS MemberProfile.swift).
 */
@Immutable
data class MemberProfile(
    val name: String,
    val mobile: String,
    val email: String,
    val emergencyName: String,
    val emergencyMobile: String,
) {
    val errors: Map<MemberProfileField, MemberProfileError>
        get() =
            buildMap {
                if (name.trim().isEmpty()) {
                    put(MemberProfileField.Name, MemberProfileError.NameRequired)
                }
                if (mobile.trim().isNotEmpty() && normalizePhilippineMobile(mobile) == null) {
                    put(MemberProfileField.Mobile, MemberProfileError.InvalidMobile)
                }
                val hasEmergency =
                    emergencyName.trim().isNotEmpty() || emergencyMobile.trim().isNotEmpty()
                if (hasEmergency) {
                    if (emergencyName.trim().isEmpty()) {
                        put(MemberProfileField.EmergencyName, MemberProfileError.EmergencyNameRequired)
                    }
                    if (normalizePhilippineMobile(emergencyMobile) == null) {
                        put(MemberProfileField.EmergencyMobile, MemberProfileError.InvalidMobile)
                    }
                }
            }

    val normalized: MemberProfile
        get() =
            MemberProfile(
                name = name.trim(),
                mobile = normalizePhilippineMobile(mobile) ?: mobile.trim(),
                email = email,
                emergencyName = emergencyName.trim(),
                emergencyMobile = normalizePhilippineMobile(emergencyMobile) ?: emergencyMobile.trim(),
            )

    companion object {
        private const val LOCAL_LENGTH = 11
        private const val INTL_LENGTH = 12
        private const val TEN_DIGIT_LENGTH = 10

        val Empty: MemberProfile =
            MemberProfile(
                name = "",
                mobile = "",
                email = "",
                emergencyName = "",
                emergencyMobile = "",
            )

        /**
         * Accepts 09XXXXXXXXX, +639XXXXXXXXX, 639XXXXXXXXX, or 9XXXXXXXXX (ignoring spaces/dashes)
         * and normalizes to 09XXXXXXXXX. Returns null when invalid.
         */
        fun normalizePhilippineMobile(raw: String): String? {
            val digits = raw.filter { it.isDigit() }
            return when {
                digits.length == LOCAL_LENGTH && digits.startsWith("09") -> digits
                digits.length == INTL_LENGTH && digits.startsWith("639") -> "0${digits.drop(2)}"
                digits.length == TEN_DIGIT_LENGTH && digits.startsWith("9") -> "0$digits"
                else -> null
            }
        }
    }
}
