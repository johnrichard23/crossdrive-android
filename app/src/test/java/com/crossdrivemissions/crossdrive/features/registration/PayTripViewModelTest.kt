package com.crossdrivemissions.crossdrive.features.registration

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.RegistrationResult
import com.crossdrivemissions.crossdrive.models.RegistrationStatus
import com.crossdrivemissions.crossdrive.models.RegistrationSubmission
import com.crossdrivemissions.crossdrive.networking.EventsApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class PayTripViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `markSent guards double tap and transitions to Sent`() =
        runTest(mainDispatcherRule.dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val api = FakePayApi { gate.await() }
            val vm =
                PayTripViewModel(
                    detail = sampleDetail(),
                    registration = RegistrationResult("reg-1", RegistrationStatus.Going, "BEHIA-4821", false),
                    eventsApi = api,
                    dispatchers = TestDispatchers(mainDispatcherRule.dispatcher),
                )

            vm.markSent()
            vm.markSent()
            runCurrent()
            assertTrue(vm.uiState.value.isSending)
            assertEquals(1, api.calls)

            gate.complete(Unit)
            advanceUntilIdle()
            assertFalse(vm.uiState.value.isSending)
            assertEquals(PayProgress.Sent, vm.uiState.value.progress)
            assertFalse(vm.uiState.value.showsHowToPay)

            vm.showHowToPayAgain()
            assertTrue(vm.uiState.value.showsHowToPay)
        }

    private fun sampleDetail(): EventDetail =
        EventDetail(
            event =
                Event(
                    id = "behia-2026",
                    kind = EventKind.Trip,
                    title = "Behia Mission Trip",
                    place = "Bagatao Island",
                    startsAt = Instant.parse("2026-12-12T00:00:00Z"),
                    endsAt = Instant.parse("2026-12-14T00:00:00Z"),
                    travelTime = null,
                    fee = Money(150_000, "PHP"),
                    capacity = 30,
                    registeredCount = 18,
                    isClosed = false,
                ),
            summary = "Summary",
            background = "Background",
            photoUrls = emptyList(),
            roles = emptyList(),
            peopleCount = null,
            location = null,
            covers = emptyList(),
            notCovered = null,
            bringList = emptyList(),
            registration = null,
            meetup = null,
            waiver = null,
            pay = null,
        )

    private class FakePayApi(
        private val block: suspend () -> Unit,
    ) : EventsApi {
        var calls = 0

        override suspend fun events(): List<Event> = emptyList()

        override suspend fun event(id: String): EventDetail = throw NetworkError.NotFound()

        override suspend fun register(
            eventId: String,
            submission: RegistrationSubmission,
            idempotencyKey: String,
        ): RegistrationResult = throw NetworkError.NotFound()

        override suspend fun markPaymentSent(registrationId: String) {
            calls += 1
            block()
        }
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
