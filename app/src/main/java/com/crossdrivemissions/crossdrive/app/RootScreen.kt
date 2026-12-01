package com.crossdrivemissions.crossdrive.app

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDLanes
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.features.events.EventDetailScreen
import com.crossdrivemissions.crossdrive.features.events.EventDetailSource
import com.crossdrivemissions.crossdrive.features.events.EventDetailToast
import com.crossdrivemissions.crossdrive.features.events.EventDetailViewModel
import com.crossdrivemissions.crossdrive.features.events.EventsScreen
import com.crossdrivemissions.crossdrive.features.events.EventsViewModel
import com.crossdrivemissions.crossdrive.features.main.MainTabScreen
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventLocation
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
fun RootScreen(
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    val state by container.coordinator.uiState.collectAsStateWithLifecycle()

    CrossdriveTheme {
        Surface(
            color = CrossdriveTheme.colors.background,
            modifier = modifier.fillMaxSize(),
        ) {
            when (state.flow) {
                AppFlow.Launching -> CDStatePanel(state = DataStateUi.Loading)
                AppFlow.Onboarding ->
                    OnboardingFoundationShell(
                        onContinue = container.coordinator::completeOnboarding,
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
    }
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
                onRegister = { detailViewModel.showToast(EventDetailToast.RegisterComingSoon) },
                onOpenTrip = { detailViewModel.showToast(EventDetailToast.OpenTripComingSoon) },
                onDismissToast = detailViewModel::consumeToast,
            )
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

@Composable
internal fun OnboardingFoundationShell(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(CrossdriveTheme.spacing.screenMargin),
    ) {
        Spacer(modifier = Modifier.height(CrossdriveTheme.spacing.xl))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        ) {
            CDLanes()
            Text(
                text = stringResource(R.string.onboarding_placeholder_title),
                style = CrossdriveTheme.typography.title1,
                color = CrossdriveTheme.colors.labelPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.onboarding_placeholder_body),
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
                textAlign = TextAlign.Center,
            )
        }
        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(CrossdriveTheme.radius.button),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = CrossdriveTheme.colors.accent,
                    contentColor = CrossdriveTheme.colors.onAccent,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.primaryButtonHeight),
        ) {
            Text(
                text = stringResource(R.string.onboarding_continue),
                style = CrossdriveTheme.typography.buttonLabel,
            )
        }
    }
}

@Preview(name = "Onboarding Shell Light")
@Composable
private fun OnboardingShellPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            OnboardingFoundationShell(onContinue = {})
        }
    }
}
