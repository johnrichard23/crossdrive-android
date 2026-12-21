package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.Serializable

@Serializable
data class PrayFeedDto(
    val today: PrayerItemDto? = null,
    val nation: NationToPrayDto? = null,
    val requests: List<PrayerItemDto> = emptyList(),
)

@Serializable
data class PrayerItemDto(
    val id: String? = null,
    val tag: String? = null,
    val body: String? = null,
    val prayedCount: Int? = null,
    val postedAt: String? = null,
)

@Serializable
data class NationToPrayDto(
    val id: String? = null,
    val name: String? = null,
    val country: String? = null,
    val population: Int? = null,
    val percentEvangelical: Double? = null,
    val photoURL: String? = null,
    val photoLicensed: Boolean? = null,
    val photoCredit: String? = null,
    val readMoreURL: String? = null,
    val prayedCount: Int? = null,
    val summary: String? = null,
    val religion: String? = null,
    val language: String? = null,
    val bibleStatus: String? = null,
    val prayerPoints: List<String> = emptyList(),
)
