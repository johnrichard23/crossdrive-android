package com.crossdrivemissions.crossdrive.features.events

import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.EventRegistration
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.RegistrationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class EventDetailBarTest {
    @Test
    fun `eventDetailBarState maps register full waitlisted closed and going states cleanly`() {
        val register = eventDetailBarState(sampleDetail())
        val free = eventDetailBarState(sampleDetail(fee = null))
        val full = eventDetailBarState(sampleDetail(isFull = true, registered = 34))
        val waitlisted =
            eventDetailBarState(
                sampleDetail(
                    registration =
                        EventRegistration(
                            status = RegistrationStatus.Waitlisted,
                            waiverSigned = false,
                            isPaid = false,
                        ),
                ),
            )
        val closed = eventDetailBarState(sampleDetail(isClosed = true))
        val goingPaid =
            eventDetailBarState(
                sampleDetail(
                    registration = EventRegistration(RegistrationStatus.Going, waiverSigned = true, isPaid = true),
                ),
            )
        val goingUnpaid =
            eventDetailBarState(
                sampleDetail(
                    registration = EventRegistration(RegistrationStatus.Going, waiverSigned = false, isPaid = false),
                ),
            )

        assertEquals(BarTitle.Amount("₱1,500"), register.title)
        assertEquals(BarNote.Text("Pay before Dec 12"), register.note)
        assertEquals(BarAction.Register, register.action)

        assertEquals(BarTitle.Free, free.title)
        assertEquals(BarAction.Register, free.action)

        assertEquals(BarTitle.Full, full.title)
        assertEquals(BarNote.WaitlistNotice, full.note)
        assertEquals(BarAction.JoinWaitlist, full.action)

        assertEquals(BarTitle.Waitlisted, waitlisted.title)
        assertEquals(BarNote.WaitlistNotice, waitlisted.note)
        assertNull(waitlisted.action)

        assertEquals(BarTitle.Closed, closed.title)
        assertNull(closed.note)
        assertNull(closed.action)

        assertEquals(BarTitle.Amount("₱1,500"), goingPaid.title)
        assertEquals(BarNote.Paid, goingPaid.note)
        assertEquals(BarAction.OpenMyTrip, goingPaid.action)

        assertEquals(BarNote.NotPaid, goingUnpaid.note)
    }

    @Test
    fun `EventIcon maps known keys and falls back to People for unknown keys`() {
        val cases =
            listOf(
                "kids" to CDIcon.Bible,
                "film" to CDIcon.Video,
                "logistics" to CDIcon.MapPin,
                "boat" to CDIcon.Boat,
                "meals" to CDIcon.Meals,
                "cooking" to CDIcon.Meals,
                "stay" to CDIcon.Stay,
                "van" to CDIcon.Van,
                "health" to CDIcon.Health,
                "other" to CDIcon.People,
                null to CDIcon.People,
            )

        for ((key, expected) in cases) {
            assertEquals("key=$key", expected, EventIcon.forKey(key))
        }
    }

    private fun sampleDetail(
        fee: Money? = Money(150_000L),
        isFull: Boolean = false,
        isClosed: Boolean = false,
        registered: Int = 22,
        registration: EventRegistration? = null,
    ): EventDetail =
        EventDetail(
            event =
                Event(
                    id = "behia",
                    kind = EventKind.Trip,
                    title = "Behia Mission Trip",
                    place = "Bagatao Island",
                    startsAt = Instant.parse("2026-12-11T22:00:00Z"),
                    endsAt = Instant.parse("2026-12-14T10:00:00Z"),
                    travelTime = "1 hr by boat",
                    fee = fee,
                    capacity = 34,
                    registeredCount = registered,
                    isClosed = isClosed,
                    isFull = isFull,
                ),
            summary = "",
            background = "",
            photoUrls = emptyList(),
            roles = emptyList(),
            peopleCount = null,
            location = null,
            covers = emptyList(),
            notCovered = null,
            bringList = emptyList(),
            registration = registration,
            meetup = null,
            waiver = null,
            pay = null,
        )
}
