package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.Story
import com.crossdrivemissions.crossdrive.models.StoryKind
import com.crossdrivemissions.crossdrive.models.StoryMedia
import com.crossdrivemissions.crossdrive.models.StoryMediaKind
import com.crossdrivemissions.crossdrive.models.StoryNextTrip
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.Locale

data class StoriesPage(
    val items: List<Story>,
    val nextCursor: String? = null,
)

interface StoriesApi {
    /**
     * `GET /stories` (public): paginated list of mission stories.
     */
    suspend fun stories(cursor: String? = null): StoriesPage

    /**
     * `GET /stories/{id}` (public): full story details.
     */
    suspend fun story(id: String): Story
}

class RemoteStoriesApi(
    private val client: HttpClient,
    private val eventMapper: EventMapper = EventMapper(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : StoriesApi {
    override suspend fun stories(cursor: String?): StoriesPage {
        val cleanCursor = cursor?.trim()?.takeIf { it.isNotEmpty() }
        val path =
            if (cleanCursor == null) {
                "stories"
            } else {
                "stories?cursor=${RemoteEventsApi.pathSegment(cleanCursor)}"
            }
        val response = client.send(HttpRequest(method = HttpMethod.GET, path = path))
        val dto = decode<StoriesPageDto>(response.body)
        return StoriesPage(
            items = dto.items.mapNotNull { mapStory(it, eventMapper) },
            nextCursor = dto.nextCursor?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    override suspend fun story(id: String): Story {
        val trimmed = id.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") {
            throw NetworkError.NotFound()
        }
        val response =
            client.send(
                HttpRequest(
                    method = HttpMethod.GET,
                    path = "stories/${RemoteEventsApi.pathSegment(trimmed)}",
                ),
            )
        val dto = decode<StoryDto>(response.body)
        return mapStory(dto, eventMapper) ?: throw NetworkError.NotFound()
    }

    private inline fun <reified T> decode(body: String): T =
        try {
            json.decodeFromString<T>(body)
        } catch (error: SerializationException) {
            throw NetworkError.Decoding(cause = error)
        } catch (error: IllegalArgumentException) {
            throw NetworkError.Decoding(cause = error)
        }
}

private fun mapStory(
    dto: StoryDto,
    eventMapper: EventMapper,
): Story? {
    val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
    val title = dto.title?.trim()?.takeIf { it.isNotEmpty() }
    val publishedAt = dto.publishedAt?.let { runCatching { Instant.parse(it.trim()) }.getOrNull() }
    return if (id == null || title == null || publishedAt == null) {
        null
    } else {
        Story(
            id = id,
            kind = mapStoryKind(dto.kind),
            title = title,
            summary = dto.summary?.trim().orEmpty(),
            byline = dto.byline?.trim()?.takeIf { it.isNotEmpty() },
            publishedAt = publishedAt,
            paragraphs = dto.paragraphs.map { it.trim() }.filter { it.isNotEmpty() },
            quote = dto.quote?.trim()?.takeIf { it.isNotEmpty() },
            quoteCaption = dto.quoteCaption?.trim()?.takeIf { it.isNotEmpty() },
            filmCredit = dto.filmCredit?.trim()?.takeIf { it.isNotEmpty() },
            media = dto.media.mapNotNull { mapStoryMedia(it, eventMapper) },
            nextTrip = dto.nextTrip?.let { mapNextTrip(it, eventMapper) },
        )
    }
}

private fun mapStoryKind(raw: String?): StoryKind? =
    when (raw?.trim()?.lowercase(Locale.ROOT)) {
        "trip" -> StoryKind.Trip
        "camp" -> StoryKind.Camp
        "conference" -> StoryKind.Conference
        "workshop" -> StoryKind.Workshop
        "sponsorship" -> StoryKind.Sponsorship
        else -> null
    }

private fun mapStoryMedia(
    dto: StoryMediaDto,
    eventMapper: EventMapper,
): StoryMedia? {
    val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
    val url = eventMapper.httpsUrlOrNull(dto.url)
    return if (id == null || url == null) {
        null
    } else {
        val kind =
            if (dto.kind.equals("video", ignoreCase = true)) {
                StoryMediaKind.Video
            } else {
                StoryMediaKind.Photo
            }
        StoryMedia(
            id = id,
            kind = kind,
            url = url,
            thumbnailUrl = eventMapper.httpsUrlOrNull(dto.thumbnailURL),
            caption = dto.caption?.trim()?.takeIf { it.isNotEmpty() },
            hasConsent = dto.hasConsent == true,
        )
    }
}

private fun mapNextTrip(
    dto: EventDto,
    eventMapper: EventMapper,
): StoryNextTrip? =
    eventMapper.model(dto)?.let { event ->
        StoryNextTrip(
            eventId = event.id,
            title = event.title,
            dateRangeLabel = event.dateRangeLabel,
            heroImageUrl = event.heroImageUrl,
        )
    }
