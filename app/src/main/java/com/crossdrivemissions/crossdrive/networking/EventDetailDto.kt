package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EventDetailDto(
    val event: EventDto? = null,
    val summary: String? = null,
    val background: String? = null,
    val photos: List<String>? = null,
    val roles: List<RoleDto>? = null,
    val people: Int? = null,
    val location: LocationDto? = null,
    val covers: List<CoverDto>? = null,
    val notCovered: String? = null,
    val bringList: List<String>? = null,
    @SerialName("me") val registration: MeDto? = null,
    val meetup: MeetupDto? = null,
    val waiver: WaiverDto? = null,
    val pay: PayDto? = null,
) {
    @Serializable
    data class RoleDto(
        val id: String? = null,
        val name: String? = null,
        val summary: String? = null,
        val icon: String? = null,
        val slotsLeft: Int? = null,
    )

    @Serializable
    data class WaiverDto(
        val text: String? = null,
        val pdfUrl: String? = null,
    )

    @Serializable
    data class PayDto(
        val qrUrl: String? = null,
        val gcash: String? = null,
    )

    @Serializable
    data class CoverDto(
        val id: String? = null,
        val name: String? = null,
        val icon: String? = null,
    )

    @Serializable
    data class LocationDto(
        val name: String? = null,
        val area: String? = null,
        val latitude: Double? = null,
        val longitude: Double? = null,
    )

    @Serializable
    data class MeDto(
        val status: String? = null,
        val waiverSigned: Boolean? = null,
        val paid: Boolean? = null,
    )

    @Serializable
    data class MeetupDto(
        val point: String? = null,
        val time: String? = null,
    )
}
