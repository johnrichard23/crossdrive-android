package com.crossdrivemissions.crossdrive.features.registration

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.EventRole
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.RegistrationResult
import com.crossdrivemissions.crossdrive.models.RegistrationRoleChoice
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrationViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `camp skips Role step and full team cannot be chosen`() {
        val campVm = newViewModel(sampleDetail(kind = EventKind.Camp))
        assertEquals(
            listOf(RegistrationStep.Details, RegistrationStep.Waiver, RegistrationStep.Done),
            campVm.uiState.value.steps,
        )

        val tripVm = newViewModel(sampleDetail(kind = EventKind.Trip))
        tripVm.onAction(RegistrationAction.ChooseRole(RegistrationRoleChoice.Team("logistics")))
        assertEquals(RegistrationRoleChoice.Anywhere, tripVm.uiState.value.form.role)
        tripVm.onAction(RegistrationAction.ChooseRole(RegistrationRoleChoice.Team("cooking")))
        assertEquals(RegistrationRoleChoice.Team("cooking"), tripVm.uiState.value.form.role)
    }

    @Test
    fun `details and waiver validation enforces PH mobile and minor guardian rules`() {
        val vm = newViewModel(sampleDetail(kind = EventKind.Trip))
        vm.onAction(RegistrationAction.Continue) // Role -> Details

        vm.onAction(RegistrationAction.PhoneChanged("12345"))
        vm.onAction(RegistrationAction.ToggleMinor(true))
        vm.onAction(RegistrationAction.Continue)
        assertEquals(RegistrationStep.Details, vm.uiState.value.step)
        assertEquals(RegistrationFieldError.InvalidPhone, vm.uiState.value.errors[RegistrationField.Phone])
        assertEquals(
            RegistrationFieldError.EmptyEmergencyName,
            vm.uiState.value.errors[RegistrationField.EmergencyName],
        )

        vm.onAction(RegistrationAction.PhoneChanged("0917 123 4567"))
        vm.onAction(RegistrationAction.EmergencyNameChanged("Maria"))
        vm.onAction(RegistrationAction.EmergencyPhoneChanged("09181234567"))
        vm.onAction(RegistrationAction.Continue) // Details -> Waiver
        assertEquals(RegistrationStep.Waiver, vm.uiState.value.step)

        vm.onAction(RegistrationAction.Continue)
        assertEquals(RegistrationFieldError.EmptySignature, vm.uiState.value.errors[RegistrationField.Signature])
        assertEquals(RegistrationFieldError.EmptyGuardianName, vm.uiState.value.errors[RegistrationField.GuardianName])
    }

    @Test
    fun `double tap sends once and 409 last slot taken switches to waitlist with fresh idempotency key`() =
        runTest(mainDispatcherRule.dispatcher) {
            val gate = CompletableDeferred<RegistrationResult>()
            val api = FakeRegistrationApi { _, _, _ -> gate.await() }
            val vm = newViewModel(sampleDetail(kind = EventKind.Trip), api = api)

            fillValidTripForm(vm)
            vm.onAction(RegistrationAction.Continue)
            vm.onAction(RegistrationAction.Continue)
            runCurrent()

            assertEquals(RegistrationSendState.Sending, vm.uiState.value.sendState)
            assertEquals(1, api.keys.size)

            gate.completeExceptionally(NetworkError.Http(statusCode = 409))
            advanceUntilIdle()
            assertEquals(RegistrationSendState.LastSlotTaken, vm.uiState.value.sendState)

            api.nextBlock = { _, submission, _ ->
                assertTrue(submission.waitlist)
                RegistrationResult("reg-2", RegistrationStatus.Waitlisted, null, false)
            }
            vm.onAction(RegistrationAction.JoinWaitingList)
            advanceUntilIdle()

            assertEquals(2, api.keys.size)
            assertNotEquals(api.keys[0], api.keys[1])
            assertEquals(RegistrationStep.Done, vm.uiState.value.step)
            assertEquals(RegistrationStatus.Waitlisted, vm.uiState.value.result?.status)
        }

    private fun fillValidTripForm(vm: RegistrationViewModel) {
        vm.onAction(RegistrationAction.Continue) // Role -> Details
        vm.onAction(RegistrationAction.PhoneChanged("09171234567"))
        vm.onAction(RegistrationAction.EmergencyNameChanged("Maria"))
        vm.onAction(RegistrationAction.EmergencyPhoneChanged("09181234567"))
        vm.onAction(RegistrationAction.Continue) // Details -> Waiver
        vm.onAction(RegistrationAction.SignatureChanged("Joy Bañares"))
    }

    private fun newViewModel(
        detail: EventDetail,
        api: FakeRegistrationApi = FakeRegistrationApi(),
    ): RegistrationViewModel =
        RegistrationViewModel(
            detail = detail,
            eventsApi = api,
            dispatchers = TestDispatchers(mainDispatcherRule.dispatcher),
        )

    private fun sampleDetail(kind: EventKind): EventDetail =
        EventDetail(
            event =
                Event(
                    id = "behia-2026",
                    kind = kind,
                    title = "Behia Mission Trip",
                    place = "Bagatao Island",
                    startsAt = Instant.parse("2026-12-12T00:00:00Z"),
                    endsAt = Instant.parse("2026-12-14T00:00:00Z"),
                    travelTime = "1 hr by boat",
                    fee = Money(150_000, "PHP"),
                    capacity = 30,
                    registeredCount = 18,
                    isClosed = false,
                ),
            summary = "Summary",
            background = "Background",
            photoUrls = emptyList(),
            roles =
                listOf(
                    EventRole("cooking", "Cooking", "Cook meals", "cooking", 4),
                    EventRole("logistics", "Logistics", "Boats", "logistics", 0),
                ),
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

    private class FakeRegistrationApi(
        var nextBlock: suspend (String, RegistrationSubmission, String) -> RegistrationResult = { _, _, _ ->
            RegistrationResult("reg-1", RegistrationStatus.Going, "BEHIA-4821", false)
        },
    ) : EventsApi {
        val keys = mutableListOf<String>()

        override suspend fun events(): List<Event> = emptyList()

        override suspend fun event(id: String): EventDetail = throw NetworkError.NotFound()

        override suspend fun register(
            eventId: String,
            submission: RegistrationSubmission,
            idempotencyKey: String,
        ): RegistrationResult {
            keys.add(idempotencyKey)
            return nextBlock(eventId, submission, idempotencyKey)
        }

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
