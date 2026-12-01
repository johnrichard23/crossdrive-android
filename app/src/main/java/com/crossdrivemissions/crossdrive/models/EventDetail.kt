package com.crossdrivemissions.crossdrive.models

import java.text.NumberFormat
import java.util.Locale

data class EventDetail(
    val event: Event,
    val summary: String,
    val background: String,
    val photoUrls: List<String>,
    val roles: List<EventRole>,
    val peopleCount: Int?,
    val location: EventLocation?,
    val covers: List<EventCover>,
    val notCovered: String?,
    val bringList: List<String>,
    val registration: EventRegistration?,
    val meetup: EventMeetup?,
    val waiver: EventWaiver?,
    val pay: EventPay?,
) {
    val bar: EventBar
        get() = event.bar(registration)

    val isGoing: Boolean
        get() = bar is EventBar.Going

    val coversFitGrid: Boolean
        get() = covers.size in COVERS_GRID_MIN..COVERS_GRID_MAX

    val peopleLabel: String?
        get() =
            peopleCount?.takeIf { it > 0 }?.let { count ->
                NumberFormat.getIntegerInstance(Locale.US).format(count)
            }

    val bandStats: List<EventBandStat>
        get() =
            buildList {
                peopleLabel?.let { add(EventBandStat(value = it, label = "people")) }
                event.travelParts?.let { (value, label) -> add(EventBandStat(value = value, label = label)) }
                slotsStat?.let(::add)
            }

    private val slotsStat: EventBandStat?
        get() {
            val cap = event.capacity?.takeIf { it > 0 }
            return when {
                isGoing -> EventBandStat(value = "${event.registeredCount.coerceAtLeast(0)}", label = "going")
                cap == null -> null
                else -> {
                    val left = (cap - event.registeredCount.coerceAtLeast(0)).coerceAtLeast(0)
                    when {
                        event.isFull || left <= 0 -> EventBandStat(value = "Full", label = "no slots left")
                        left == 1 -> EventBandStat(value = "1", label = "slot left")
                        else -> EventBandStat(value = "$left", label = "slots left")
                    }
                }
            }
        }

    private companion object {
        const val COVERS_GRID_MIN = 2
        const val COVERS_GRID_MAX = 4
    }
}
