package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.Serializable

@Serializable
data class CreatePledgeRequestDto(
    val frequency: String,
    val amountMinor: Long,
    val currency: String,
)

@Serializable
data class PledgeResponseDto(
    val reference: String? = null,
    val frequency: String? = null,
    val amountMinor: Long? = null,
    val gcashNumber: String? = null,
    val accountName: String? = null,
    val bankName: String? = null,
    val bankAccount: String? = null,
)

@Serializable
data class MarkGiftSentRequestDto(
    val remindMonthly: Boolean,
)
