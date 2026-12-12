package com.crossdrivemissions.crossdrive.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ProfileSummaryTest {
    private val now: Instant = Instant.parse("2026-12-12T08:00:00Z")

    @Test
    fun `initials extracts first and last word initials`() {
        assertEquals("JB", ProfileSummary.initialsOf("Joy Bañares"))
        assertEquals("JA", ProfileSummary.initialsOf("John Richard Alamer"))
        assertEquals("J", ProfileSummary.initialsOf("Joy"))
        assertEquals("", ProfileSummary.initialsOf("   "))
    }

    @Test
    fun `blank user name produces null displayName and empty initials`() {
        val summary = ProfileSummary.from(userName = "   ", trips = emptyList(), now = now)

        assertNull(summary.displayName)
        assertEquals("", summary.initials)
        assertEquals(0, summary.totalTrips)
        assertFalse(summary.hasMoreTrips)
    }

    @Test
    fun `orders upcoming trips soonest first then ended trips newest first`() {
        val upcomingSoon = sampleTrip(id = "soon", startOffsetDays = 5, endOffsetDays = 7)
        val upcomingLater = sampleTrip(id = "later", startOffsetDays = 20, endOffsetDays = 22)
        val endedRecent = sampleTrip(id = "recent", startOffsetDays = -10, endOffsetDays = -8)
        val endedOld = sampleTrip(id = "old", startOffsetDays = -40, endOffsetDays = -38)

        val summary =
            ProfileSummary.from(
                userName = "Joy Bañares",
                trips = listOf(endedOld, upcomingLater, endedRecent, upcomingSoon),
                now = now,
            )

        assertEquals(listOf("soon", "later", "recent"), summary.trips.map { it.id })
        assertEquals(4, summary.totalTrips)
        assertTrue(summary.hasMoreTrips)
    }

    private fun sampleTrip(
        id: String,
        startOffsetDays: Long,
        endOffsetDays: Long,
    ): MyTrip =
        MyTrip(
            id = id,
            registrationId = "reg-$id",
            status = MyTripStatus.Going,
            waiverSigned = true,
            paid = true,
            permit = null,
            event =
                TripSummary(
                    kind = EventKind.Trip,
                    name = "Trip $id",
                    place = "Sorsogon",
                    heroImageUrl = null,
                    startsAt = now.plus(Duration.ofDays(startOffsetDays)),
                    endsAt = now.plus(Duration.ofDays(endOffsetDays)),
                    fee = null,
                    payBy = null,
                ),
            meetup = null,
            lead = null,
            team = null,
            schedule = null,
            bring = emptyList(),
            packed = emptySet(),
            remindNightBefore = false,
        )
}
