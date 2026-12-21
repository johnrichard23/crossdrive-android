package com.crossdrivemissions.crossdrive.models

import androidx.compose.runtime.Immutable

enum class GiftFrequency {
    Once,
    Monthly,
    Yearly,
}

/**
 * A gift amount in whole PHP pesos, converted to integer centavos in [amount].
 * Never uses Double or Float for money (Constitution §II).
 */
@Immutable
data class Gift(
    val frequency: GiftFrequency,
    val pesos: Int,
) {
    val amount: Money
        get() = Money(amountMinor = pesos.toLong() * CENTAVOS_PER_PESO, currency = "PHP")

    private companion object {
        const val CENTAVOS_PER_PESO = 100L
    }
}

@Immutable
data class PledgeBank(
    val name: String,
    val account: String,
)

@Immutable
data class Pledge(
    val reference: String,
    val gift: Gift,
    val gcashNumber: String,
    val accountName: String,
    val bank: PledgeBank? = null,
)
