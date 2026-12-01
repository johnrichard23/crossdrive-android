package com.crossdrivemissions.crossdrive.models

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {
    private data class Case(
        val name: String,
        val money: Money,
        val expected: String,
    )

    @Test
    fun `formatted formats centavos into pesos without decimal places on whole amounts`() {
        val cases =
            listOf(
                Case("whole pesos", Money(amountMinor = 150_000L, currency = "PHP"), "₱1,500"),
                Case("pesos with centavos", Money(amountMinor = 150_050L, currency = "PHP"), "₱1,500.50"),
                Case("zero pesos", Money(amountMinor = 0L, currency = "PHP"), "₱0"),
                Case("sub-peso centavos", Money(amountMinor = 75L, currency = "PHP"), "₱0.75"),
                Case("lowercase trimmed currency", Money(amountMinor = 150_000L, currency = " php "), "₱1,500"),
                Case("blank currency falls back to PHP", Money(amountMinor = 50_000L, currency = ""), "₱500"),
                Case("invalid currency falls back to PHP", Money(amountMinor = 25_000L, currency = "PESO"), "₱250"),
            )

        for (case in cases) {
            assertEquals(case.name, case.expected, case.money.formatted)
        }
    }
}
