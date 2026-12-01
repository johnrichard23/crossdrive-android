package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.Serializable

@Serializable
data class EventDto(
    val id: String? = null,
    val kind: String? = null,
    val title: String? = null,
    val place: String? = null,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val travelTime: String? = null,
    val fee: MoneyDto? = null,
    val capacity: Int? = null,
    val registeredCount: Int? = null,
    val status: String? = null,
    val heroImageURL: String? = null,
)
