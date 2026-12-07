package com.crossdrivemissions.crossdrive.models

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * A mission trip or a camp, matching iOS Event.swift.
 * Date rules and countdowns run in Asia/Manila time.
 */
data class Event(
    val id: String,
    val kind: EventKind,
    val title: String,
    val place: String?,
    val startsAt: Instant,
    val endsAt: Instant?,
    val travelTime: String?,
    val fee: Money?,
    val capacity: Int?,
    val registeredCount: Int,
    val isClosed: Boolean,
    val isFull: Boolean = false,
    val heroImageUrl: String? = null,
) {
    val hasNoSlotsLeft: Boolean
        get() = capacity != null && registeredCount.coerceAtLeast(0) >= capacity

    val isClosedToSignUp: Boolean
        get() = isClosed && !isFull

    fun bar(registration: EventRegistration?): EventBar =
        when {
            registration?.status == RegistrationStatus.Going ->
                EventBar.Going(paid = registration.isPaid, waiverSigned = registration.waiverSigned)
            registration?.status == RegistrationStatus.Waitlisted -> EventBar.Waitlisted
            isClosedToSignUp -> EventBar.Closed
            isFull || hasNoSlotsLeft -> EventBar.Full
            else -> EventBar.Register
        }

    fun daysUntilStart(now: Instant): Int {
        val nowDay = now.atZone(MANILA_ZONE).toLocalDate()
        val startDay = startsZoned.toLocalDate()
        return ChronoUnit.DAYS.between(nowDay, startDay).toInt()
    }

    fun countdown(now: Instant): String? {
        val days = daysUntilStart(now)
        return when {
            days < 0 -> null
            days == 0 -> "Starts today"
            days == 1 -> "Starts tomorrow"
            else -> "Starts in $days days"
        }
    }

    val slotsLeftCount: Int?
        get() = capacity?.let { (it - registeredCount.coerceAtLeast(0)).coerceAtLeast(0) }

    /**
     * "Dec 12 to 14", "Dec 30 to Jan 2", or "Dec 12" in Asia/Manila time.
     */
    val dateRangeLabel: String
        get() {
            val start = MONTH_DAY_FMT.format(startsZoned)
            val endZoned = endsZoned
            val end = endZoned?.let { MONTH_DAY_FMT.format(it) }
            return when {
                endZoned == null || end == start -> start
                startsZoned.month == endZoned.month && startsZoned.year == endZoned.year ->
                    "$start to ${DAY_FMT.format(endZoned)}"
                else -> "$start to $end"
            }
        }

    /**
     * "12 slots left", "1 slot left", "Full", or null when capacity is unset and open.
     */
    val slotsLabel: String?
        get() {
            val cap = capacity
            val safeRegistered = registeredCount.coerceAtLeast(0)
            val left = cap?.let { (it - safeRegistered).coerceAtLeast(0) }
            return when {
                cap == null -> if (isClosed) "Full" else null
                isClosed || left == 0 -> "Full"
                left == 1 -> "1 slot left"
                else -> "$left slots left"
            }
        }

    val feeDueDateLabel: String
        get() = MONTH_DAY_FMT.format(startsZoned)

    val feeLabel: String?
        get() = fee?.let { "${it.formatted} per person" }

    val placeLine: String?
        get() = joinedMeta(place, travelTime)

    val detailSubtitle: String?
        get() = joinedMeta(place, daysAndNights)

    private fun joinedMeta(
        first: String?,
        second: String?,
    ): String? =
        listOfNotNull(first, second)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" · ")
            .ifEmpty { null }

    val travelParts: Pair<String, String>?
        get() {
            val raw = travelTime?.takeIf { it.isNotBlank() } ?: return null
            val idx = raw.indexOf(" by ")
            return if (idx >= 0) {
                raw.substring(0, idx) to "by ${raw.substring(idx + " by ".length)}"
            } else {
                raw to "travel"
            }
        }

    val startDayLabel: String
        get() = WEEKDAY_MONTH_DAY_FMT.format(startsZoned)

    val payBeforeLabel: String
        get() = "Pay before ${MONTH_DAY_FMT.format(startsZoned)}"

    val daysAndNights: String?
        get() {
            val endZoned = endsZoned ?: return null
            val days = (ChronoUnit.DAYS.between(startsZoned.toLocalDate(), endZoned.toLocalDate()).toInt() + 1)
            return if (days <= 1) {
                "One day"
            } else {
                val nights = days - 1
                val nightUnit = if (nights == 1) "night" else "nights"
                "$days days, $nights $nightUnit"
            }
        }

    val slotsTakenLabel: String?
        get() {
            val cap = capacity?.takeIf { it > 0 } ?: return null
            val safeRegistered = registeredCount.coerceAtLeast(0)
            return "${safeRegistered.coerceAtMost(cap)} of $cap slots taken"
        }

    val takenFraction: Float
        get() {
            val cap = capacity?.takeIf { it > 0 } ?: return 0f
            val safeRegistered = registeredCount.coerceAtLeast(0)
            return (safeRegistered.toFloat() / cap.toFloat()).coerceIn(0f, 1f)
        }

    private val startsZoned: ZonedDateTime
        get() = startsAt.atZone(MANILA_ZONE)

    private val endsZoned: ZonedDateTime?
        get() = endsAt?.atZone(MANILA_ZONE)

    private companion object {
        val MANILA_ZONE: ZoneId = ZoneId.of("Asia/Manila")
        val MONTH_DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.US)
        val DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("d", Locale.US)
        val WEEKDAY_MONTH_DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)
    }
}
