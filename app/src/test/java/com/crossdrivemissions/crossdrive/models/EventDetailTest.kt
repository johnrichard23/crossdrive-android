package com.crossdrivemissions.crossdrive.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class EventDetailTest {
    private data class CoversGridCase(
        val count: Int,
        val fitsGrid: Boolean,
    )

    private data class RoleCase(
        val name: String,
        val slotsLeft: Int?,
        val expectedLabel: String?,
        val expectedFull: Boolean,
    )

    @Test
    fun `coversFitGrid returns true only when covers has two to four items`() {
        val cases =
            listOf(
                CoversGridCase(0, false),
                CoversGridCase(1, false),
                CoversGridCase(2, true),
                CoversGridCase(3, true),
                CoversGridCase(4, true),
                CoversGridCase(5, false),
            )

        for (c in cases) {
            val covers = List(c.count) { index -> EventCover(id = "$index", name = "Item $index", iconKey = null) }
            val detail = sampleDetail(covers = covers)
            assertEquals("count=${c.count}", c.fitsGrid, detail.coversFitGrid)
        }
    }

    @Test
    fun `bandStats reflects people travel and slots across guest one-slot full unlimited and going`() {
        val guest = sampleDetail()
        val oneSlot = sampleDetail(event = sampleEvent(capacity = 34, registeredCount = 33))
        val full = sampleDetail(event = sampleEvent(capacity = 34, registeredCount = 34, isFull = true))
        val going =
            sampleDetail(
                event = sampleEvent(capacity = 34, registeredCount = 22),
                registration = EventRegistration(RegistrationStatus.Going, waiverSigned = false, isPaid = false),
            )
        val sparse =
            sampleDetail(
                event = sampleEvent(capacity = null, travelTime = null),
                peopleCount = null,
            )

        assertEquals(
            listOf(
                EventBandStat("1,200", "people"),
                EventBandStat("1 hr", "by boat"),
                EventBandStat("12", "slots left"),
            ),
            guest.bandStats,
        )
        assertEquals(EventBandStat("1", "slot left"), oneSlot.bandStats.last())
        assertEquals(EventBandStat("Full", "no slots left"), full.bandStats.last())
        assertEquals(EventBandStat("22", "going"), going.bandStats.last())
        assertEquals(emptyList<EventBandStat>(), sparse.bandStats)
    }

    @Test
    fun `EventRole formats slotsLabel and isFull across limits`() {
        val cases =
            listOf(
                RoleCase("unlimited", null, null, false),
                RoleCase("zero slots", 0, "Full", true),
                RoleCase("one slot", 1, "1 slot left", false),
                RoleCase("many slots", 4, "4 slots left", false),
            )

        for (c in cases) {
            val role = EventRole(id = "r", name = "Kids", summary = "", iconKey = "kids", slotsLeft = c.slotsLeft)
            assertEquals(c.name, c.expectedLabel, role.slotsLabel)
            assertEquals(c.name, c.expectedFull, role.isFull)
        }
    }

    @Test
    fun `EventLocation formats caption and url encoded geoUri`() {
        val withArea = EventLocation("Bagatao Island", "Magallanes, Sorsogon", 12.8075, 123.8761)
        val noArea = EventLocation("Magallanes Port", null, 12.83, 123.84)

        assertEquals("Bagatao Island, Magallanes, Sorsogon", withArea.caption)
        assertEquals("Magallanes Port", noArea.caption)
        assertEquals("geo:12.8075,123.8761?q=12.8075,123.8761(Bagatao%20Island)", withArea.geoUri)
        assertNull(sampleDetail(peopleCount = 0).peopleLabel)
    }

    private fun sampleEvent(
        capacity: Int? = 34,
        registeredCount: Int = 22,
        travelTime: String? = "1 hr by boat",
        isFull: Boolean = false,
    ): Event =
        Event(
            id = "behia",
            kind = EventKind.Trip,
            title = "Behia Mission Trip",
            place = "Bagatao Island",
            startsAt = Instant.parse("2026-12-11T22:00:00Z"),
            endsAt = Instant.parse("2026-12-14T10:00:00Z"),
            travelTime = travelTime,
            fee = Money(150_000L, "PHP"),
            capacity = capacity,
            registeredCount = registeredCount,
            isClosed = false,
            isFull = isFull,
        )

    private fun sampleDetail(
        event: Event = sampleEvent(),
        peopleCount: Int? = 1200,
        covers: List<EventCover> = emptyList(),
        registration: EventRegistration? = null,
    ): EventDetail =
        EventDetail(
            event = event,
            summary = "Why we go",
            background = "Details",
            photoUrls = emptyList(),
            roles = emptyList(),
            peopleCount = peopleCount,
            location = null,
            covers = covers,
            notCovered = null,
            bringList = emptyList(),
            registration = registration,
            meetup = null,
            waiver = null,
            pay = null,
        )
}
