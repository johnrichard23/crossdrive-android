package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.Gift
import com.crossdrivemissions.crossdrive.models.GiftFrequency
import com.crossdrivemissions.crossdrive.models.Pledge
import com.crossdrivemissions.crossdrive.models.PledgeBank
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

interface GivingApi {
    /**
     * `POST /ministries/{id}/pledges` (signed in): saves a gift pledge and returns payment instructions.
     */
    suspend fun createPledge(
        ministryId: String,
        gift: Gift,
        idempotencyKey: String,
    ): Pledge

    /**
     * `POST /pledges/{ref}/sent` (signed in): notifies CrossDrive the donor sent the gift externally.
     */
    suspend fun markGiftSent(
        reference: String,
        remindMonthly: Boolean,
    )
}

class RemoteGivingApi(
    private val client: HttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : GivingApi {
    override suspend fun createPledge(
        ministryId: String,
        gift: Gift,
        idempotencyKey: String,
    ): Pledge {
        val trimmedId = validatePathId(ministryId)
        val payload =
            json.encodeToString(
                CreatePledgeRequestDto(
                    frequency = gift.frequency.toApiValue(),
                    amountMinor = gift.amount.amountMinor,
                    currency = gift.amount.currency,
                ),
            )
        val response =
            client.send(
                HttpRequest(
                    method = HttpMethod.POST,
                    path = "ministries/${RemoteEventsApi.pathSegment(trimmedId)}/pledges",
                    body = payload,
                    headers = mapOf("Idempotency-Key" to idempotencyKey),
                ),
            )
        val dto = decode<PledgeResponseDto>(response.body)
        return mapPledgeResponse(dto, fallbackGift = gift)
    }

    override suspend fun markGiftSent(
        reference: String,
        remindMonthly: Boolean,
    ) {
        val trimmedRef = validatePathId(reference)
        val payload = json.encodeToString(MarkGiftSentRequestDto(remindMonthly = remindMonthly))
        client.send(
            HttpRequest(
                method = HttpMethod.POST,
                path = "pledges/${RemoteEventsApi.pathSegment(trimmedRef)}/sent",
                body = payload,
            ),
        )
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

private const val CENTAVOS_PER_PESO = 100L

private fun validatePathId(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") {
        throw NetworkError.NotFound()
    }
    return trimmed
}

private fun GiftFrequency.toApiValue(): String =
    when (this) {
        GiftFrequency.Once -> "once"
        GiftFrequency.Monthly -> "monthly"
        GiftFrequency.Yearly -> "yearly"
    }

private fun parseGiftFrequency(raw: String?): GiftFrequency? =
    when (raw?.trim()?.lowercase(Locale.ROOT)) {
        "once" -> GiftFrequency.Once
        "monthly" -> GiftFrequency.Monthly
        "yearly" -> GiftFrequency.Yearly
        else -> null
    }

private fun mapPledgeResponse(
    dto: PledgeResponseDto,
    fallbackGift: Gift,
): Pledge {
    val reference = dto.reference?.trim()?.takeIf { it.isNotEmpty() }
    val gcash = dto.gcashNumber?.trim()?.takeIf { it.isNotEmpty() }
    val accountName = dto.accountName?.trim()?.takeIf { it.isNotEmpty() }
    if (reference == null || gcash == null || accountName == null) {
        throw NetworkError.Decoding()
    }
    val bankName = dto.bankName?.trim()?.takeIf { it.isNotEmpty() }
    val bankAccount = dto.bankAccount?.trim()?.takeIf { it.isNotEmpty() }
    val bank = if (bankName != null && bankAccount != null) PledgeBank(name = bankName, account = bankAccount) else null
    val frequency = parseGiftFrequency(dto.frequency) ?: fallbackGift.frequency
    val pesos = dto.amountMinor?.let { (it / CENTAVOS_PER_PESO).toInt() }?.takeIf { it > 0 } ?: fallbackGift.pesos
    return Pledge(
        reference = reference,
        gift = Gift(frequency = frequency, pesos = pesos),
        gcashNumber = gcash,
        accountName = accountName,
        bank = bank,
    )
}
