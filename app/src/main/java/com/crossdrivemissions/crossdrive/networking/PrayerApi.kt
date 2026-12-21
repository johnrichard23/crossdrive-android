package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.NationToPray
import com.crossdrivemissions.crossdrive.models.PrayFeed
import com.crossdrivemissions.crossdrive.models.PrayerItem
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.Instant

interface PrayerApi {
    /**
     * `GET /prayer`: today's prayer item, nation of the day, and prayer requests.
     */
    suspend fun feed(): PrayFeed

    /**
     * `POST /prayer/{id}/prayed` (signed in): records that the user prayed for an item.
     */
    suspend fun markPrayed(id: String)
}

class RemotePrayerApi(
    private val client: HttpClient,
    private val eventMapper: EventMapper = EventMapper(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : PrayerApi {
    override suspend fun feed(): PrayFeed {
        val response = client.send(HttpRequest(method = HttpMethod.GET, path = "prayer"))
        val dto =
            try {
                json.decodeFromString<PrayFeedDto>(response.body)
            } catch (error: SerializationException) {
                throw NetworkError.Decoding(cause = error)
            } catch (error: IllegalArgumentException) {
                throw NetworkError.Decoding(cause = error)
            }
        return PrayFeed(
            today = dto.today?.let(::mapItem),
            nation = dto.nation?.let(::mapNation),
            requests = dto.requests.mapNotNull(::mapItem),
        )
    }

    override suspend fun markPrayed(id: String) {
        val trimmed = id.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") {
            throw NetworkError.NotFound()
        }
        client.send(
            HttpRequest(
                method = HttpMethod.POST,
                path = "prayer/${RemoteEventsApi.pathSegment(trimmed)}/prayed",
                body = "{}",
            ),
        )
    }

    private fun mapItem(dto: PrayerItemDto): PrayerItem? {
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
        val body = dto.body?.trim()?.takeIf { it.isNotEmpty() }
        return if (id == null || body == null) {
            null
        } else {
            PrayerItem(
                id = id,
                tag = dto.tag?.trim()?.takeIf { it.isNotEmpty() },
                body = body,
                prayedCount = (dto.prayedCount ?: 0).coerceAtLeast(0),
                postedAt = dto.postedAt?.let(::parseInstant),
            )
        }
    }

    private fun mapNation(dto: NationToPrayDto): NationToPray? {
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
        val name = dto.name?.trim()?.takeIf { it.isNotEmpty() }
        return if (id == null || name == null) {
            null
        } else {
            NationToPray(
                id = id,
                name = name,
                country = dto.country?.trim().orEmpty(),
                population = (dto.population ?: 0).coerceAtLeast(0),
                percentEvangelical = dto.percentEvangelical,
                photoUrl = eventMapper.httpsUrlOrNull(dto.photoURL),
                photoLicensed = dto.photoLicensed == true,
                photoCredit = dto.photoCredit?.trim()?.takeIf { it.isNotEmpty() },
                readMoreUrl = eventMapper.httpsUrlOrNull(dto.readMoreURL),
                prayedCount = (dto.prayedCount ?: 0).coerceAtLeast(0),
                summary = dto.summary?.trim()?.takeIf { it.isNotEmpty() },
                religion = dto.religion?.trim()?.takeIf { it.isNotEmpty() },
                language = dto.language?.trim()?.takeIf { it.isNotEmpty() },
                bibleStatus = dto.bibleStatus?.trim()?.takeIf { it.isNotEmpty() },
                prayerPoints = dto.prayerPoints.map { it.trim() }.filter { it.isNotEmpty() },
            )
        }
    }

    private fun parseInstant(raw: String): Instant? = runCatching { Instant.parse(raw.trim()) }.getOrNull()
}
