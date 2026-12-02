package com.crossdrivemissions.crossdrive.features.entry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EntryValidationTest {
    private data class EmailCase(
        val input: String,
        val expected: EmailValidationError?,
    )

    private data class PasswordCase(
        val input: String,
        val requireMin: Boolean,
        val expected: PasswordValidationError?,
    )

    @Test
    fun `validateEmail checks empty whitespace and domain format`() {
        val cases =
            listOf(
                EmailCase("", EmailValidationError.Empty),
                EmailCase("   ", EmailValidationError.Empty),
                EmailCase("joy", EmailValidationError.InvalidFormat),
                EmailCase("joy@", EmailValidationError.InvalidFormat),
                EmailCase("@example.com", EmailValidationError.InvalidFormat),
                EmailCase("joy@example", EmailValidationError.InvalidFormat),
                EmailCase("joy@example..com", EmailValidationError.InvalidFormat),
                EmailCase("joy @example.com", EmailValidationError.InvalidFormat),
                EmailCase(" joy@example.com ", null),
                EmailCase("a@b.ph", null),
            )

        for (case in cases) {
            assertEquals("email='${case.input}'", case.expected, EntryValidation.validateEmail(case.input))
        }
    }

    @Test
    fun `validatePassword enforces non-empty on sign-in and 8-char NIST rule on sign-up`() {
        val cases =
            listOf(
                PasswordCase("", requireMin = false, expected = PasswordValidationError.Empty),
                PasswordCase("12345", requireMin = false, expected = null),
                PasswordCase("", requireMin = true, expected = PasswordValidationError.Empty),
                PasswordCase("12345", requireMin = true, expected = PasswordValidationError.TooShort(5)),
                PasswordCase("correct horse", requireMin = true, expected = null),
            )

        for (case in cases) {
            assertEquals(
                "pw='${case.input}' min=${case.requireMin}",
                case.expected,
                EntryValidation.validatePassword(case.input, requireMinimumLength = case.requireMin),
            )
        }
    }

    @Test
    fun `validateName requires non-blank name`() {
        assertEquals(NameValidationError.Empty, EntryValidation.validateName(""))
        assertEquals(NameValidationError.Empty, EntryValidation.validateName("   "))
        assertNull(EntryValidation.validateName("Joy Bañares"))
    }
}
