package com.crossdrivemissions.crossdrive.models

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class MyTripStatus(
    val apiValue: String,
) {
    Pending("pending"),
    Going("going"),
    Waitlisted("waitlisted"),
    ;

    companion object {
        fun fromApi(raw: String?): MyTripStatus? =
            entries.firstOrNull { it.apiValue.equals(raw?.trim(), ignoreCase = true) }
    }
}

sealed interface MyTripToDo {
    data class Fee(
        val amount: Money,
        val payBy: Instant?,
    ) : MyTripToDo

    data class Permit(
        val name: String,
    ) : MyTripToDo

    data object Waiver : MyTripToDo
}

data class TripSummary(
    val kind: EventKind,
    val name: String,
    val place: String?,
    val heroImageUrl: String?,
    val startsAt: Instant,
    val endsAt: Instant?,
    val fee: Money?,
    val payBy: Instant?,
)

data class MyTripMeetup(
    val point: String,
    val startsAt: Instant,
    val latitude: Double?,
    val longitude: Double?,
)

data class MyTripLead(
    val name: String,
    val phone: String?,
)

data class MyTripTeam(
    val id: String,
    val name: String,
)

data class MyTripPermit(
    val name: String,
    val signed: Boolean,
)

data class BringItem(
    val id: String,
    val title: String,
)

data class MyTripSchedule(
    val published: Boolean,
    val updatedAt: Instant?,
    val items: List<ScheduleItem>,
)

data class ScheduleItem(
    val id: String,
    val startsAt: Instant,
    val endsAt: Instant?,
    val title: String,
    val summary: String?,
    val place: String?,
    val latitude: Double?,
    val longitude: Double?,
    val team: MyTripTeam?,
    val bring: String?,
    val ask: MyTripLead?,
    val movedFrom: Instant?,
)

/**
 * Joined trip model saved locally for offline access (docs/spec-my-trips.md).
 */
data class MyTrip(
    val id: String,
    val registrationId: String,
    val status: MyTripStatus,
    val waiverSigned: Boolean,
    val paid: Boolean,
    val permit: MyTripPermit?,
    val event: TripSummary,
    val meetup: MyTripMeetup?,
    val lead: MyTripLead?,
    val team: MyTripTeam?,
    val schedule: MyTripSchedule?,
    val bring: List<BringItem>,
    val packed: Set<String>,
    val remindNightBefore: Boolean,
) {
    /**
     * Open items before the trip. Waitlisted trips have no fee or to-dos yet.
     */
    val toDos: List<MyTripToDo>
        get() {
            if (status == MyTripStatus.Waitlisted) return emptyList()
            return buildList {
                val fee = event.fee
                if (!paid && fee != null) {
                    add(MyTripToDo.Fee(amount = fee, payBy = event.payBy))
                }
                val currentPermit = permit
                if (currentPermit != null && !currentPermit.signed) {
                    add(MyTripToDo.Permit(name = currentPermit.name))
                }
                if (!waiverSigned) {
                    add(MyTripToDo.Waiver)
                }
            }
        }

    val packedCount: Int
        get() = bring.count { it.id in packed }

    fun hasEnded(now: Instant): Boolean = event.endsAt?.let { !now.isBefore(it) } ?: false

    fun daysUntilStart(now: Instant): Long {
        val nowDay = now.atZone(MANILA_ZONE).toLocalDate()
        val startDay = event.startsAt.atZone(MANILA_ZONE).toLocalDate()
        return ChronoUnit.DAYS.between(nowDay, startDay)
    }

    private companion object {
        val MANILA_ZONE: ZoneId = ZoneId.of("Asia/Manila")
    }
}
