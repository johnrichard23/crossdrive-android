package com.crossdrivemissions.crossdrive.features.entry

enum class EmailValidationError {
    Empty,
    InvalidFormat,
}

enum class NameValidationError {
    Empty,
}

sealed interface PasswordValidationError {
    data object Empty : PasswordValidationError

    data class TooShort(
        val length: Int,
    ) : PasswordValidationError
}

/**
 * Pure email and NIST SP 800-63B password validation rules (docs/security.md §2.3).
 */
object EntryValidation {
    const val MIN_PASSWORD_LENGTH = 8

    fun validateEmail(raw: String): EmailValidationError? {
        val trimmed = raw.trim()
        val atIndex = trimmed.indexOf('@')
        val lastAtIndex = trimmed.lastIndexOf('@')
        return when {
            trimmed.isEmpty() -> EmailValidationError.Empty
            atIndex <= 0 || atIndex != lastAtIndex -> EmailValidationError.InvalidFormat
            else -> {
                val domain = trimmed.substring(atIndex + 1)
                val dotIndex = domain.indexOf('.')
                val validDomain =
                    dotIndex > 0 &&
                        dotIndex < domain.length - 1 &&
                        !domain.contains("..") &&
                        !trimmed.any { it.isWhitespace() }
                if (validDomain) null else EmailValidationError.InvalidFormat
            }
        }
    }

    fun validateName(raw: String): NameValidationError? =
        if (raw.trim().isEmpty()) NameValidationError.Empty else null

    fun validatePassword(
        raw: String,
        requireMinimumLength: Boolean = false,
    ): PasswordValidationError? =
        when {
            raw.isEmpty() -> PasswordValidationError.Empty
            requireMinimumLength && raw.length < MIN_PASSWORD_LENGTH ->
                PasswordValidationError.TooShort(raw.length)
            else -> null
        }
}
