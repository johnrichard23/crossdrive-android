package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.MyTripStatus
import com.crossdrivemissions.crossdrive.models.MyTripToDo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MyTripMapperTest {
    private val mapper = MyTripMapper()

    @Test
    fun `trips drops unreadable entries and sorts soonest first`() {
        val dtos =
            listOf(
                validDto(id = "later", startsAt = "2027-02-01T00:00:00Z", status = "pending"),
                validDto(id = "", startsAt = "2026-12-01T00:00:00Z", status = "going"),
                validDto(id = "bad-status", startsAt = "2026-12-01T00:00:00Z", status = "unknown"),
                validDto(id = "sooner", startsAt = "2026-12-12T00:00:00Z", status = "going"),
            )

        val result = mapper.trips(dtos)

        assertEquals(listOf("sooner", "later"), result.map { it.id })
        assertEquals(MyTripStatus.Going, result[0].status)
        assertEquals(EventKind.Trip, result[0].event.kind)
    }

    @Test
    fun `mapper drops non-https hero urls and maps optional fields`() {
        val dto =
            validDto(id = "behia", startsAt = "2026-12-12T00:00:00Z", status = "going").let {
                it.copy(
                    event = it.event?.copy(heroImageURL = "http://insecure.example/hero.jpg"),
                    meetup = MyTripDto.MeetupDto(point = "Pier", startsAt = "2026-12-11T21:30:00Z"),
                )
            }

        val trip = mapper.trips(listOf(dto)).single()

        assertNull(trip.event.heroImageUrl)
        assertEquals("Pier", trip.meetup?.point)
    }

    @Test
    fun `toDos lists fee permit and waiver when open and hides all for waitlisted`() {
        val goingTrip =
            mapper.trips(
                listOf(
                    validDto(id = "t1", startsAt = "2026-12-12T00:00:00Z", status = "going").copy(
                        registration =
                            MyTripDto.RegistrationDto(
                                id = "reg-1",
                                status = "going",
                                waiverSigned = false,
                                paid = false,
                                permit = MyTripDto.PermitDto(name = "Parent", signed = false),
                            ),
                    ),
                ),
            ).single()
        val waitlistedTrip = goingTrip.copy(status = MyTripStatus.Waitlisted)

        assertEquals(
            listOf(
                MyTripToDo.Fee(Money(150_000, "PHP"), payBy = null),
                MyTripToDo.Permit("Parent"),
                MyTripToDo.Waiver,
            ),
            goingTrip.toDos,
        )
        assertTrue(waitlistedTrip.toDos.isEmpty())
    }

    @Test
    fun `hasEnded and daysUntilStart evaluate in Manila time`() {
        val trip =
            mapper.trips(
                listOf(validDto(id = "t1", startsAt = "2026-12-12T00:00:00Z", status = "going")),
            ).single()

        assertFalse(trip.hasEnded(Instant.parse("2026-12-13T00:00:00Z")))
        assertTrue(trip.hasEnded(Instant.parse("2026-12-14T10:00:00Z")))
        assertEquals(1L, trip.daysUntilStart(Instant.parse("2026-12-11T10:00:00Z")))
    }

    @Test
    fun `mapper drops out-of-range coordinates on meetup and schedule items`() {
        val dto =
            validDto(id = "behia", startsAt = "2026-12-12T00:00:00Z", status = "going").copy(
                meetup =
                    MyTripDto.MeetupDto(
                        point = "Pier",
                        startsAt = "2026-12-11T21:30:00Z",
                        latitude = 95.0,
                        longitude = 123.8,
                    ),
                schedule =
                    MyTripDto.ScheduleDto(
                        published = true,
                        items =
                            listOf(
                                MyTripDto.ItemDto(
                                    id = "bad-coords",
                                    startsAt = "2026-12-12T01:00:00Z",
                                    title = "Bad",
                                    latitude = 12.8,
                                    longitude = -181.0,
                                ),
                                MyTripDto.ItemDto(
                                    id = "good-coords",
                                    startsAt = "2026-12-12T02:00:00Z",
                                    title = "Good",
                                    latitude = 12.835,
                                    longitude = 123.841,
                                ),
                            ),
                    ),
            )

        val trip = mapper.trips(listOf(dto)).single()
        val items = trip.schedule?.items.orEmpty()

        assertNull(trip.meetup?.latitude)
        assertNull(trip.meetup?.longitude)
        assertNull(items[0].latitude)
        assertNull(items[0].longitude)
        assertEquals(12.835, items[1].latitude)
        assertEquals(123.841, items[1].longitude)
    }

    @Test
    fun `mapper retains trip when endsAt is missing or unparsable`() {
        val missingEnd =
            validDto(id = "missing-end", startsAt = "2026-12-12T00:00:00Z", status = "going").let {
                it.copy(event = it.event?.copy(endsAt = null))
            }
        val badEnd =
            validDto(id = "bad-end", startsAt = "2026-12-13T00:00:00Z", status = "going").let {
                it.copy(event = it.event?.copy(endsAt = "not-a-date"))
            }

        val trips = mapper.trips(listOf(missingEnd, badEnd))

        assertEquals(listOf("missing-end", "bad-end"), trips.map { it.id })
        assertNull(trips[0].event.endsAt)
        assertNull(trips[1].event.endsAt)
        assertFalse(trips[0].hasEnded(Instant.parse("2027-01-01T00:00:00Z")))
    }

    private fun validDto(
        id: String,
        startsAt: String,
        status: String,
    ): MyTripDto =
        MyTripDto(
            registration = MyTripDto.RegistrationDto(id = "reg-$id", status = status),
            event =
                MyTripDto.TripEventDto(
                    id = id,
                    kind = "trip",
                    name = "Trip $id",
                    startsAt = startsAt,
                    endsAt = "2026-12-14T10:00:00Z",
                    fee = MoneyDto(amountMinor = 150_000, currency = "PHP"),
                ),
        )
}
