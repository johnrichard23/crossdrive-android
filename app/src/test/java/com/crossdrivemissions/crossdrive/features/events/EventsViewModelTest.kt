package com.crossdrivemissions.crossdrive.features.events

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.networking.EventsApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class EventsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `load fetches events and transitions from loading to loaded`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeEventsApi { listOf(sampleTrip(), sampleCamp()) }
            val vm = EventsViewModel(api, TestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()

            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals(2, loaded.value.size)
            assertFalse(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `load skips second fetch when already loaded unless forceReload is true`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeEventsApi { listOf(sampleTrip()) }
            val vm = EventsViewModel(api, TestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            vm.load()
            advanceUntilIdle()
            assertEquals(1, api.calls)

            vm.load(forceReload = true)
            advanceUntilIdle()
            assertEquals(2, api.calls)
        }

    @Test
    fun `load ignores stale response when a newer load finishes first`() =
        runTest(mainDispatcherRule.dispatcher) {
            val firstGate = CompletableDeferred<List<Event>>()
            val secondGate = CompletableDeferred<List<Event>>()
            var call = 0
            val api =
                FakeEventsApi {
                    call += 1
                    if (call == 1) withContext(NonCancellable) { firstGate.await() } else secondGate.await()
                }
            val vm = EventsViewModel(api, TestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            runCurrent()
            vm.load(forceReload = true)
            secondGate.complete(listOf(sampleCamp()))
            advanceUntilIdle()
            firstGate.complete(listOf(sampleTrip()))
            advanceUntilIdle()

            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals(listOf("camp-feb"), loaded.value.map { it.id })
        }

    @Test
    fun `starting a new load cancels previous in-flight load job`() =
        runTest(mainDispatcherRule.dispatcher) {
            val firstGate = CompletableDeferred<List<Event>>()
            var firstCancelled = false
            var call = 0
            val api =
                FakeEventsApi {
                    call += 1
                    if (call == 1) {
                        try {
                            firstGate.await()
                        } catch (cancelled: CancellationException) {
                            firstCancelled = true
                            throw cancelled
                        }
                    } else {
                        listOf(sampleCamp())
                    }
                }
            val vm = EventsViewModel(api, TestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            runCurrent()
            vm.load(forceReload = true)
            advanceUntilIdle()

            assertTrue(firstCancelled)
            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals(listOf("camp-feb"), loaded.value.map { it.id })
        }

    @Test
    fun `load sets offline state on NetworkError Offline and retries on connection restored`() =
        runTest(mainDispatcherRule.dispatcher) {
            var failOffline = true
            val api =
                FakeEventsApi {
                    if (failOffline) throw NetworkError.Offline() else listOf(sampleTrip())
                }
            val vm = EventsViewModel(api, TestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            assertEquals(LoadState.Offline, vm.uiState.value.loadState)

            failOffline = false
            vm.onConnectionRestored()
            advanceUntilIdle()
            assertTrue(vm.uiState.value.loadState is LoadState.Loaded)
        }

    @Test
    fun `forceReload failure keeps loaded events and emits typed toast`() =
        runTest(mainDispatcherRule.dispatcher) {
            var shouldFail = false
            val api =
                FakeEventsApi {
                    if (shouldFail) throw NetworkError.Http(500) else listOf(sampleTrip())
                }
            val vm = EventsViewModel(api, TestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            shouldFail = true
            vm.load(forceReload = true)
            advanceUntilIdle()

            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals(1, loaded.value.size)
            assertEquals(EventsToast.ServerError, vm.uiState.value.toast)
            vm.consumeToast()
            assertNull(vm.uiState.value.toast)
        }

    @Test
    fun `load transitions to LoadState Failed on initial http decoding and unexpected errors`() =
        runTest(mainDispatcherRule.dispatcher) {
            val errors =
                listOf<Throwable>(
                    NetworkError.Http(500),
                    NetworkError.Decoding(),
                    IllegalStateException("unexpected"),
                )

            for (failure in errors) {
                val vm =
                    EventsViewModel(
                        eventsApi = FakeEventsApi { throw failure },
                        dispatchers = TestDispatchers(mainDispatcherRule.dispatcher),
                    )
                vm.load()
                advanceUntilIdle()
                assertTrue(vm.uiState.value.loadState is LoadState.Failed)
                assertFalse(vm.uiState.value.isRefreshing)
            }
        }

    @Test
    fun `showToast updates toast and consumeToast clears it`() {
        val vm = EventsViewModel(FakeEventsApi { emptyList() }, TestDispatchers(mainDispatcherRule.dispatcher))

        vm.showToast(EventsToast.DetailComingSoon)
        assertEquals(EventsToast.DetailComingSoon, vm.uiState.value.toast)

        vm.consumeToast()
        assertNull(vm.uiState.value.toast)
    }

    @Test
    fun `selectKind filters visibleEvents by Trip Camp or All`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeEventsApi { listOf(sampleTrip(), sampleCamp()) }
            val vm = EventsViewModel(api, TestDispatchers(mainDispatcherRule.dispatcher))
            vm.load()
            advanceUntilIdle()

            vm.selectKind(EventKind.Trip)
            assertEquals(listOf("behia"), vm.uiState.value.visibleEvents.map { it.id })

            vm.selectKind(EventKind.Camp)
            assertEquals(listOf("camp-feb"), vm.uiState.value.visibleEvents.map { it.id })

            vm.selectKind(null)
            assertEquals(listOf("behia", "camp-feb"), vm.uiState.value.visibleEvents.map { it.id })
        }

    private fun sampleTrip(): Event =
        Event(
            id = "behia",
            kind = EventKind.Trip,
            title = "Behia Mission Trip",
            place = "Bagatao Island",
            startsAt = Instant.parse("2026-12-11T22:00:00Z"),
            endsAt = Instant.parse("2026-12-14T10:00:00Z"),
            travelTime = "1 hr by boat",
            fee = Money(150_000L),
            capacity = 34,
            registeredCount = 22,
            isClosed = false,
        )

    private fun sampleCamp(): Event =
        Event(
            id = "camp-feb",
            kind = EventKind.Camp,
            title = "Young Missionaries Camp",
            place = "Venue to be announced",
            startsAt = Instant.parse("2027-02-19T22:00:00Z"),
            endsAt = Instant.parse("2027-02-22T04:00:00Z"),
            travelTime = null,
            fee = Money(100_000L),
            capacity = 30,
            registeredCount = 12,
            isClosed = false,
        )

    private class FakeEventsApi(
        private val block: suspend () -> List<Event>,
    ) : EventsApi {
        var calls: Int = 0

        override suspend fun events(): List<Event> {
            calls += 1
            return block()
        }

        override suspend fun event(id: String): EventDetail = throw NetworkError.NotFound()

        override suspend fun register(
            eventId: String,
            submission: com.crossdrivemissions.crossdrive.models.RegistrationSubmission,
            idempotencyKey: String,
        ): com.crossdrivemissions.crossdrive.models.RegistrationResult =
            throw NetworkError.NotFound()

        override suspend fun markPaymentSent(registrationId: String) = Unit
    }

    private class TestDispatchers(
        private val dispatcher: TestDispatcher,
    ) : DispatcherProvider {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }

    class MainDispatcherRule(
        val dispatcher: TestDispatcher = StandardTestDispatcher(),
    ) : TestWatcher() {
        override fun starting(description: Description) {
            Dispatchers.setMain(dispatcher)
        }

        override fun finished(description: Description) {
            Dispatchers.resetMain()
        }
    }
}
