package com.crossdrivemissions.crossdrive.app

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.connectivity.ConnectivityObserver
import com.crossdrivemissions.crossdrive.core.onboarding.OnboardingStore
import com.crossdrivemissions.crossdrive.core.push.PushRegistrar
import com.crossdrivemissions.crossdrive.core.session.AuthSession
import com.crossdrivemissions.crossdrive.core.session.SessionState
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
            val session = FakeAuthSession(initial = SessionState.SignedIn)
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

    private class FakeAuthSession(
        initial: SessionState,
    ) : AuthSession {
        private val _state = MutableStateFlow(initial)
        override val state: StateFlow<SessionState> = _state

        override suspend fun restore() = Unit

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
