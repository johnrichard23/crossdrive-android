package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripSchedule
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
data class MyTripDto(
    val registration: RegistrationDto? = null,
    val event: TripEventDto? = null,
    val meetup: MeetupDto? = null,
    val lead: PersonDto? = null,
    val team: TeamDto? = null,
    val schedule: ScheduleDto? = null,
    val bring: List<BringDto>? = null,
    val packed: List<String>? = null,
    val remindNightBefore: Boolean? = null,
) {
    @Serializable
    data class RegistrationDto(
        val id: String? = null,
        val status: String? = null,
        val waiverSigned: Boolean? = null,
        val paid: Boolean? = null,
        val permit: PermitDto? = null,
    )

    @Serializable
    data class PermitDto(
        val name: String? = null,
        val signed: Boolean? = null,
    )

    @Serializable
    data class TripEventDto(
        val id: String? = null,
        val kind: String? = null,
        val name: String? = null,
        val place: String? = null,
        val heroImageURL: String? = null,
        val startsAt: String? = null,
        val endsAt: String? = null,
        val fee: MoneyDto? = null,
        val payBy: String? = null,
    )

    @Serializable
    data class MeetupDto(
        val point: String? = null,
        val startsAt: String? = null,
        val latitude: Double? = null,
        val longitude: Double? = null,
    )

    @Serializable
    data class PersonDto(
        val name: String? = null,
        val phone: String? = null,
    )

    @Serializable
    data class TeamDto(
        val id: String? = null,
        val name: String? = null,
    )

    @Serializable
    data class ScheduleDto(
        val published: Boolean? = null,
        val updatedAt: String? = null,
        val items: List<ItemDto>? = null,
    )

    @Serializable
    data class ItemDto(
        val id: String? = null,
        val startsAt: String? = null,
        val endsAt: String? = null,
        val title: String? = null,
        val summary: String? = null,
        val place: String? = null,
        val latitude: Double? = null,
        val longitude: Double? = null,
        val team: TeamDto? = null,
        val bring: String? = null,
        val ask: PersonDto? = null,
        val movedFrom: String? = null,
    )

    @Serializable
    data class BringDto(
        val id: String? = null,
        val title: String? = null,
    )
}

@Serializable
internal data class SetPackedRequestDto(
    val packed: Boolean,
)

@Serializable
internal data class SetReminderRequestDto(
    val on: Boolean,
)

internal fun MyTrip.toDto(): MyTripDto =
    MyTripDto(
        registration =
            MyTripDto.RegistrationDto(
                id = registrationId,
                status = status.apiValue,
                waiverSigned = waiverSigned,
                paid = paid,
                permit = permit?.let { MyTripDto.PermitDto(name = it.name, signed = it.signed) },
            ),
        event =
            MyTripDto.TripEventDto(
                id = id,
                kind = event.kind.name.lowercase(Locale.ROOT),
                name = event.name,
                place = event.place,
                heroImageURL = event.heroImageUrl,
                startsAt = event.startsAt.toString(),
                endsAt = event.endsAt?.toString(),
                fee = event.fee?.let { MoneyDto(amountMinor = it.amountMinor, currency = it.currency) },
                payBy = event.payBy?.toString(),
            ),
        meetup =
            meetup?.let {
                MyTripDto.MeetupDto(
                    point = it.point,
                    startsAt = it.startsAt.toString(),
                    latitude = it.latitude,
                    longitude = it.longitude,
                )
            },
        lead = lead?.let { MyTripDto.PersonDto(name = it.name, phone = it.phone) },
        team = team?.let { MyTripDto.TeamDto(id = it.id, name = it.name) },
        schedule = schedule?.toDto(),
        bring = bring.map { MyTripDto.BringDto(id = it.id, title = it.title) },
        packed = packed.toList(),
        remindNightBefore = remindNightBefore,
    )

private fun MyTripSchedule.toDto(): MyTripDto.ScheduleDto =
    MyTripDto.ScheduleDto(
        published = published,
        updatedAt = updatedAt?.toString(),
        items =
            items.map { item ->
                MyTripDto.ItemDto(
                    id = item.id,
                    startsAt = item.startsAt.toString(),
                    endsAt = item.endsAt?.toString(),
                    title = item.title,
                    summary = item.summary,
                    place = item.place,
                    latitude = item.latitude,
                    longitude = item.longitude,
                    team = item.team?.let { MyTripDto.TeamDto(id = it.id, name = it.name) },
                    bring = item.bring,
                    ask = item.ask?.let { MyTripDto.PersonDto(name = it.name, phone = it.phone) },
                    movedFrom = item.movedFrom?.toString(),
                )
            },
    )
