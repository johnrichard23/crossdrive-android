package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.EventCover
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventLocation
import com.crossdrivemissions.crossdrive.models.EventMeetup
import com.crossdrivemissions.crossdrive.models.EventPay
import com.crossdrivemissions.crossdrive.models.EventRegistration
import com.crossdrivemissions.crossdrive.models.EventRole
import com.crossdrivemissions.crossdrive.models.EventWaiver
import com.crossdrivemissions.crossdrive.models.RegistrationStatus

/**
 * Maps EventDetailDto into EventDetail.
 * Missing optional parts are dropped; meetup info is only exposed when going (Constitution Principle III).
 */
class EventDetailMapper(
    private val eventMapper: EventMapper = EventMapper(),
) {
    fun detail(dto: EventDetailDto): EventDetail? {
        val event = dto.event?.let(eventMapper::model) ?: return null
        val registration = dto.registration?.let(::mapRegistration)
        val meetup = if (registration?.status == RegistrationStatus.Going) dto.meetup?.let(::mapMeetup) else null
        return EventDetail(
            event = event,
            summary = dto.summary?.trim().orEmpty(),
            background = dto.background?.trim().orEmpty(),
            photoUrls = dto.photos.orEmpty().mapNotNull(eventMapper::httpsUrlOrNull),
            roles = dto.roles.orEmpty().mapNotNull(::mapRole),
            peopleCount = dto.people?.takeIf { it > 0 },
            location = dto.location?.let(::mapLocation),
            covers = dto.covers.orEmpty().mapNotNull(::mapCover),
            notCovered = dto.notCovered?.trim()?.takeIf { it.isNotEmpty() },
            bringList = dto.bringList.orEmpty().map { it.trim() }.filter { it.isNotEmpty() },
            registration = registration,
            meetup = meetup,
            waiver = dto.waiver?.let(::mapWaiver),
            pay = dto.pay?.let(::mapPay),
        )
    }

    private fun mapRole(dto: EventDetailDto.RoleDto): EventRole? {
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
        val name = dto.name?.trim()?.takeIf { it.isNotEmpty() }
        return if (id == null || name == null) {
            null
        } else {
            EventRole(
                id = id,
                name = name,
                summary = dto.summary?.trim().orEmpty(),
                iconKey = dto.icon?.trim()?.takeIf { it.isNotEmpty() },
                slotsLeft = dto.slotsLeft?.coerceAtLeast(0),
            )
        }
    }

    private fun mapLocation(dto: EventDetailDto.LocationDto): EventLocation? {
        val name = dto.name?.trim()?.takeIf { it.isNotEmpty() }
        val lat = dto.latitude?.takeIf { it in -MAX_LAT..MAX_LAT }
        val lng = dto.longitude?.takeIf { it in -MAX_LNG..MAX_LNG }
        return if (name != null && lat != null && lng != null) {
            EventLocation(
                name = name,
                area = dto.area?.trim()?.takeIf { it.isNotEmpty() },
                latitude = lat,
                longitude = lng,
            )
        } else {
            null
        }
    }

    private fun mapCover(dto: EventDetailDto.CoverDto): EventCover? {
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
        val name = dto.name?.trim()?.takeIf { it.isNotEmpty() }
        return if (id == null || name == null) {
            null
        } else {
            EventCover(
                id = id,
                name = name,
                iconKey = dto.icon?.trim()?.takeIf { it.isNotEmpty() },
            )
        }
    }

    private fun mapRegistration(dto: EventDetailDto.MeDto): EventRegistration? {
        val status =
            when (dto.status) {
                "going" -> RegistrationStatus.Going
                "waitlisted" -> RegistrationStatus.Waitlisted
                else -> null
            }
        return status?.let { resolved ->
            EventRegistration(
                status = resolved,
                waiverSigned = dto.waiverSigned ?: false,
                isPaid = dto.paid ?: false,
            )
        }
    }

    private fun mapMeetup(dto: EventDetailDto.MeetupDto): EventMeetup? {
        val point = dto.point?.trim()?.takeIf { it.isNotEmpty() }
        val time = dto.time?.trim()?.takeIf { it.isNotEmpty() }
        return if (point == null || time == null) {
            null
        } else {
            EventMeetup(point = point, time = time)
        }
    }

    private fun mapWaiver(dto: EventDetailDto.WaiverDto): EventWaiver? =
        dto.text?.trim()?.takeIf { it.isNotEmpty() }?.let { text ->
            EventWaiver(text = text, pdfUrl = eventMapper.httpsUrlOrNull(dto.pdfUrl))
        }

    private fun mapPay(dto: EventDetailDto.PayDto): EventPay? {
        val qrUrl = eventMapper.httpsUrlOrNull(dto.qrUrl)
        val gcash = dto.gcash?.trim()?.takeIf { it.isNotEmpty() }
        return if (qrUrl != null || gcash != null) {
            EventPay(qrUrl = qrUrl, gcashNumber = gcash)
        } else {
            null
        }
    }

    private companion object {
        const val MAX_LAT = 90.0
        const val MAX_LNG = 180.0
    }
}
