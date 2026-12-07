package com.crossdrivemissions.crossdrive.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.features.entry.EntrySheet
import com.crossdrivemissions.crossdrive.features.entry.EntryViewModel
import com.crossdrivemissions.crossdrive.features.entry.toGateTripContext
import com.crossdrivemissions.crossdrive.features.events.EventDetailScreen
import com.crossdrivemissions.crossdrive.features.events.EventDetailSource
import com.crossdrivemissions.crossdrive.features.events.EventDetailToast
import com.crossdrivemissions.crossdrive.features.events.EventDetailViewModel
import com.crossdrivemissions.crossdrive.features.events.EventsScreen
import com.crossdrivemissions.crossdrive.features.events.EventsViewModel
import com.crossdrivemissions.crossdrive.features.main.MainTabScreen
import com.crossdrivemissions.crossdrive.features.onboarding.OnboardingScreen
import com.crossdrivemissions.crossdrive.features.onboarding.SplashScreen
import com.crossdrivemissions.crossdrive.features.registration.PayTripViewModel
import com.crossdrivemissions.crossdrive.features.registration.RegistrationSheet
import com.crossdrivemissions.crossdrive.features.registration.RegistrationViewModel
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventLocation
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
fun RootScreen(
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    val state by container.coordinator.uiState.collectAsStateWithLifecycle()
    val darkTheme = isSystemInDarkTheme()
    val useDarkSystemBarIcons =
        !darkTheme && state.flow != AppFlow.Launching && state.flow != AppFlow.Onboarding

    CrossdriveTheme(darkTheme = darkTheme) {
        SystemBarStyleEffect(darkIcons = useDarkSystemBarIcons)
        Surface(
            color = CrossdriveTheme.colors.background,
            modifier = modifier.fillMaxSize(),
        ) {
            Crossfade(
                targetState = state.flow,
                animationSpec = CrossdriveTheme.motion.enterSpec(),
                label = "appFlowCrossfade",
            ) { flow ->
                when (flow) {
                    AppFlow.Launching -> SplashScreen()
                    AppFlow.Onboarding ->
                        OnboardingScreen(
                            onComplete = container.coordinator::completeOnboarding,
                            isCompleting = state.isCompletingOnboarding,
                        )
                    AppFlow.Auth ->
                        CDStatePanel(
                            state =
                                DataStateUi.Empty(
                                    title = stringResource(R.string.auth_placeholder_title),
                                    body = stringResource(R.string.auth_placeholder_body),
                                ),
                        )
                    AppFlow.Main -> MainFlowContent(container = container, state = state)
                }
            }

            val gate = state.accountGate
            if (gate != null) {
                val entryViewModel: EntryViewModel =
                    viewModel(
                        key = "entry_${gate.id}",
                        factory =
                            EntryViewModel.factory(
                                authSession = container.authSession,
                                dispatchers = container.dispatchers,
                                onAuthenticated = { container.coordinator.onAccountAuthenticated() },
                                initialOffline = state.isOffline,
                            ),
                    )
                val entryState by entryViewModel.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(state.isOffline) {
                    entryViewModel.setOffline(state.isOffline)
                }
                EntrySheet(
                    state = entryState,
                    trip = gate.trip,
                    onDismiss = { container.coordinator.dismissAccountGate() },
                    onAction = entryViewModel::onAction,
                )
            }
        }
    }
}

@Composable
private fun SystemBarStyleEffect(darkIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view, darkIcons) {
        val window = view.context.findActivity()?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = darkIcons
            controller.isAppearanceLightNavigationBars = darkIcons
        }
        onDispose {}
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@Composable
private fun MainFlowContent(
    container: AppContainer,
    state: CoordinatorUiState,
) {
    val eventsViewModel: EventsViewModel =
        viewModel(
            key = "events_${state.mainResetToken}",
            factory = EventsViewModel.factory(container.eventsApi, container.dispatchers),
        )
    val eventsState by eventsViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    MainTabScreen(
        selectedTab = state.selectedTab,
        onSelectTab = container.coordinator::selectTab,
        isOffline = state.isOffline,
        resetToken = state.mainResetToken,
        tabPopRootCounter = state.tabPopRootCounter,
        eventsContent = { onOpenEvent ->
            LaunchedEffect(eventsViewModel) {
                eventsViewModel.load()
            }
            LaunchedEffect(eventsViewModel, state.isOffline) {
                if (!state.isOffline) {
                    eventsViewModel.onConnectionRestored()
                }
            }
            EventsScreen(
                state = eventsState,
                onSelectScope = eventsViewModel::selectScope,
                onSelectKind = eventsViewModel::selectKind,
                onRefresh = { eventsViewModel.load(forceReload = true) },
                onRetry = { eventsViewModel.load(forceReload = true) },
                onDismissToast = eventsViewModel::consumeToast,
                onEventClick = { event -> onOpenEvent(event.id) },
            )
        },
        eventDetailContent = { eventId, onBack ->
            val detailViewModel: EventDetailViewModel =
                viewModel(
                    factory =
                        EventDetailViewModel.factory(
                            eventId = eventId,
                            eventsApi = container.eventsApi,
                            dispatchers = container.dispatchers,
                        ),
                )
            val detailState by detailViewModel.uiState.collectAsStateWithLifecycle()
            var activeRegistration by remember { mutableStateOf<EventDetail?>(null) }
            LaunchedEffect(detailViewModel) {
                detailViewModel.load()
            }
            LaunchedEffect(detailViewModel, state.isOffline) {
                if (!state.isOffline) {
                    detailViewModel.onConnectionRestored()
                }
            }
            EventDetailScreen(
                state = detailState,
                source = EventDetailSource.Events,
                onBack = onBack,
                onRetry = { detailViewModel.load(forceReload = true) },
                onShare = { event -> shareEvent(context, event) },
                onOpenLocation = { location ->
                    openEventLocation(context, location) {
                        detailViewModel.showToast(EventDetailToast.NoMapsApp)
                    }
                },
                onRegister = {
                    val detail = detailState.loadState.valueOrNull ?: return@EventDetailScreen
                    container.coordinator.requireAccount(trip = detail.toGateTripContext()) {
                        activeRegistration = detail
                    }
                },
                onOpenTrip = { detailViewModel.showToast(EventDetailToast.OpenTripComingSoon) },
                onDismissToast = detailViewModel::consumeToast,
            )

            val regDetail = activeRegistration
            if (regDetail != null) {
                val regViewModel: RegistrationViewModel =
                    viewModel(
                        key = "reg_${regDetail.event.id}",
                        factory =
                            RegistrationViewModel.factory(
                                detail = regDetail,
                                eventsApi = container.eventsApi,
                                dispatchers = container.dispatchers,
                                initialOffline = state.isOffline,
                            ),
                    )
                val regState by regViewModel.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(state.isOffline) { regViewModel.setOffline(state.isOffline) }

                val payViewModel =
                    regState.result?.let { result ->
                        viewModel<PayTripViewModel>(
                            key = "pay_${result.id}",
                            factory =
                                PayTripViewModel.factory(
                                    detail = regDetail,
                                    registration = result,
                                    eventsApi = container.eventsApi,
                                    dispatchers = container.dispatchers,
                                    initialOffline = state.isOffline,
                                ),
                        )
                    }
                val payState = payViewModel?.uiState?.collectAsStateWithLifecycle()?.value
                LaunchedEffect(payViewModel, state.isOffline) {
                    payViewModel?.setOffline(state.isOffline)
                }

                RegistrationSheet(
                    state = regState,
                    payState = payState,
                    onAction = regViewModel::onAction,
                    onPayMarkSent = { payViewModel?.markSent() },
                    onPayShowAgain = { payViewModel?.showHowToPayAgain() },
                    onPayRevealGCash = { payViewModel?.revealGCash() },
                    onPayCopied = { payViewModel?.onCopied() },
                    onPayDismissToast = { payViewModel?.consumeToast() },
                    onClose = { registered ->
                        activeRegistration = null
                        if (registered) {
                            detailViewModel.load(forceReload = true)
                        }
                    },
                )
            }
        },
    )
}

private fun shareEvent(
    context: Context,
    event: Event,
) {
    val shareText = "${event.title}, ${event.dateRangeLabel}"
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    runCatching { context.startActivity(Intent.createChooser(intent, event.title)) }
}

private fun openEventLocation(
    context: Context,
    location: EventLocation,
    onNoMapsApp: () -> Unit,
) {
    val intent = Intent(Intent.ACTION_VIEW, location.geoUri.toUri())
    runCatching { context.startActivity(intent) }.onFailure { onNoMapsApp() }
}
