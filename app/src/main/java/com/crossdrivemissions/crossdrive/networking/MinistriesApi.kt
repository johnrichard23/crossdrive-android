package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.MinistryDetail
import com.crossdrivemissions.crossdrive.models.MinistryFund
import com.crossdrivemissions.crossdrive.models.MinistryFundCost
import com.crossdrivemissions.crossdrive.models.MinistryKind
import com.crossdrivemissions.crossdrive.models.MinistryNeed
import com.crossdrivemissions.crossdrive.models.MinistryPhoto
import com.crossdrivemissions.crossdrive.models.MinistryPrayer
import com.crossdrivemissions.crossdrive.models.MinistryUpdate
import com.crossdrivemissions.crossdrive.models.Money
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.Currency
import java.util.Locale

interface MinistriesApi {
    /**
     * `GET /ministries` (public): list of CrossDrive ministries.
     */
    suspend fun ministries(): List<Ministry>

    /**
     * `GET /ministries/{id}` (public): full details for one ministry.
     */
    suspend fun ministry(id: String): MinistryDetail
}

class RemoteMinistriesApi(
    private val client: HttpClient,
    private val eventMapper: EventMapper = EventMapper(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : MinistriesApi {
    override suspend fun ministries(): List<Ministry> {
        val response = client.send(HttpRequest(method = HttpMethod.GET, path = "ministries"))
        val dtos = decode<List<MinistryDto>>(response.body)
        return dtos.mapNotNull(::mapMinistry)
    }

    override suspend fun ministry(id: String): MinistryDetail {
        val trimmed = id.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") {
            throw NetworkError.NotFound()
        }
        val response =
            client.send(
                HttpRequest(
                    method = HttpMethod.GET,
                    path = "ministries/${RemoteEventsApi.pathSegment(trimmed)}",
                ),
            )
        val dto = decode<MinistryDetailDto>(response.body)
        val ministry = dto.ministry?.let(::mapMinistry) ?: throw NetworkError.NotFound()
        return MinistryDetail(
            ministry = ministry,
            photos = dto.photos.mapNotNull(::mapPhoto),
            updates = dto.updates.mapNotNull(::mapUpdate),
            prayer = dto.prayer?.let(::mapPrayer),
            need = dto.need?.let(::mapNeed),
        )
    }

    private fun mapMinistry(dto: MinistryDto): Ministry? {
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
        val name = dto.name?.trim()?.takeIf { it.isNotEmpty() }
        return if (id == null || name == null) {
            null
        } else {
            Ministry(
                id = id,
                name = name,
                schedule = dto.schedule?.trim()?.takeIf { it.isNotEmpty() },
                place = dto.place?.trim()?.takeIf { it.isNotEmpty() },
                summary = dto.summary?.trim().orEmpty(),
                imageUrl = eventMapper.httpsUrlOrNull(dto.imageURL),
                kind = mapMinistryKind(dto.kind),
                photoUrls = dto.photos.mapNotNull(eventMapper::httpsUrlOrNull),
                partner = dto.partner?.trim()?.takeIf { it.isNotEmpty() },
                fund = dto.fund?.let(::mapFund),
            )
        }
    }

    private fun mapFund(dto: MinistryFundDto): MinistryFund =
        MinistryFund(
            kidsPaid = (dto.kidsPaid ?: 0).coerceAtLeast(0),
            kidsGoal = (dto.kidsGoal ?: 0).coerceAtLeast(0),
            raised = dto.raised?.let(::mapMinistryMoney),
            goal = dto.goal?.let(::mapMinistryMoney),
            costs = dto.costs.mapNotNull(::mapCost),
        )

    private fun mapCost(dto: MinistryFundCostDto): MinistryFundCost? {
        val title = dto.title?.trim()?.takeIf { it.isNotEmpty() }
        val amount = dto.amount?.let(::mapMinistryMoney)
        return if (title == null || amount == null) null else MinistryFundCost(title = title, amount = amount)
    }

    private fun mapPhoto(dto: MinistryPhotoDto): MinistryPhoto? =
        eventMapper.httpsUrlOrNull(dto.url)?.let { url ->
            MinistryPhoto(url = url, caption = dto.caption?.trim().orEmpty())
        }

    private fun mapUpdate(dto: MinistryUpdateDto): MinistryUpdate? {
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
        val text = dto.text?.trim()?.takeIf { it.isNotEmpty() }
        return if (id == null || text == null) {
            null
        } else {
            MinistryUpdate(
                id = id,
                text = text,
                postedAt = dto.postedAt?.let { runCatching { Instant.parse(it.trim()) }.getOrNull() },
                imageUrl = eventMapper.httpsUrlOrNull(dto.imageURL),
            )
        }
    }

    private fun mapPrayer(dto: MinistryPrayerDto): MinistryPrayer? {
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
        val body = dto.body?.trim()?.takeIf { it.isNotEmpty() }
        return if (id == null || body == null) {
            null
        } else {
            MinistryPrayer(id = id, body = body, prayedCount = (dto.prayedCount ?: 0).coerceAtLeast(0))
        }
    }

    private fun mapNeed(dto: MinistryNeedDto): MinistryNeed? {
        val title = dto.title?.trim()?.takeIf { it.isNotEmpty() }
        val raised = dto.raised?.let(::mapMinistryMoney)
        val goal = dto.goal?.let(::mapMinistryMoney)
        return if (title == null || raised == null || goal == null) {
            null
        } else {
            MinistryNeed(title = title, raised = raised, goal = goal)
        }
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

private fun mapMinistryKind(raw: String?): MinistryKind =
    when (raw?.trim()?.lowercase(Locale.ROOT)) {
        "biblestudy", "bible_study" -> MinistryKind.BibleStudy
        "school" -> MinistryKind.School
        "skill" -> MinistryKind.Skill
        else -> MinistryKind.Other
    }

private fun mapMinistryMoney(dto: MoneyDto): Money? =
    dto.amountMinor?.let { amount ->
        val normalized = dto.currency?.trim()?.uppercase(Locale.ROOT)
        val safeCurrency = normalized?.takeIf { runCatching { Currency.getInstance(it) }.isSuccess } ?: "PHP"
        Money(amountMinor = amount, currency = safeCurrency)
    }
