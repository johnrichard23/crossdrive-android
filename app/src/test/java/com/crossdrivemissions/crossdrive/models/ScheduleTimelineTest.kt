package com.crossdrivemissions.crossdrive.models

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.trips.MyTripsRepository
import com.crossdrivemissions.crossdrive.features.trips.ScheduleContent
import com.crossdrivemissions.crossdrive.features.trips.ScheduleTeamTag
import com.crossdrivemissions.crossdrive.features.trips.ScheduleViewModel
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleTimelineTest {
    private val day1Morning = Instant.parse("2026-12-12T00:00:00Z") // 8:00 AM Manila
    private val day1Midday = Instant.parse("2026-12-12T04:00:00Z") // 12:00 PM Manila
    private val day2Morning = Instant.parse("2026-12-13T01:00:00Z") // 9:00 AM Manila

    private val sampleItems =
        listOf(
            ScheduleItem(
                id = "a2",
                startsAt = day1Midday,
                endsAt = Instant.parse("2026-12-12T05:00:00Z"),
                title = "Lunch with families",
                summary = null,
                place = "Chapel yard",
                latitude = null,
                longitude = null,
                team = null,
                bring = null,
                ask = null,
                movedFrom = null,
            ),
            ScheduleItem(
                id = "a1",
                startsAt = day1Morning,
                endsAt = Instant.parse("2026-12-12T02:00:00Z"),
                title = "Boat departure",
                summary = null,
                place = "Magallanes port",
                latitude = 12.8,
                longitude = 123.8,
                team = MyTripTeam("film", "Film crew"),
                bring = "Water",
                ask = MyTripLead("Mark", "0917 555 0100"),
                movedFrom = null,
            ),
            ScheduleItem(
                id = "a3",
                startsAt = day2Morning,
                endsAt = null,
                title = "Sunday worship",
                summary = null,
                place = "Behia Chapel",
                latitude = null,
                longitude = null,
                team = null,
                bring = null,
                ask = null,
                movedFrom = null,
            ),
        )

    @Test
    fun `timeline groups items by Manila day and computes phases`() {
        val timeline = ScheduleTimeline.from(MyTripSchedule(published = true, updatedAt = null, items = sampleItems))

        assertEquals(2, timeline.days.size)
        assertEquals(LocalDate.of(2026, 12, 12), timeline.days[0].date)
        assertEquals(listOf("a1", "a2"), timeline.days[0].items.map { it.id })
        assertEquals(LocalDate.of(2026, 12, 13), timeline.days[1].date)

        val duringFirst = Instant.parse("2026-12-12T01:00:00Z")
        assertEquals(SchedulePhase.Now, timeline.phase(sampleItems[1], duringFirst))
        assertEquals(SchedulePhase.Next, timeline.phase(sampleItems[0], duringFirst))
        assertEquals(SchedulePhase.Later, timeline.phase(sampleItems[2], duringFirst))
        assertEquals(LocalDate.of(2026, 12, 12), timeline.dayToOpen(duringFirst))
        assertEquals("a2", timeline.itemAfter("a1")?.id)
        assertNull(timeline.itemAfter("a3"))
    }

    @Test
    fun `schedule view model shows notConfirmed for waitlisted trip`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            Dispatchers.setMain(dispatcher)
            try {
                val repo = fakeRepo(trips = listOf(sampleTrip(status = MyTripStatus.Waitlisted, schedule = null)))
                val vm = ScheduleViewModel("behia", repo, testDispatchers(dispatcher))

                vm.load()
                advanceUntilIdle()

                assertEquals(ScheduleContent.NotConfirmed, vm.uiState.value.content)
                assertTrue(vm.uiState.value.isWaitlisted)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `schedule view model falls back to cached trip when offline`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            Dispatchers.setMain(dispatcher)
            try {
                val trip =
                    sampleTrip(
                        status = MyTripStatus.Going,
                        schedule = MyTripSchedule(published = true, updatedAt = day1Morning, items = sampleItems),
                    )
                val repo = fakeRepo(trips = listOf(trip), failRefreshWith = NetworkError.Offline())
                val vm = ScheduleViewModel("behia", repo, testDispatchers(dispatcher))

                vm.load()
                advanceUntilIdle()

                assertEquals(ScheduleContent.Ready, vm.uiState.value.content)
                assertEquals(
                    ScheduleTeamTag(teamName = "Film crew", isMine = true),
                    vm.uiState.value.teamTag(sampleItems[1]),
                )
            } finally {
                Dispatchers.resetMain()
            }
        }

    private fun testDispatchers(dispatcher: CoroutineDispatcher): DispatcherProvider =
        object : DispatcherProvider {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }

    private fun fakeRepo(
        trips: List<MyTrip>,
        failRefreshWith: Throwable? = null,
    ): MyTripsRepository =
        object : MyTripsRepository {
            override suspend fun cachedTrips(): List<MyTrip> = trips

            override suspend fun cachedTrip(eventId: String): MyTrip? = trips.firstOrNull { it.id == eventId }

            override suspend fun refreshTrips(): List<MyTrip> {
                if (failRefreshWith != null) throw failRefreshWith
                return trips
            }

            override suspend fun saveTrips(trips: List<MyTrip>) = Unit

            override suspend fun clear() = Unit
        }

    private fun sampleTrip(
        status: MyTripStatus,
        schedule: MyTripSchedule?,
    ): MyTrip =
        MyTrip(
            id = "behia",
            registrationId = "reg-1",
            status = status,
            waiverSigned = true,
            paid = true,
            permit = null,
            event =
                TripSummary(
                    kind = EventKind.Trip,
                    name = "Behia Mission Trip",
                    place = "Bagatao Island",
                    heroImageUrl = null,
                    startsAt = day1Morning,
                    endsAt = day2Morning,
                    fee = null,
                    payBy = null,
                ),
            meetup = null,
            lead = null,
            team = MyTripTeam("film", "Film crew"),
            schedule = schedule,
            bring = emptyList(),
            packed = emptySet(),
            remindNightBefore = false,
        )
}
