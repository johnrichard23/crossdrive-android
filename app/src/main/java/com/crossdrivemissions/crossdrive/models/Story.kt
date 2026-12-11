package com.crossdrivemissions.crossdrive.models

import androidx.compose.runtime.Immutable
import java.time.Instant

enum class StoryKind {
    Trip,
    Camp,
    Conference,
    Workshop,
    Sponsorship,
}

enum class StoryMediaKind {
    Photo,
    Video,
}

sealed interface StoryMark {
    data object None : StoryMark

    data object Video : StoryMark

    data class Photos(
        val count: Int,
    ) : StoryMark
}

@Immutable
data class StoryMedia(
    val id: String,
    val kind: StoryMediaKind,
    val url: String,
    val thumbnailUrl: String? = null,
    val caption: String? = null,
    val hasConsent: Boolean = true,
)

@Immutable
data class StoryNextTrip(
    val eventId: String,
    val title: String,
    val dateRangeLabel: String,
    val heroImageUrl: String? = null,
)

@Immutable
data class Story(
    val id: String,
    val kind: StoryKind? = null,
    val title: String,
    val summary: String,
    val byline: String? = null,
    val publishedAt: Instant,
    val paragraphs: List<String> = emptyList(),
    val quote: String? = null,
    val quoteCaption: String? = null,
    val filmCredit: String? = null,
    val media: List<StoryMedia> = emptyList(),
    val nextTrip: StoryNextTrip? = null,
) {
    val consentedMedia: List<StoryMedia>
        get() = media.filter { it.hasConsent }

    val photos: List<StoryMedia>
        get() = consentedMedia.filter { it.kind == StoryMediaKind.Photo }

    val film: StoryMedia?
        get() =
            consentedMedia.firstOrNull {
                it.kind == StoryMediaKind.Video && it.url.startsWith("https://", ignoreCase = true)
            }

    val coverUrl: String?
        get() = photos.firstOrNull()?.url ?: film?.thumbnailUrl

    val mark: StoryMark
        get() =
            when {
                film != null -> StoryMark.Video
                photos.size > 1 -> StoryMark.Photos(photos.size)
                else -> StoryMark.None
            }
}
