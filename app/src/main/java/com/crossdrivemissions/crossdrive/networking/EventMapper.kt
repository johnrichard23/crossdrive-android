package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import java.net.URI
import java.time.Instant
import java.util.Currency
import java.util.Locale

/**
 * Maps EventDto into Event domain models.
 * Unreadable events or non-HTTPS hero URLs are dropped rather than failing the list.
 */
class EventMapper {
    fun model(dto: EventDto): Event? {
        val id = dto.id?.takeIf { it.isNotBlank() }
        val title = dto.title?.takeIf { it.isNotBlank() }
        val startsAt = parseInstant(dto.startsAt)
        return if (id == null || title == null || startsAt == null) {
            null
        } else {
            Event(
                id = id,
                kind = EventKind.fromApi(dto.kind),
                title = title,
                place = dto.place?.takeIf { it.isNotBlank() },
                startsAt = startsAt,
                endsAt = parseInstant(dto.endsAt),
                travelTime = dto.travelTime?.takeIf { it.isNotBlank() },
                fee = dto.fee?.let(::mapMoney),
                capacity = dto.capacity?.takeIf { it > 0 },
                registeredCount = (dto.registeredCount ?: 0).coerceAtLeast(0),
                isClosed = dto.status == "full" || dto.status == "closed",
                isFull = dto.status == "full",
                heroImageUrl = httpsUrlOrNull(dto.heroImageURL),
            )
        }
    }

    fun models(dtos: List<EventDto>): List<Event> = dtos.mapNotNull(::model).sortedBy { it.startsAt }

    private fun mapMoney(dto: MoneyDto): Money? =
        dto.amountMinor?.let { amount ->
            val normalized = dto.currency?.trim()?.uppercase(Locale.ROOT)
            val safeCurrency = normalized?.takeIf(::isValidCurrency) ?: DEFAULT_CURRENCY
            Money(amountMinor = amount, currency = safeCurrency)
        }

    private fun isValidCurrency(code: String): Boolean =
        runCatching { Currency.getInstance(code) }.isSuccess

    private fun parseInstant(raw: String?): Instant? =
        raw?.takeIf { it.isNotBlank() }?.let { value ->
            runCatching { Instant.parse(value) }.getOrNull()
        }

    internal fun httpsUrlOrNull(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() }?.let { value ->
            val uri = runCatching { URI.create(value) }.getOrNull()
            val isHttps = uri?.scheme?.equals("https", ignoreCase = true) == true
            val hasHost = !uri?.host.isNullOrBlank()
            if (isHttps && hasHost) value else null
        }

    private companion object {
        const val DEFAULT_CURRENCY = "PHP"
    }
}
