package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.BringItem
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripLead
import com.crossdrivemissions.crossdrive.models.MyTripMeetup
import com.crossdrivemissions.crossdrive.models.MyTripPermit
import com.crossdrivemissions.crossdrive.models.MyTripSchedule
import com.crossdrivemissions.crossdrive.models.MyTripStatus
import com.crossdrivemissions.crossdrive.models.MyTripTeam
import com.crossdrivemissions.crossdrive.models.ScheduleItem
import com.crossdrivemissions.crossdrive.models.TripSummary
import java.time.Instant
import java.util.Currency
import java.util.Locale

private const val DEFAULT_CURRENCY = "PHP"
private const val MIN_LATITUDE = -90.0
private const val MAX_LATITUDE = 90.0
private const val MIN_LONGITUDE = -180.0
private const val MAX_LONGITUDE = 180.0

/**
 * Maps MyTripDto into MyTrip domain models (matching iOS MyTripMapper.swift).
 * Trips missing ids, name, dates, or a known status are dropped; optional fields are omitted.
 */
class MyTripMapper(
    private val eventMapper: EventMapper = EventMapper(),
) {
    fun trips(dtos: List<MyTripDto>): List<MyTrip> =
        dtos.mapNotNull(::trip).sortedBy { it.event.startsAt }

    fun trip(dto: MyTripDto): MyTrip? {
        val registration = dto.registration
        val registrationId = nonEmpty(registration?.id)
        val status = MyTripStatus.fromApi(registration?.status)
        val eventDto = dto.event
        val id = nonEmpty(eventDto?.id)
        val event = eventDto?.let { mapEvent(it, eventMapper) }
        val hasIds = registration != null && registrationId != null && status != null
        return if (hasIds && id != null && event != null) {
            MyTrip(
                id = id,
                registrationId = registrationId,
                status = status,
                waiverSigned = registration.waiverSigned ?: false,
                paid = registration.paid ?: false,
                permit =
                    registration.permit?.let { permit ->
                        nonEmpty(permit.name)?.let { name ->
                            MyTripPermit(name = name, signed = permit.signed ?: false)
                        }
                    },
                event = event,
                meetup = dto.meetup?.let(::mapMeetup),
                lead = dto.lead?.let(::mapPerson),
                team = dto.team?.let(::mapTeam),
                schedule = dto.schedule?.let(::mapSchedule),
                bring = dto.bring.orEmpty().mapNotNull(::mapBringItem),
                packed = dto.packed.orEmpty().filter { it.isNotBlank() }.toSet(),
                remindNightBefore = dto.remindNightBefore ?: false,
            )
        } else {
            null
        }
    }

    private fun mapBringItem(dto: MyTripDto.BringDto): BringItem? {
        val id = nonEmpty(dto.id)
        val title = nonEmpty(dto.title)
        return if (id != null && title != null) BringItem(id = id, title = title) else null
    }
}

private fun mapEvent(
    dto: MyTripDto.TripEventDto,
    eventMapper: EventMapper,
): TripSummary? {
    val name = nonEmpty(dto.name)
    val startsAt = parseInstant(dto.startsAt)
    val endsAt = parseInstant(dto.endsAt)
    return if (name != null && startsAt != null && endsAt != null) {
        TripSummary(
            kind = EventKind.fromApi(dto.kind),
            name = name,
            place = nonEmpty(dto.place),
            heroImageUrl = eventMapper.httpsUrlOrNull(dto.heroImageURL),
            startsAt = startsAt,
            endsAt = endsAt,
            fee = dto.fee?.let(::mapMoney),
            payBy = parseInstant(dto.payBy),
        )
    } else {
        null
    }
}

private fun mapMeetup(dto: MyTripDto.MeetupDto): MyTripMeetup? {
    val point = nonEmpty(dto.point)
    val startsAt = parseInstant(dto.startsAt)
    val (lat, lng) = validCoordinates(dto.latitude, dto.longitude)
    return if (point != null && startsAt != null) {
        MyTripMeetup(
            point = point,
            startsAt = startsAt,
            latitude = lat,
            longitude = lng,
        )
    } else {
        null
    }
}

private fun mapPerson(dto: MyTripDto.PersonDto): MyTripLead? =
    nonEmpty(dto.name)?.let { name ->
        MyTripLead(name = name, phone = nonEmpty(dto.phone))
    }

private fun mapTeam(dto: MyTripDto.TeamDto): MyTripTeam? {
    val id = nonEmpty(dto.id)
    val name = nonEmpty(dto.name)
    return if (id != null && name != null) MyTripTeam(id = id, name = name) else null
}

private fun validCoordinates(
    latitude: Double?,
    longitude: Double?,
): Pair<Double?, Double?> {
    val latValid = latitude != null && latitude.isFinite() && latitude in MIN_LATITUDE..MAX_LATITUDE
    val lngValid =
        longitude != null && longitude.isFinite() && longitude in MIN_LONGITUDE..MAX_LONGITUDE
    return if (latValid && lngValid) latitude to longitude else null to null
}

private fun mapSchedule(dto: MyTripDto.ScheduleDto): MyTripSchedule =
    MyTripSchedule(
        published = dto.published ?: false,
        updatedAt = parseInstant(dto.updatedAt),
        items = dto.items.orEmpty().mapNotNull(::mapScheduleItem).sortedBy { it.startsAt },
    )

private fun mapScheduleItem(dto: MyTripDto.ItemDto): ScheduleItem? {
    val id = nonEmpty(dto.id)
    val title = nonEmpty(dto.title)
    val startsAt = parseInstant(dto.startsAt)
    val (lat, lng) = validCoordinates(dto.latitude, dto.longitude)
    return if (id != null && title != null && startsAt != null) {
        ScheduleItem(
            id = id,
            startsAt = startsAt,
            endsAt = parseInstant(dto.endsAt),
            title = title,
            summary = nonEmpty(dto.summary),
            place = nonEmpty(dto.place),
            latitude = lat,
            longitude = lng,
            team = dto.team?.let(::mapTeam),
            bring = nonEmpty(dto.bring),
            ask = dto.ask?.let(::mapPerson),
            movedFrom = parseInstant(dto.movedFrom),
        )
    } else {
        null
    }
}

private fun mapMoney(dto: MoneyDto): Money? =
    dto.amountMinor?.let { amount ->
        val normalized = dto.currency?.trim()?.uppercase(Locale.ROOT)
        val safeCurrency =
            normalized?.takeIf { runCatching { Currency.getInstance(it) }.isSuccess }
                ?: DEFAULT_CURRENCY
        Money(amountMinor = amount, currency = safeCurrency)
    }

private fun parseInstant(raw: String?): Instant? =
    raw?.takeIf { it.isNotBlank() }?.let { value ->
        runCatching { Instant.parse(value) }.getOrNull()
    }

private fun nonEmpty(text: String?): String? = text?.trim()?.takeIf { it.isNotEmpty() }
