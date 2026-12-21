package com.crossdrivemissions.crossdrive.models

import androidx.compose.runtime.Immutable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class SchedulePhase {
    Past,
    Now,
    Next,
    Later,
}

@Immutable
data class ScheduleDay(
    val date: LocalDate,
    val number: Int,
    val items: List<ScheduleItem>,
)

/**
 * A trip's schedule laid out by day in Manila time, with what is on now and what is next.
 * Computed locally from the clock so it stays accurate offline (matches iOS ScheduleTimeline.swift).
 */
@Immutable
data class ScheduleTimeline(
    val days: List<ScheduleDay>,
    val allItems: List<ScheduleItem>,
    val zoneId: ZoneId = MANILA_ZONE,
) {
    fun dayToOpen(now: Instant): LocalDate? {
        val today = now.atZone(zoneId).toLocalDate()
        return days.firstOrNull { it.date == today }?.date ?: days.firstOrNull()?.date
    }

    fun upNext(now: Instant): ScheduleItem? = allItems.firstOrNull { it.startsAt.isAfter(now) }

    fun phase(
        item: ScheduleItem,
        now: Instant,
    ): SchedulePhase =
        when {
            item.id == upNext(now)?.id -> SchedulePhase.Next
            now.isBefore(item.startsAt) -> SchedulePhase.Later
            now.isBefore(endOf(item)) -> SchedulePhase.Now
            else -> SchedulePhase.Past
        }

    fun itemsOn(day: LocalDate?): List<ScheduleItem> = days.firstOrNull { it.date == day }?.items.orEmpty()

    fun itemById(id: String): ScheduleItem? = allItems.firstOrNull { it.id == id }

    fun itemAfter(id: String): ScheduleItem? {
        val index = allItems.indexOfFirst { it.id == id }
        if (index < 0 || index + 1 >= allItems.size) return null
        return allItems[index + 1]
    }

    private fun endOf(item: ScheduleItem): Instant {
        val itemDay = item.startsAt.atZone(zoneId).toLocalDate()
        val following = allItems.firstOrNull { it.startsAt.isAfter(item.startsAt) }
        return when {
            item.endsAt != null -> item.endsAt
            following != null && following.startsAt.atZone(zoneId).toLocalDate() == itemDay -> following.startsAt
            else -> itemDay.plusDays(1).atStartOfDay(zoneId).toInstant()
        }
    }

    companion object {
        val MANILA_ZONE: ZoneId = ZoneId.of("Asia/Manila")

        fun from(
            schedule: MyTripSchedule,
            zoneId: ZoneId = MANILA_ZONE,
        ): ScheduleTimeline {
            val sorted = schedule.items.sortedBy { it.startsAt }
            val byDay = sorted.groupBy { it.startsAt.atZone(zoneId).toLocalDate() }
            val days =
                byDay.keys.sorted().mapIndexed { index, date ->
                    ScheduleDay(
                        date = date,
                        number = index + 1,
                        items = byDay[date].orEmpty(),
                    )
                }
            return ScheduleTimeline(days = days, allItems = sorted, zoneId = zoneId)
        }
    }
}
