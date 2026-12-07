package com.crossdrivemissions.crossdrive.app

import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LaunchRouter
import com.crossdrivemissions.crossdrive.core.connectivity.ConnectivityObserver
import com.crossdrivemissions.crossdrive.core.onboarding.OnboardingStore
import com.crossdrivemissions.crossdrive.core.push.PushRegistrar
import com.crossdrivemissions.crossdrive.core.session.AuthSession
import com.crossdrivemissions.crossdrive.core.session.SessionState
import com.crossdrivemissions.crossdrive.core.trips.MyTripsRepository
import com.crossdrivemissions.crossdrive.features.entry.AccountGateRequest
import com.crossdrivemissions.crossdrive.features.entry.GateTripContext
import com.crossdrivemissions.crossdrive.features.main.MainTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CoordinatorUiState(
    val flow: AppFlow = AppFlow.Launching,
    val selectedTab: MainTab = MainTab.Home,
    val isOffline: Boolean = false,
    val mainResetToken: Int = 0,
    val tabPopRootCounter: Int = 0,
    val isSigningOut: Boolean = false,
    val isCompletingOnboarding: Boolean = false,
    val accountGate: AccountGateRequest? = null,
)

class AppCoordinator(
    private val features: AppFeatures,
    private val authSession: AuthSession,
    private val onboardingStore: OnboardingStore,
    private val pushRegistrar: PushRegistrar,
    private val connectivityObserver: ConnectivityObserver,
    private val dispatchers: DispatcherProvider,
    private val scope: CoroutineScope,
    private val myTripsRepository: MyTripsRepository? = null,
) {
    private val _uiState = MutableStateFlow(CoordinatorUiState())
    val uiState: StateFlow<CoordinatorUiState> = _uiState.asStateFlow()

    private var started = false
    private var gateCounter = 0L
    private var pendingGateAction: (() -> Unit)? = null

    fun start() {
        if (started) return
        started = true

        scope.launch(dispatchers.main) {
            connectivityObserver.isOnline.collect { online ->
                _uiState.update { it.copy(isOffline = !online) }
            }
        }

        scope.launch(dispatchers.main) {
            authSession.restore()
            val onboardingDone = onboardingStore.isCompleted()
            val nextFlow =
                LaunchRouter.flow(
                    features = features,
                    session = authSession.state.value,
                    onboardingDone = onboardingDone,
                )
            _uiState.update { it.copy(flow = nextFlow) }
        }
    }

    fun completeOnboarding() {
        val snapshot = _uiState.value
        if (snapshot.isCompletingOnboarding || snapshot.flow != AppFlow.Onboarding) return
        _uiState.update { it.copy(isCompletingOnboarding = true) }

        scope.launch(dispatchers.main) {
            try {
                onboardingStore.markCompleted()
                val nextFlow =
                    LaunchRouter.flow(
                        features = features,
                        session = authSession.state.value,
                        onboardingDone = true,
                    )
                _uiState.update { it.copy(flow = nextFlow, isCompletingOnboarding = false) }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                _uiState.update { it.copy(isCompletingOnboarding = false) }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { current ->
            if (current.selectedTab == tab) {
                current.copy(tabPopRootCounter = current.tabPopRootCounter + 1)
            } else {
                current.copy(selectedTab = tab)
            }
        }
    }

    fun requireAccount(
        trip: GateTripContext? = null,
        onAuthorized: () -> Unit,
    ) {
        if (authSession.state.value is SessionState.SignedIn) {
            onAuthorized()
            return
        }
        pendingGateAction = onAuthorized
        gateCounter += 1L
        val requestId = gateCounter
        _uiState.update { it.copy(accountGate = AccountGateRequest(id = requestId, trip = trip)) }
    }

    fun onAccountAuthenticated() {
        val action = pendingGateAction
        pendingGateAction = null
        _uiState.update { it.copy(accountGate = null) }
        action?.invoke()
    }

    fun dismissAccountGate() {
        pendingGateAction = null
        _uiState.update { it.copy(accountGate = null) }
    }

    /**
     * Sign-out routine (Constitution §7): sets in-flight flag before first suspend,
     * unregisters push, clears session/secrets, and resets UI state.
     */
    fun signOut() {
        if (_uiState.value.isSigningOut) return
        _uiState.update { it.copy(isSigningOut = true) }

        scope.launch(dispatchers.main) {
            try {
                pushRegistrar.unregister()
                authSession.signOut()
                try {
                    myTripsRepository?.clear()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    AppLog.warn(domain = "auth", code = "trips_clear_failed")
                }
                val onboardingDone = onboardingStore.isCompleted()
                val nextFlow =
                    LaunchRouter.flow(
                        features = features,
                        session = authSession.state.value,
                        onboardingDone = onboardingDone,
                    )
                pendingGateAction = null
                _uiState.update { current ->
                    current.copy(
                        flow = nextFlow,
                        selectedTab = MainTab.Home,
                        mainResetToken = current.mainResetToken + 1,
                        isSigningOut = false,
                        accountGate = null,
                    )
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                _uiState.update { it.copy(isSigningOut = false) }
            }
        }
    }
}
