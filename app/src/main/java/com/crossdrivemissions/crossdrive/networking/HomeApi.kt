package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.features.home.HomeFeedUi
import com.crossdrivemissions.crossdrive.features.home.HomeStoryUi
import com.crossdrivemissions.crossdrive.features.home.HomeTripUi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

interface HomeApi {
    /**
     * `GET /home`: next trip, latest story, and earlier story covers.
     */
    suspend fun home(): HomeFeedUi
}

class RemoteHomeApi(
    private val client: HttpClient,
    private val eventMapper: EventMapper = EventMapper(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : HomeApi {
    override suspend fun home(): HomeFeedUi {
        val response = client.send(HttpRequest(method = HttpMethod.GET, path = "home"))
        val dto =
            try {
                json.decodeFromString<HomeFeedDto>(response.body)
            } catch (error: SerializationException) {
                throw NetworkError.Decoding(cause = error)
            } catch (error: IllegalArgumentException) {
                throw NetworkError.Decoding(cause = error)
            }
        return HomeFeedUi(
            nextTrip = dto.nextTrip?.let(::mapNextTrip),
            latestStory = dto.latestStory?.let { mapStory(it, defaultKindLabel = DEFAULT_LATEST_KIND_LABEL) },
            earlierStories = dto.earlierStories.mapNotNull { mapStory(it, defaultKindLabel = null) },
        )
    }

    private fun mapNextTrip(dto: HomeNextTripDto): HomeTripUi? {
        val event = dto.event?.let(eventMapper::model) ?: return null
        val zonedStart = event.startsAt.atZone(MANILA_ZONE)
        val fromPlace = dto.fromPlace?.trim()?.takeIf { it.isNotEmpty() }
        val destination = event.place?.trim()?.takeIf { it.isNotEmpty() }
        val placeLine =
            if (fromPlace != null && destination != null) {
                "$fromPlace to $destination"
            } else {
                event.placeLine
            }
        val statusChip =
            when (dto.me?.status?.lowercase(Locale.ROOT)) {
                "going" -> STATUS_GOING
                "cancelled" -> STATUS_CANCELLED
                else -> null
            }
        return HomeTripUi(
            eventId = event.id,
            dayNumber = DAY_FORMAT.format(zonedStart),
            monthAbbreviation = MONTH_ABBR_FORMAT.format(zonedStart).uppercase(Locale.US),
            spokenDate = SPOKEN_DATE_FORMAT.format(zonedStart),
            title = event.title,
            placeLine = placeLine,
            statusChip = statusChip,
            chips = listOfNotNull(event.daysAndNights, event.fee?.formatted, event.slotsLabel),
            heroImageUrl = event.heroImageUrl,
        )
    }

    private fun mapStory(
        dto: HomeStoryDto,
        defaultKindLabel: String?,
    ): HomeStoryUi? {
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
        val title = dto.title?.trim()?.takeIf { it.isNotEmpty() }
        return if (id == null || title == null) {
            null
        } else {
            val consentedImage =
                if (dto.hasConsent == true) {
                    eventMapper.httpsUrlOrNull(dto.imageURL)
                } else {
                    null
                }
            HomeStoryUi(
                id = id,
                kindLabel = mapStoryKind(dto.kind) ?: defaultKindLabel,
                title = title,
                quote = dto.quote?.trim().orEmpty(),
                madeBy = dto.madeBy?.trim()?.takeIf { it.isNotEmpty() },
                imageUrl = consentedImage,
                hasFilm = eventMapper.httpsUrlOrNull(dto.filmURL) != null,
            )
        }
    }

    private fun mapStoryKind(raw: String?): String? =
        when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "trip" -> "Mission trip"
            "camp" -> "Camp"
            "conference" -> "Conference"
            else -> null
        }

    private companion object {
        const val DEFAULT_LATEST_KIND_LABEL = "Mission trip"
        const val STATUS_GOING = "Going"
        const val STATUS_CANCELLED = "Cancelled"
        val MANILA_ZONE: ZoneId = ZoneId.of("Asia/Manila")
        val DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d", Locale.US)
        val MONTH_ABBR_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", Locale.US)
        val SPOKEN_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM d", Locale.US)
    }
}
