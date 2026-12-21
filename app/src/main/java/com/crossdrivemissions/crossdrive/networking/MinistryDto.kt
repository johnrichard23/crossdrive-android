package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.Serializable

@Serializable
data class MinistryDto(
    val id: String? = null,
    val kind: String? = null,
    val name: String? = null,
    val schedule: String? = null,
    val place: String? = null,
    val summary: String? = null,
    val imageURL: String? = null,
    val photos: List<String> = emptyList(),
    val partner: String? = null,
    val fund: MinistryFundDto? = null,
)

@Serializable
data class MinistryFundDto(
    val kidsPaid: Int? = null,
    val kidsGoal: Int? = null,
    val raised: MoneyDto? = null,
    val goal: MoneyDto? = null,
    val costs: List<MinistryFundCostDto> = emptyList(),
)

@Serializable
data class MinistryFundCostDto(
    val title: String? = null,
    val amount: MoneyDto? = null,
)

@Serializable
data class MinistryDetailDto(
    val ministry: MinistryDto? = null,
    val photos: List<MinistryPhotoDto> = emptyList(),
    val updates: List<MinistryUpdateDto> = emptyList(),
    val prayer: MinistryPrayerDto? = null,
    val need: MinistryNeedDto? = null,
)

@Serializable
data class MinistryPhotoDto(
    val url: String? = null,
    val caption: String? = null,
)

@Serializable
data class MinistryUpdateDto(
    val id: String? = null,
    val postedAt: String? = null,
    val text: String? = null,
    val imageURL: String? = null,
)

@Serializable
data class MinistryPrayerDto(
    val id: String? = null,
    val body: String? = null,
    val prayedCount: Int? = null,
)

@Serializable
data class MinistryNeedDto(
    val title: String? = null,
    val raised: MoneyDto? = null,
    val goal: MoneyDto? = null,
)
