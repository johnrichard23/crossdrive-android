package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.Serializable

@Serializable
data class StoriesPageDto(
    val items: List<StoryDto> = emptyList(),
    val nextCursor: String? = null,
)

@Serializable
data class StoryDto(
    val id: String? = null,
    val kind: String? = null,
    val title: String? = null,
    val summary: String? = null,
    val byline: String? = null,
    val publishedAt: String? = null,
    val paragraphs: List<String> = emptyList(),
    val quote: String? = null,
    val quoteCaption: String? = null,
    val filmCredit: String? = null,
    val media: List<StoryMediaDto> = emptyList(),
    val nextTrip: EventDto? = null,
)

@Serializable
data class StoryMediaDto(
    val id: String? = null,
    val kind: String? = null,
    val url: String? = null,
    val thumbnailURL: String? = null,
    val caption: String? = null,
    val hasConsent: Boolean? = null,
)
