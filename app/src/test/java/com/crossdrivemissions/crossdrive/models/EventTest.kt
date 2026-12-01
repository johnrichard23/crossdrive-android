package com.crossdrivemissions.crossdrive.models

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class EventTest {
    private data class BarCase(
        val name: String,
        val isClosed: Boolean,
        val isFull: Boolean,
        val capacity: Int?,
        val registered: Int,
        val registration: EventRegistration?,
        val expected: EventBar,
    )

    private data class SlotsCase(
        val name: String,
        val capacity: Int?,
        val registered: Int,
        val isClosed: Boolean,
        val expected: String?,
    )

    private data class DateRangeCase(
        val name: String,
        val startsAt: String,
        val endsAt: String?,
        val expected: String,
    )

    private data class ProgressCase(
        val name: String,
        val capacity: Int?,
        val registered: Int,
        val expectedLabel: String?,
        val expectedFraction: Float,
    )

    private data class CountdownCase(
        val name: String,
        val now: String,
        val expected: String?,
    )

    @Test
    fun `bar follows precedence across registration status capacity and closed state`() {
        val goingReg = EventRegistration(RegistrationStatus.Going, waiverSigned = true, isPaid = true)
        val waitReg = EventRegistration(RegistrationStatus.Waitlisted, waiverSigned = false, isPaid = false)
        val cases =
            listOf(
                BarCase("going wins even if closed", true, false, 10, 10, goingReg, EventBar.Going(true, true)),
                BarCase("waitlisted wins over full", false, true, 10, 10, waitReg, EventBar.Waitlisted),
                BarCase("closed without full returns closed", true, false, 10, 5, null, EventBar.Closed),
                BarCase("full flag returns full even with closed", true, true, 10, 5, null, EventBar.Full),
                BarCase("capacity reached returns full", false, false, 10, 10, null, EventBar.Full),
                BarCase("open with remaining slots returns register", false, false, 10, 4, null, EventBar.Register),
            )

        for (c in cases) {
            val event =
                sampleEvent(
                    capacity = c.capacity,
                    registeredCount = c.registered,
                    isClosed = c.isClosed,
                    isFull = c.isFull,
                )
            assertEquals(c.name, c.expected, event.bar(c.registration))
        }
    }

    @Test
    fun `slotsLabel formats slots left full or null across capacities`() {
        val cases =
            listOf(
                SlotsCase("many slots left", 34, 22, false, "12 slots left"),
                SlotsCase("one slot left", 34, 33, false, "1 slot left"),
                SlotsCase("zero slots left", 34, 34, false, "Full"),
                SlotsCase("closed with slots", 34, 20, true, "Full"),
                SlotsCase("negative registered clamped", 34, -3, false, "34 slots left"),
                SlotsCase("unlimited open", null, 5, false, null),
                SlotsCase("unlimited closed", null, 5, true, "Full"),
            )

        for (c in cases) {
            val event = sampleEvent(capacity = c.capacity, registeredCount = c.registered, isClosed = c.isClosed)
            assertEquals(c.name, c.expected, event.slotsLabel)
        }
    }

    @Test
    fun `dateRangeLabel and daysAndNights format dates in Asia Manila timezone`() {
        val cases =
            listOf(
                // 2026-12-11T22:00:00Z is 2026-12-12 06:00 in Asia/Manila
                DateRangeCase("same month span", "2026-12-11T22:00:00Z", "2026-12-14T10:00:00Z", "Dec 12 to 14"),
                DateRangeCase("cross month span", "2026-12-30T01:00:00Z", "2027-01-02T09:00:00Z", "Dec 30 to Jan 2"),
                DateRangeCase("same day", "2026-12-12T01:00:00Z", "2026-12-12T09:00:00Z", "Dec 12"),
                DateRangeCase("no end date", "2026-12-11T22:00:00Z", null, "Dec 12"),
            )

        for (c in cases) {
            val event = sampleEvent(startsAt = Instant.parse(c.startsAt), endsAt = c.endsAt?.let(Instant::parse))
            assertEquals(c.name, c.expected, event.dateRangeLabel)
        }
    }

    @Test
    fun `daysAndNights placeLine travelParts and daysUntilStart compute expected labels`() {
        val trip =
            sampleEvent(
                startsAt = Instant.parse("2026-12-11T22:00:00Z"),
                endsAt = Instant.parse("2026-12-14T10:00:00Z"),
                travelTime = "1 hr by boat",
            )
        val oneDayTrip =
            sampleEvent(
                startsAt = Instant.parse("2026-12-12T01:00:00Z"),
                endsAt = Instant.parse("2026-12-12T09:00:00Z"),
                travelTime = "45 min",
            )

        assertEquals("3 days, 2 nights", trip.daysAndNights)
        assertEquals("One day", oneDayTrip.daysAndNights)
        assertEquals("Bagatao Island · 1 hr by boat", trip.placeLine)
        assertEquals("1 hr" to "by boat", trip.travelParts)
        assertEquals("45 min" to "travel", oneDayTrip.travelParts)
        assertEquals(0, trip.daysUntilStart(Instant.parse("2026-12-12T15:00:00Z")))
        assertEquals(1, trip.daysUntilStart(Instant.parse("2026-12-11T15:00:00Z")))
        assertEquals("Saturday, Dec 12", trip.startDayLabel)
        assertEquals("Pay before Dec 12", trip.payBeforeLabel)
    }

    @Test
    fun `slotsTakenLabel and takenFraction clamp negative counts and ignore non-positive capacity`() {
        val cases =
            listOf(
                ProgressCase("normal occupancy", 34, 22, "22 of 34 slots taken", 22f / 34f),
                ProgressCase("over capacity clamped", 10, 15, "10 of 10 slots taken", 1f),
                ProgressCase("negative registered clamped to zero", 34, -3, "0 of 34 slots taken", 0f),
                ProgressCase("zero capacity returns null and zero", 0, 5, null, 0f),
                ProgressCase("negative capacity returns null and zero", -5, 5, null, 0f),
                ProgressCase("null capacity returns null and zero", null, 5, null, 0f),
            )

        for (c in cases) {
            val event = sampleEvent(capacity = c.capacity, registeredCount = c.registered)
            assertEquals(c.name, c.expectedLabel, event.slotsTakenLabel)
            assertEquals(c.name, c.expectedFraction, event.takenFraction, 0.0001f)
        }
    }

    @Test
    fun `countdown formats today tomorrow days remaining and null after start`() {
        val trip = sampleEvent(startsAt = Instant.parse("2026-12-11T22:00:00Z")) // 2026-12-12 06:00 Manila
        val cases =
            listOf(
                CountdownCase("already started", "2026-12-13T01:00:00Z", null),
                CountdownCase("starts today", "2026-12-12T15:00:00Z", "Starts today"),
                CountdownCase("starts tomorrow", "2026-12-11T15:00:00Z", "Starts tomorrow"),
                CountdownCase("starts in 16 days", "2026-11-26T01:00:00Z", "Starts in 16 days"),
            )

        for (c in cases) {
            assertEquals(c.name, c.expected, trip.countdown(Instant.parse(c.now)))
        }
    }

    @Test
    fun `detailSubtitle combines non blank place and daysAndNights`() {
        val full = sampleEvent()
        val noPlace = sampleEvent().copy(place = "  ")
        val noEnd = sampleEvent(endsAt = null)
        val neither = sampleEvent(endsAt = null).copy(place = null)

        assertEquals("Bagatao Island · 3 days, 2 nights", full.detailSubtitle)
        assertEquals("3 days, 2 nights", noPlace.detailSubtitle)
        assertEquals("Bagatao Island", noEnd.detailSubtitle)
        assertEquals(null, neither.detailSubtitle)
    }

    private fun sampleEvent(
        startsAt: Instant = Instant.parse("2026-12-11T22:00:00Z"),
        endsAt: Instant? = Instant.parse("2026-12-14T10:00:00Z"),
        travelTime: String? = "1 hr by boat",
        capacity: Int? = 34,
        registeredCount: Int = 22,
        isClosed: Boolean = false,
        isFull: Boolean = false,
    ): Event =
        Event(
            id = "behia",
            kind = EventKind.Trip,
            title = "Behia Mission Trip",
            place = "Bagatao Island",
            startsAt = startsAt,
            endsAt = endsAt,
            travelTime = travelTime,
            fee = Money(150_000L, "PHP"),
            capacity = capacity,
            registeredCount = registeredCount,
            isClosed = isClosed,
            isFull = isFull,
            heroImageUrl = null,
        )
}
