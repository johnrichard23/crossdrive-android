package com.crossdrivemissions.crossdrive.features.trips

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.core.trips.MyTripsRepository
import com.crossdrivemissions.crossdrive.features.events.EventsToast
import com.crossdrivemissions.crossdrive.models.BringItem
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripSchedule
import com.crossdrivemissions.crossdrive.models.MyTripStatus
import com.crossdrivemissions.crossdrive.models.ScheduleItem
import com.crossdrivemissions.crossdrive.models.TripSummary
import com.crossdrivemissions.crossdrive.networking.MyTripsApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MyTripsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val main: CoroutineDispatcher = testDispatcher
        }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `guest MyTripsViewModel loads empty list without calling repository`() =
        runTest(testDispatcher) {
            var refreshCalled = false
            val repo =
                FakeMyTripsRepository(
                    onRefresh = {
                        refreshCalled = true
                        emptyList()
                    },
                )
            val vm = MyTripsViewModel(repository = repo, isSignedIn = { false }, dispatchers = dispatchers)

            vm.load()

            assertFalse(refreshCalled)
            assertTrue(vm.uiState.value.isGuest)
            assertEquals(LoadState.Loaded(emptyList<MyTrip>()), vm.uiState.value.loadState)
        }

    @Test
    fun `signed-in MyTripsViewModel filters ended trips and falls back to cache offline`() =
        runTest(testDispatcher) {
            val now = Instant.parse("2026-12-13T00:00:00Z")
            val ended = sampleTrip(id = "ended", endsAt = Instant.parse("2026-12-12T00:00:00Z"))
            val upcoming = sampleTrip(id = "upcoming", endsAt = Instant.parse("2026-12-15T00:00:00Z"))
            var shouldFail = false
            val repo =
                FakeMyTripsRepository(
                    initialCache = listOf(ended, upcoming),
                    onRefresh = {
                        if (shouldFail) throw NetworkError.Offline()
                        listOf(ended, upcoming)
                    },
                )
            val vm =
                MyTripsViewModel(
                    repository = repo,
                    isSignedIn = { true },
                    dispatchers = dispatchers,
                    now = { now },
                )

            shouldFail = true
            vm.load()
            advanceUntilIdle()

            val loaded = (vm.uiState.value.loadState as LoadState.Loaded).value
            assertEquals(listOf("upcoming"), loaded.map { it.id })
        }

    @Test
    fun `pull to refresh failure keeps loaded trips and shows offline toast`() =
        runTest(testDispatcher) {
            val now = Instant.parse("2026-12-10T00:00:00Z")
            val trip = sampleTrip(id = "behia", endsAt = Instant.parse("2026-12-15T00:00:00Z"))
            var shouldFail = false
            val repo =
                FakeMyTripsRepository(
                    onRefresh = {
                        if (shouldFail) throw NetworkError.Offline()
                        listOf(trip)
                    },
                )
            val vm =
                MyTripsViewModel(
                    repository = repo,
                    isSignedIn = { true },
                    dispatchers = dispatchers,
                    now = { now },
                )

            vm.load()
            advanceUntilIdle()
            shouldFail = true
            vm.load(forceReload = true)
            advanceUntilIdle()

            assertEquals(listOf("behia"), vm.uiState.value.loadState.valueOrNull?.map { it.id })
            assertEquals(EventsToast.Offline, vm.uiState.value.toast)
        }

    @Test
    fun `togglePacking flips immediately, ignores duplicate tap, and rolls back on failure`() =
        runTest(testDispatcher) {
            val trip = sampleTrip(id = "behia", endsAt = Instant.parse("2026-12-15T00:00:00Z"))
            val repo = FakeMyTripsRepository(initialCache = listOf(trip), onRefresh = { listOf(trip) })
            val gate = CompletableDeferred<Unit>()
            var packCalls = 0
            val api =
                FakeMyTripsApi(
                    onSetPacked = { _, _, _ ->
                        packCalls += 1
                        gate.await()
                        throw NetworkError.Http(500)
                    },
                )
            val vm =
                MyTripViewModel(
                    tripId = "behia",
                    repository = repo,
                    api = api,
                    dispatchers = dispatchers,
                )

            vm.load()
            advanceUntilIdle()
            vm.togglePacking("b1")
            runCurrent()
            vm.togglePacking("b1")

            assertEquals(1, packCalls)
            assertTrue("b1" in vm.uiState.value.loadState.valueOrNull?.packed.orEmpty())

            gate.complete(Unit)
            advanceUntilIdle()

            assertFalse("b1" in vm.uiState.value.loadState.valueOrNull?.packed.orEmpty())
            assertEquals(MyTripToast.SaveFailed, vm.uiState.value.toast)
        }

    @Test
    fun `setReminder asks permission and saves when allowed`() =
        runTest(testDispatcher) {
            val trip = sampleTrip(id = "behia", endsAt = Instant.parse("2026-12-15T00:00:00Z"))
            val repo = FakeMyTripsRepository(initialCache = listOf(trip), onRefresh = { listOf(trip) })
            var permitted = false
            var reminderSaved: Boolean? = null
            val api =
                FakeMyTripsApi(
                    onSetReminder = { isOn, _ -> reminderSaved = isOn },
                )
            val vm =
                MyTripViewModel(
                    tripId = "behia",
                    repository = repo,
                    api = api,
                    dispatchers = dispatchers,
                    hasNotificationPermission = { permitted },
                )

            vm.load()
            advanceUntilIdle()
            vm.setReminder(true)
            advanceUntilIdle()

            assertTrue(vm.uiState.value.reminderNeedsSettings)
            assertNull(reminderSaved)

            permitted = true
            vm.setReminder(true)
            advanceUntilIdle()

            assertFalse(vm.uiState.value.reminderNeedsSettings)
            assertEquals(true, reminderSaved)
            assertEquals(true, vm.uiState.value.loadState.valueOrNull?.remindNightBefore)
        }

    @Test
    fun `upNext returns next activity only for confirmed published schedule`() =
        runTest(testDispatcher) {
            val now = Instant.parse("2026-12-12T06:00:00Z")
            val item1 =
                ScheduleItem(
                    id = "s1",
                    startsAt = Instant.parse("2026-12-12T05:00:00Z"),
                    endsAt = Instant.parse("2026-12-12T05:30:00Z"),
                    title = "Breakfast",
                    summary = null,
                    place = null,
                    latitude = null,
                    longitude = null,
                    team = null,
                    bring = null,
                    ask = null,
                    movedFrom = null,
                )
            val item2 =
                ScheduleItem(
                    id = "s2",
                    startsAt = Instant.parse("2026-12-12T07:00:00Z"),
                    endsAt = null,
                    title = "Boat departure",
                    summary = null,
                    place = null,
                    latitude = null,
                    longitude = null,
                    team = null,
                    bring = null,
                    ask = null,
                    movedFrom = null,
                )
            val goingTrip =
                sampleTrip(
                    id = "behia",
                    status = MyTripStatus.Going,
                    endsAt = Instant.parse("2026-12-15T00:00:00Z"),
                    schedule = MyTripSchedule(published = true, updatedAt = null, items = listOf(item1, item2)),
                )
            val pendingTrip = goingTrip.copy(status = MyTripStatus.Pending)

            val goingState = MyTripUiState(loadState = LoadState.Loaded(goingTrip))
            val pendingState = MyTripUiState(loadState = LoadState.Loaded(pendingTrip))

            assertEquals("s2", goingState.upNext(now)?.id)
            assertNull(pendingState.upNext(now))
        }

    @Test
    fun `togglePacking after account switch does not write previous user trip back to cache`() =
        runTest(testDispatcher) {
            val trip = sampleTrip(id = "behia", endsAt = Instant.parse("2026-12-15T00:00:00Z"))
            val cacheGate = CompletableDeferred<Unit>()
            var activeUserId: String? = "user-a"
            val repo =
                FakeMyTripsRepository(
                    initialCache = listOf(trip),
                    onRefresh = { listOf(trip) },
                    onCachedTrips = { cacheGate.await() },
                )
            val vm =
                MyTripViewModel(
                    tripId = "behia",
                    repository = repo,
                    api = FakeMyTripsApi(),
                    dispatchers = dispatchers,
                    currentUserId = { activeUserId },
                )

            vm.load()
            advanceUntilIdle()
            vm.togglePacking("b1")
            runCurrent()
            repo.clear()
            activeUserId = "user-b"
            cacheGate.complete(Unit)
            advanceUntilIdle()

            assertNull(repo.cachedTrips())
        }

    @Test
    fun `MyTripViewModel clears content when refresh reports trip removed`() =
        runTest(testDispatcher) {
            val trip = sampleTrip(id = "behia", endsAt = Instant.parse("2026-12-15T00:00:00Z"))
            var trips = listOf(trip)
            val repo = FakeMyTripsRepository(initialCache = trips, onRefresh = { trips })
            val vm =
                MyTripViewModel(
                    tripId = "behia",
                    repository = repo,
                    api = FakeMyTripsApi(),
                    dispatchers = dispatchers,
                )

            vm.load()
            advanceUntilIdle()
            trips = emptyList()
            vm.load(forceReload = true)
            advanceUntilIdle()

            assertTrue(vm.uiState.value.loadState is LoadState.Failed)
        }

    @Test
    fun `MyTripsViewModel refreshes cached trips on reconnect and reloads empty list`() =
        runTest(testDispatcher) {
            val now = Instant.parse("2026-12-10T00:00:00Z")
            val cached = sampleTrip(id = "cached", endsAt = Instant.parse("2026-12-15T00:00:00Z"))
            val fresh = sampleTrip(id = "fresh", endsAt = Instant.parse("2026-12-15T00:00:00Z"))
            var offline = true
            val repo =
                FakeMyTripsRepository(
                    initialCache = listOf(cached),
                    onRefresh = {
                        if (offline) throw NetworkError.Offline()
                        listOf(fresh)
                    },
                )
            val vm =
                MyTripsViewModel(
                    repository = repo,
                    isSignedIn = { true },
                    dispatchers = dispatchers,
                    now = { now },
                )

            vm.load()
            advanceUntilIdle()
            assertEquals(listOf("cached"), vm.uiState.value.loadState.valueOrNull?.map { it.id })

            offline = false
            vm.onConnectionRestored()
            advanceUntilIdle()
            assertEquals(listOf("fresh"), vm.uiState.value.loadState.valueOrNull?.map { it.id })
        }

    @Test
    fun `MyTripsViewModel drops trip without endsAt once its start day has passed`() =
        runTest(testDispatcher) {
            val pastNoEnd = sampleTrip(id = "past", endsAt = null)
            val repo = FakeMyTripsRepository(onRefresh = { listOf(pastNoEnd) })
            val vm =
                MyTripsViewModel(
                    repository = repo,
                    isSignedIn = { true },
                    dispatchers = dispatchers,
                    now = { Instant.parse("2026-12-14T00:00:00Z") },
                )

            vm.load()
            advanceUntilIdle()

            assertTrue(vm.uiState.value.loadState.valueOrNull.orEmpty().isEmpty())
        }
}

private fun sampleTrip(
    id: String,
    status: MyTripStatus = MyTripStatus.Going,
    endsAt: Instant?,
    schedule: MyTripSchedule? = null,
): MyTrip =
    MyTrip(
        id = id,
        registrationId = "reg-$id",
        status = status,
        waiverSigned = true,
        paid = false,
        permit = null,
        event =
            TripSummary(
                kind = EventKind.Trip,
                name = "Trip $id",
                place = "Bagatao Island",
                heroImageUrl = null,
                startsAt = Instant.parse("2026-12-12T00:00:00Z"),
                endsAt = endsAt,
                fee = Money(150_000, "PHP"),
                payBy = Instant.parse("2026-12-12T00:00:00Z"),
            ),
        meetup = null,
        lead = null,
        team = null,
        schedule = schedule,
        bring = listOf(BringItem("b1", "Bible")),
        packed = emptySet(),
        remindNightBefore = false,
    )

private class FakeMyTripsRepository(
    initialCache: List<MyTrip>? = null,
    private val onRefresh: suspend () -> List<MyTrip>,
    private val onCachedTrips: suspend () -> Unit = {},
) : MyTripsRepository {
    private var cache: List<MyTrip>? = initialCache

    override suspend fun cachedTrips(): List<MyTrip>? {
        onCachedTrips()
        return cache
    }

    override suspend fun cachedTrip(eventId: String): MyTrip? =
        cache?.firstOrNull { it.id == eventId }

    override suspend fun refreshTrips(): List<MyTrip> {
        val fresh = onRefresh()
        cache = fresh
        return fresh
    }

    override suspend fun saveTrips(trips: List<MyTrip>) {
        cache = trips
    }

    override suspend fun clear() {
        cache = null
    }
}

private class FakeMyTripsApi(
    private val onSetPacked: suspend (Boolean, String, String) -> Unit = { _, _, _ -> },
    private val onSetReminder: suspend (Boolean, String) -> Unit = { _, _ -> },
) : MyTripsApi {
    override suspend fun trips(): List<MyTrip> = emptyList()

    override suspend fun setPacked(
        packed: Boolean,
        itemId: String,
        registrationId: String,
    ) {
        onSetPacked(packed, itemId, registrationId)
    }

    override suspend fun setReminder(
        isOn: Boolean,
        registrationId: String,
    ) {
        onSetReminder(isOn, registrationId)
    }
}
