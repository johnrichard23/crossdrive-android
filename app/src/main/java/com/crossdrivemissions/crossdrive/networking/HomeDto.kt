package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.Serializable

@Serializable
data class HomeFeedDto(
    val nextTrip: HomeNextTripDto? = null,
    val latestStory: HomeStoryDto? = null,
    val earlierStories: List<HomeStoryDto> = emptyList(),
)

@Serializable
data class HomeNextTripDto(
    val event: EventDto? = null,
    val fromPlace: String? = null,
    val me: HomeRegistrationDto? = null,
    val meetup: HomeMeetupDto? = null,
    val ready: Boolean? = null,
)

@Serializable
data class HomeRegistrationDto(
    val status: String? = null,
    val paid: Boolean? = null,
)

@Serializable
data class HomeMeetupDto(
    val point: String? = null,
    val time: String? = null,
)

@Serializable
data class HomeStoryDto(
    val id: String? = null,
    val kind: String? = null,
    val title: String? = null,
    val quote: String? = null,
    val madeBy: String? = null,
    val imageURL: String? = null,
    val filmURL: String? = null,
    val hasConsent: Boolean? = null,
)
