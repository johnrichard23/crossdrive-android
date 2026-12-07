package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import kotlinx.coroutines.delay
import java.time.Instant

private const val TOAST_AUTO_DISMISS_MS = 4_000L

/**
 * Events list tab screen (matches iOS EventsView.swift).
 */
@Composable
fun EventsScreen(
    state: EventsUiState,
    onSelectScope: (EventsScope) -> Unit,
    onSelectKind: (EventKind?) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onDismissToast: () -> Unit,
    onEventClick: (Event) -> Unit,
    modifier: Modifier = Modifier,
    myEventsContent: (@Composable () -> Unit)? = null,
) {
    val motion = CrossdriveTheme.motion
    var displayedToast by remember { mutableStateOf(state.toast) }
    if (state.toast != null) {
        displayedToast = state.toast
    }
    LaunchedEffect(state.toast) {
        if (state.toast != null) {
            delay(TOAST_AUTO_DISMISS_MS)
            onDismissToast()
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(CrossdriveTheme.colors.background),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
            modifier = Modifier.fillMaxSize(),
        ) {
            Text(
                text = stringResource(R.string.events_title),
                style = CrossdriveTheme.typography.largeTitle,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier =
                    Modifier
                        .padding(
                            start = CrossdriveTheme.spacing.screenMargin,
                            end = CrossdriveTheme.spacing.screenMargin,
                            top = CrossdriveTheme.spacing.xs,
                        ).semantics { heading() },
            )
            EventsScopePicker(
                selectedScope = state.scope,
                onSelectScope = onSelectScope,
                modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.screenMargin),
            )
            if (state.scope == EventsScope.Upcoming) {
                EventsFilterChips(selectedKind = state.selectedKind, onSelectKind = onSelectKind)
                EventsUpcomingContent(
                    state = state,
                    onRefresh = onRefresh,
                    onRetry = onRetry,
                    onEventClick = onEventClick,
                    modifier = Modifier.weight(1f),
                )
            } else if (myEventsContent != null) {
                Box(modifier = Modifier.weight(1f)) {
                    myEventsContent()
                }
            } else {
                CDStatePanel(
                    state =
                        DataStateUi.Empty(
                            title = stringResource(R.string.events_mine_placeholder_title),
                            body = stringResource(R.string.events_mine_placeholder_body),
                            actionLabel = stringResource(R.string.events_see_open),
                            onAction = { onSelectScope(EventsScope.Upcoming) },
                        ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        AnimatedVisibility(
            visible = state.toast != null,
            enter =
                fadeIn(animationSpec = motion.enterSpec()) +
                    slideInVertically(
                        animationSpec = motion.enterSpec(),
                        initialOffsetY = { fullHeight -> if (motion.reducedMotion) 0 else fullHeight / 2 },
                    ),
            exit =
                fadeOut(animationSpec = motion.exitSpec()) +
                    slideOutVertically(
                        animationSpec = motion.exitSpec(),
                        targetOffsetY = { fullHeight -> if (motion.reducedMotion) 0 else fullHeight / 2 },
                    ),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(CrossdriveTheme.spacing.screenMargin),
        ) {
            displayedToast?.let { toast ->
                EventsToastBanner(
                    message = toastText(toast),
                    onDismiss = onDismissToast,
                )
            }
        }
    }
}

@Composable
private fun EventsUpcomingContent(
    state: EventsUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onEventClick: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    var lastLoaded by remember { mutableStateOf<List<Event>?>(null) }
    val loadedEvents = (state.loadState as? LoadState.Loaded)?.value
    if (loadedEvents != null) {
        lastLoaded = loadedEvents
    }

    Crossfade(
        targetState = state.loadState::class,
        animationSpec = CrossdriveTheme.motion.enterSpec(),
        label = "eventsLoadCrossfade",
        modifier = modifier.fillMaxSize(),
    ) { stateClass ->
        when (stateClass) {
            LoadState.Loading::class -> EventsSkeleton(modifier = Modifier.fillMaxSize())
            LoadState.Failed::class ->
                CDStatePanel(
                    state =
                        DataStateUi.Error(
                            title = stringResource(R.string.state_error_default_title),
                            body = stringResource(R.string.events_error_body),
                            retryLabel = stringResource(R.string.state_error_retry),
                            onRetry = onRetry,
                        ),
                    modifier = Modifier.fillMaxSize(),
                )
            LoadState.Offline::class ->
                CDStatePanel(
                    state =
                        DataStateUi.Offline(
                            title = stringResource(R.string.state_offline_title),
                            body = stringResource(R.string.state_offline_body),
                            retryLabel = stringResource(R.string.state_error_retry),
                            onRetry = onRetry,
                        ),
                    modifier = Modifier.fillMaxSize(),
                )
            else ->
                EventsLoadedContent(
                    allEvents = loadedEvents ?: lastLoaded.orEmpty(),
                    visibleEvents = state.visibleEvents,
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    onEventClick = onEventClick,
                    modifier = Modifier.fillMaxSize(),
                )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventsLoadedContent(
    allEvents: List<Event>,
    visibleEvents: List<Event>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onEventClick: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        allEvents.isEmpty() ->
            CDStatePanel(
                state =
                    DataStateUi.Empty(
                        title = stringResource(R.string.events_empty_title),
                        body = stringResource(R.string.events_empty_body),
                    ),
                modifier = modifier,
            )
        visibleEvents.isEmpty() ->
            CDStatePanel(
                state =
                    DataStateUi.Empty(
                        title = stringResource(R.string.events_filtered_empty_title),
                        body = stringResource(R.string.events_filtered_empty_body),
                    ),
                modifier = modifier,
            )
        else ->
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = modifier,
            ) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
                    contentPadding =
                        PaddingValues(
                            start = CrossdriveTheme.spacing.screenMargin,
                            end = CrossdriveTheme.spacing.screenMargin,
                            bottom = CrossdriveTheme.spacing.groupGap,
                        ),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(visibleEvents, key = { it.id }) { event ->
                        EventCard(
                            event = event,
                            onClick = { onEventClick(event) },
                        )
                    }
                }
            }
    }
}

@Composable
private fun toastText(toast: EventsToast): String =
    when (toast) {
        EventsToast.Offline -> stringResource(R.string.events_toast_offline)
        EventsToast.ServerError -> stringResource(R.string.events_toast_server_error)
        EventsToast.GenericError -> stringResource(R.string.events_toast_generic_error)
        EventsToast.DetailComingSoon -> stringResource(R.string.events_detail_coming_soon)
    }

@Composable
private fun EventsToastBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.button),
        color = CrossdriveTheme.extras.pineGround,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = CrossdriveTheme.spacing.md,
                        end = CrossdriveTheme.spacing.xs,
                        top = CrossdriveTheme.spacing.xxs,
                        bottom = CrossdriveTheme.spacing.xxs,
                    ),
        ) {
            Text(
                text = message,
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.extras.onPine,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.events_toast_dismiss),
                    style = CrossdriveTheme.typography.footnoteEmphasized,
                    color = CrossdriveTheme.extras.accentOnPine,
                )
            }
        }
    }
}

private class EventsStatePreviewProvider : PreviewParameterProvider<EventsUiState> {
    override val values: Sequence<EventsUiState> =
        sequenceOf(
            EventsUiState(loadState = LoadState.Loaded(previewEvents())),
            EventsUiState(loadState = LoadState.Loading),
            EventsUiState(loadState = LoadState.Loaded(emptyList())),
            EventsUiState(loadState = LoadState.Failed("Error")),
            EventsUiState(loadState = LoadState.Offline),
        )
}

@Preview(name = "EventsScreen States Light")
@Composable
private fun EventsScreenStatesLightPreview(
    @PreviewParameter(EventsStatePreviewProvider::class) state: EventsUiState,
) {
    CrossdriveTheme(darkTheme = false) {
        EventsScreen(
            state = state,
            onSelectScope = {},
            onSelectKind = {},
            onRefresh = {},
            onRetry = {},
            onDismissToast = {},
            onEventClick = {},
        )
    }
}

@Preview(name = "EventsScreen Loaded Dark")
@Composable
private fun EventsScreenLoadedDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        EventsScreen(
            state = EventsUiState(loadState = LoadState.Loaded(previewEvents())),
            onSelectScope = {},
            onSelectKind = {},
            onRefresh = {},
            onRetry = {},
            onDismissToast = {},
            onEventClick = {},
        )
    }
}

@Preview(name = "EventsScreen Large Font", fontScale = 2.0f)
@Composable
private fun EventsScreenLargeFontPreview() {
    CrossdriveTheme(darkTheme = true) {
        EventsScreen(
            state = EventsUiState(loadState = LoadState.Loaded(previewEvents())),
            onSelectScope = {},
            onSelectKind = {},
            onRefresh = {},
            onRetry = {},
            onDismissToast = {},
            onEventClick = {},
        )
    }
}

private fun previewEvents(): List<Event> =
    listOf(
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
        ),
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
        ),
    )
