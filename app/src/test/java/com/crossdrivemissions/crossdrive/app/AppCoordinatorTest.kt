package com.crossdrivemissions.crossdrive.app

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.connectivity.ConnectivityObserver
import com.crossdrivemissions.crossdrive.core.onboarding.OnboardingStore
import com.crossdrivemissions.crossdrive.core.push.PushRegistrar
import com.crossdrivemissions.crossdrive.core.session.AuthSession
import com.crossdrivemissions.crossdrive.core.session.AuthUser
import com.crossdrivemissions.crossdrive.core.session.SessionState
import com.crossdrivemissions.crossdrive.core.session.SignUpOutcome
import com.crossdrivemissions.crossdrive.features.entry.GateTripContext
import com.crossdrivemissions.crossdrive.features.main.MainTab
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppCoordinatorTest {
    @Test
    fun `start routes first-launch guest to onboarding and completing onboarding enters main`() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val onboarding = FakeOnboardingStore(completed = false)
            val coordinator = makeCoordinator(testDispatcher, this, onboarding = onboarding)

            coordinator.start()
            runCurrent()
            assertEquals(AppFlow.Onboarding, coordinator.uiState.value.flow)

            coordinator.completeOnboarding()
            runCurrent()
            assertTrue(onboarding.isCompleted())
            assertEquals(AppFlow.Main, coordinator.uiState.value.flow)
        }

    @Test
    fun `signOut unregisters push clears session bumps reset token and resets tab to home`() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val session = FakeAuthSession(initial = SessionState.SignedIn(sampleUser()))
            val push = FakePushRegistrar()
            val onboarding = FakeOnboardingStore(completed = true)
            val coordinator =
                makeCoordinator(
                    dispatcher = testDispatcher,
                    scope = this,
                    session = session,
                    push = push,
                    onboarding = onboarding,
                )

            coordinator.start()
            runCurrent()
            coordinator.selectTab(MainTab.Profile)
            assertEquals(MainTab.Profile, coordinator.uiState.value.selectedTab)

            coordinator.signOut()
            runCurrent()

            assertTrue(push.unregisterCalled)
            assertEquals(SessionState.SignedOut, session.state.value)
            assertEquals(MainTab.Home, coordinator.uiState.value.selectedTab)
            assertEquals(1, coordinator.uiState.value.mainResetToken)
            assertFalse(coordinator.uiState.value.isSigningOut)
        }

    @Test
    fun `completeOnboarding ignores duplicate calls while saving and clears in-flight flag`() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val gate = CompletableDeferred<Unit>()
            val onboarding = FakeOnboardingStore(completed = false, markGate = gate)
            val coordinator = makeCoordinator(testDispatcher, this, onboarding = onboarding)

            coordinator.start()
            runCurrent()
            coordinator.completeOnboarding()
            coordinator.completeOnboarding()
            runCurrent()

            assertTrue(coordinator.uiState.value.isCompletingOnboarding)
            assertEquals(1, onboarding.markCompletedCalls)

            gate.complete(Unit)
            runCurrent()

            assertFalse(coordinator.uiState.value.isCompletingOnboarding)
            assertEquals(AppFlow.Main, coordinator.uiState.value.flow)
        }

    @Test
    fun `requireAccount opens gate when signed out and runs pending action after auth`() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val coordinator = makeCoordinator(testDispatcher, this)
            var authorizedCalls = 0
            val trip = GateTripContext("behia", "Behia Mission Trip", "Dec 12 to 14 · Bagatao Island")

            coordinator.requireAccount(trip = trip) { authorizedCalls += 1 }
            assertEquals(0, authorizedCalls)
            assertNotNull(coordinator.uiState.value.accountGate)
            assertEquals("behia", coordinator.uiState.value.accountGate?.trip?.eventId)

            coordinator.onAccountAuthenticated()
            assertNull(coordinator.uiState.value.accountGate)
            assertEquals(1, authorizedCalls)

            coordinator.requireAccount(trip = trip) { authorizedCalls += 1 }
            coordinator.dismissAccountGate()
            assertNull(coordinator.uiState.value.accountGate)
            assertEquals(1, authorizedCalls)
        }

    @Test
    fun `requireAccount invokes action immediately when already signed in`() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val coordinator =
                makeCoordinator(
                    dispatcher = testDispatcher,
                    scope = this,
                    session = FakeAuthSession(SessionState.SignedIn(sampleUser())),
                )
            var authorizedCalls = 0

            coordinator.requireAccount { authorizedCalls += 1 }

            assertNull(coordinator.uiState.value.accountGate)
            assertEquals(1, authorizedCalls)
        }

    private fun makeCoordinator(
        dispatcher: CoroutineDispatcher,
        scope: TestScope,
        features: AppFeatures = AppFeatures(),
        session: FakeAuthSession = FakeAuthSession(SessionState.SignedOut),
        onboarding: FakeOnboardingStore = FakeOnboardingStore(completed = true),
        push: FakePushRegistrar = FakePushRegistrar(),
        connectivity: FakeConnectivityObserver = FakeConnectivityObserver(online = true),
    ): AppCoordinator =
        AppCoordinator(
            features = features,
            authSession = session,
            onboardingStore = onboarding,
            pushRegistrar = push,
            connectivityObserver = connectivity,
            dispatchers = TestDispatcherProvider(dispatcher),
            scope = scope.backgroundScope,
        )

    private class TestDispatcherProvider(
        private val d: CoroutineDispatcher,
    ) : DispatcherProvider {
        override val main: CoroutineDispatcher = d
        override val io: CoroutineDispatcher = d
        override val default: CoroutineDispatcher = d
    }

    private fun sampleUser(): AuthUser = AuthUser(id = "u1", email = "joy@example.com", name = "Joy")

    private class FakeAuthSession(
        initial: SessionState,
    ) : AuthSession {
        private val _state = MutableStateFlow(initial)
        override val state: StateFlow<SessionState> = _state

        override suspend fun restore() = Unit

        override suspend fun refreshIfNeeded() = Unit

        override suspend fun signIn(
            email: String,
            password: String,
        ): Result<AuthUser> {
            val user = AuthUser("u1", email, "Joy")
            _state.value = SessionState.SignedIn(user)
            return Result.success(user)
        }

        override suspend fun signUp(
            name: String,
            email: String,
            password: String,
            hasAgreed: Boolean,
        ): Result<SignUpOutcome> = Result.success(SignUpOutcome.VerificationRequired)

        override suspend fun sendVerificationLink(email: String): Result<Unit> = Result.success(Unit)

        override suspend fun sendResetLink(email: String): Result<Unit> = Result.success(Unit)

        override suspend fun signOut() {
            _state.value = SessionState.SignedOut
        }
    }

    private class FakeOnboardingStore(
        private var completed: Boolean,
        private val markGate: CompletableDeferred<Unit>? = null,
    ) : OnboardingStore {
        var markCompletedCalls: Int = 0

        override suspend fun isCompleted(): Boolean = completed

        override suspend fun markCompleted() {
            markCompletedCalls += 1
            markGate?.await()
            completed = true
        }
    }

    private class FakePushRegistrar : PushRegistrar {
        var unregisterCalled: Boolean = false

        override suspend fun registerIfPermitted() = Unit

        override suspend fun unregister() {
            unregisterCalled = true
        }
    }

    private class FakeConnectivityObserver(
        online: Boolean,
    ) : ConnectivityObserver {
        override val isOnline: StateFlow<Boolean> = MutableStateFlow(online)
    }
}
