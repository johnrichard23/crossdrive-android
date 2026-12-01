package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.Serializable

@Serializable
data class MoneyDto(
    val amountMinor: Long? = null,
    val currency: String? = null,
)
