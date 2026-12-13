package com.crossdrivemissions.crossdrive.features.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContactLegalLinksTest {
    @Test
    fun `mailto returns mailto URI for valid email`() {
        assertEquals(
            "mailto:hello@crossdrive.example",
            ContactLegalLinks.mailto("  hello@crossdrive.example  "),
        )
    }

    @Test
    fun `mailto returns null for invalid or blank address`() {
        assertNull(ContactLegalLinks.mailto(""))
        assertNull(ContactLegalLinks.mailto("not-an-email"))
        assertNull(ContactLegalLinks.mailto("hello @crossdrive.example"))
    }

    @Test
    fun `legalPages orders terms before privacy and rejects non-https urls`() {
        val pages =
            ContactLegalLinks.legalPages(
                termsUrl = "https://crossdrive.example/terms",
                privacyUrl = "https://crossdrive.example/privacy",
            )
        val filtered =
            ContactLegalLinks.legalPages(
                termsUrl = "http://insecure.example/terms",
                privacyUrl = "https://crossdrive.example/privacy",
            )

        assertEquals(
            listOf(
                LegalPage(LegalPageKind.Terms, "https://crossdrive.example/terms"),
                LegalPage(LegalPageKind.PrivacyPolicy, "https://crossdrive.example/privacy"),
            ),
            pages,
        )
        assertEquals(
            listOf(LegalPage(LegalPageKind.PrivacyPolicy, "https://crossdrive.example/privacy")),
            filtered,
        )
    }

    @Test
    fun `cleanVersion trims blanks and returns null when empty`() {
        assertEquals("0.1.0", AboutVersionFormatter.cleanVersion(" 0.1.0 "))
        assertNull(AboutVersionFormatter.cleanVersion("   "))
        assertNull(AboutVersionFormatter.cleanVersion(null))
    }
}
