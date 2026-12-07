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
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class EventDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val fixedClock = Clock.fixed(Instant.parse("2026-12-10T04:00:00Z"), ZoneOffset.UTC)

    @Test
    fun `load fetches EventDetail computes countdown and skips duplicate loads unless forced`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeDetailApi { sampleDetail() }
            val vm = newViewModel(api)

            vm.load()
            advanceUntilIdle()
            vm.load()
            advanceUntilIdle()

            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals("behia", loaded.value.event.id)
            assertEquals("Starts in 2 days", vm.uiState.value.countdownLabel)
            assertFalse(vm.uiState.value.isUnavailable)
            assertEquals(1, api.calls)

            vm.load(forceReload = true)
            advanceUntilIdle()
            assertEquals(2, api.calls)
        }

    @Test
    fun `load cancels previous job and ignores stale response`() =
        runTest(mainDispatcherRule.dispatcher) {
            val firstGate = CompletableDeferred<EventDetail>()
            val secondGate = CompletableDeferred<EventDetail>()
            var firstCancelled = false
            var call = 0
            val api =
                FakeDetailApi {
                    call += 1
                    if (call == 1) {
                        try {
                            firstGate.await()
                        } catch (cancelled: CancellationException) {
                            firstCancelled = true
                            withContext(NonCancellable) { secondGate.await() }
                            throw cancelled
                        }
                    } else {
                        secondGate.await()
                    }
                }
            val vm = newViewModel(api)

            vm.load()
            runCurrent()
            vm.load(forceReload = true)
            secondGate.complete(sampleDetail(title = "Fresh Title"))
            advanceUntilIdle()

            assertTrue(firstCancelled)
            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals("Fresh Title", loaded.value.event.title)
        }

    @Test
    fun `load sets isUnavailable on 404 and does not retry when connection restores`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeDetailApi { throw NetworkError.NotFound() }
            val vm = newViewModel(api)

            vm.load()
            advanceUntilIdle()

            assertTrue(vm.uiState.value.loadState is LoadState.Failed)
            assertTrue(vm.uiState.value.isUnavailable)
            assertEquals(1, api.calls)

            vm.onConnectionRestored()
            advanceUntilIdle()
            assertEquals(1, api.calls)
        }

    @Test
    fun `load sets offline state and retries on connection restored`() =
        runTest(mainDispatcherRule.dispatcher) {
            var failOffline = true
            val api =
                FakeDetailApi {
                    if (failOffline) throw NetworkError.Offline() else sampleDetail()
                }
            val vm = newViewModel(api)

            vm.load()
            advanceUntilIdle()
            assertEquals(LoadState.Offline, vm.uiState.value.loadState)

            failOffline = false
            vm.onConnectionRestored()
            advanceUntilIdle()
            assertTrue(vm.uiState.value.loadState is LoadState.Loaded)
        }

    @Test
    fun `load sets failed state on decoding and unexpected exceptions and handles toasts`() =
        runTest(mainDispatcherRule.dispatcher) {
            val decodingVm = newViewModel(FakeDetailApi { throw NetworkError.Decoding() })
            val unexpectedVm = newViewModel(FakeDetailApi { throw IllegalStateException("boom") })

            decodingVm.load()
            unexpectedVm.load()
            advanceUntilIdle()
            decodingVm.showToast(EventDetailToast.NoMapsApp)

            assertTrue(decodingVm.uiState.value.loadState is LoadState.Failed)
            assertFalse(decodingVm.uiState.value.isUnavailable)
            assertTrue(unexpectedVm.uiState.value.loadState is LoadState.Failed)
            assertEquals(EventDetailToast.NoMapsApp, decodingVm.uiState.value.toast)

            decodingVm.consumeToast()
            assertNull(decodingVm.uiState.value.toast)
        }

    private fun newViewModel(api: EventsApi): EventDetailViewModel =
        EventDetailViewModel(
            eventId = "behia",
            eventsApi = api,
            dispatchers = TestDispatchers(mainDispatcherRule.dispatcher),
            clock = fixedClock,
        )

    private fun sampleDetail(title: String = "Behia Mission Trip"): EventDetail =
        EventDetail(
            event =
                Event(
                    id = "behia",
                    kind = EventKind.Trip,
                    title = title,
                    place = "Bagatao Island",
                    startsAt = Instant.parse("2026-12-11T22:00:00Z"),
                    endsAt = Instant.parse("2026-12-14T10:00:00Z"),
                    travelTime = "1 hr by boat",
                    fee = Money(150_000L),
                    capacity = 34,
                    registeredCount = 22,
                    isClosed = false,
                ),
            summary = "Many families have not heard.",
            background = "Most families fish for a living.",
            photoUrls = emptyList(),
            roles = emptyList(),
            peopleCount = 1200,
            location = null,
            covers = emptyList(),
            notCovered = null,
            bringList = emptyList(),
            registration = null,
            meetup = null,
            waiver = null,
            pay = null,
        )

    private class FakeDetailApi(
        private val block: suspend (String) -> EventDetail,
    ) : EventsApi {
        var calls: Int = 0

        override suspend fun events(): List<Event> = emptyList()

        override suspend fun event(id: String): EventDetail {
            calls += 1
            return block(id)
        }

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
