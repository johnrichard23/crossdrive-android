package com.crossdrivemissions.crossdrive.models

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Monetary amount in integer minor units (centavos) plus ISO 4217 currency code (Constitution §II).
 * Never uses Double or Float.
 */
data class Money(
    val amountMinor: Long,
    val currency: String = "PHP",
) {
    /**
     * Formats whole pesos as "₱1,500" or with centavos as "₱1,500.50".
     * Invalid or blank ISO codes fall back to PHP so UI rendering never throws.
     */
    val formatted: String
        get() {
            val normalized = currency.trim().uppercase(Locale.ROOT)
            val resolvedCurrency =
                runCatching { Currency.getInstance(normalized) }
                    .getOrElse { Currency.getInstance(DEFAULT_CURRENCY) }
            val fractionDigits = if (amountMinor % CENTAVOS_PER_PESO == 0L) 0 else 2
            val formatter = NumberFormat.getCurrencyInstance(PH_LOCALE)
            formatter.currency = resolvedCurrency
            formatter.minimumFractionDigits = fractionDigits
            formatter.maximumFractionDigits = fractionDigits
            if (resolvedCurrency.currencyCode == DEFAULT_CURRENCY && formatter is DecimalFormat) {
                val symbols = formatter.decimalFormatSymbols
                symbols.currencySymbol = "₱"
                formatter.decimalFormatSymbols = symbols
            }
            return formatter.format(BigDecimal.valueOf(amountMinor, 2))
        }

    private companion object {
        const val CENTAVOS_PER_PESO = 100L
        const val DEFAULT_CURRENCY = "PHP"
        val PH_LOCALE: Locale = Locale.Builder().setLanguage("en").setRegion("PH").build()
    }
}
