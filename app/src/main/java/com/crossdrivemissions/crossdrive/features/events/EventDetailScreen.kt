package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventCover
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.EventLocation
import com.crossdrivemissions.crossdrive.models.EventMeetup
import com.crossdrivemissions.crossdrive.models.EventRegistration
import com.crossdrivemissions.crossdrive.models.EventRole
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.RegistrationStatus
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.Instant

private const val ACCESSIBILITY_FONT_SCALE = 1.5f

private enum class DetailVisualState {
    Loading,
    Unavailable,
    Error,
    Offline,
    Loaded,
}

private enum class DetailSectionSlot {
    Going,
    Location,
    Why,
    Covers,
    Roles,
    Bring,
}

private val GUEST_SECTION_ORDER =
    listOf(
        DetailSectionSlot.Location,
        DetailSectionSlot.Why,
        DetailSectionSlot.Covers,
        DetailSectionSlot.Roles,
        DetailSectionSlot.Bring,
    )

private val GOING_SECTION_ORDER =
    listOf(
        DetailSectionSlot.Going,
        DetailSectionSlot.Bring,
        DetailSectionSlot.Location,
        DetailSectionSlot.Covers,
        DetailSectionSlot.Why,
        DetailSectionSlot.Roles,
    )

/**
 * Full trip/camp detail screen matching iOS EventDetailView.swift.
 */
@Composable
fun EventDetailScreen(
    state: EventDetailUiState,
    source: EventDetailSource,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onShare: (Event) -> Unit,
    onOpenLocation: (EventLocation) -> Unit,
    onRegister: (EventDetail) -> Unit,
    onOpenTrip: () -> Unit,
    onDismissToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val isLargeFont = density.fontScale >= ACCESSIBILITY_FONT_SCALE
    val heroHeight =
        if (isLargeFont) {
            CrossdriveTheme.sizes.detailHeroHeightLarge
        } else {
            CrossdriveTheme.sizes.detailHeroHeight
        }
    val thresholdPx = with(density) { (heroHeight - CrossdriveTheme.sizes.topBarBackdropOffset).toPx() }
    val isScrolledPastHero by remember(thresholdPx) { derivedStateOf { scrollState.value > thresholdPx } }
    val loadedDetail = state.loadState.valueOrNull
    val visualState = state.toVisualState()
    var lastLoaded by remember { mutableStateOf<EventDetail?>(null) }
    if (loadedDetail != null) {
        lastLoaded = loadedDetail
    }

    Box(modifier = modifier.fillMaxSize().background(CrossdriveTheme.colors.background)) {
        DetailStateContent(
            visualState = visualState,
            detail = loadedDetail ?: lastLoaded,
            countdownLabel = state.countdownLabel,
            toast = state.toast,
            source = source,
            scrollState = scrollState,
            onBack = onBack,
            onRetry = onRetry,
            onOpenLocation = onOpenLocation,
            onRegister = onRegister,
            onOpenTrip = onOpenTrip,
            onDismissToast = onDismissToast,
            modifier = Modifier.fillMaxSize(),
        )
        EventDetailFloatingTopBar(
            showBackdrop = visualState == DetailVisualState.Loaded && isScrolledPastHero,
            source = source,
            event = loadedDetail?.event,
            onBack = onBack,
            onShare = onShare,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

private fun EventDetailUiState.toVisualState(): DetailVisualState =
    when (loadState) {
        LoadState.Loading -> DetailVisualState.Loading
        LoadState.Offline -> DetailVisualState.Offline
        is LoadState.Failed -> if (isUnavailable) DetailVisualState.Unavailable else DetailVisualState.Error
        is LoadState.Loaded -> DetailVisualState.Loaded
    }

@Composable
private fun DetailStateContent(
    visualState: DetailVisualState,
    detail: EventDetail?,
    countdownLabel: String?,
    toast: EventDetailToast?,
    source: EventDetailSource,
    scrollState: ScrollState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenLocation: (EventLocation) -> Unit,
    onRegister: (EventDetail) -> Unit,
    onOpenTrip: () -> Unit,
    onDismissToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Crossfade(
        targetState = visualState,
        animationSpec = CrossdriveTheme.motion.enterSpec(),
        label = "eventDetailCrossfade",
        modifier = modifier,
    ) { target ->
        when (target) {
            DetailVisualState.Loading -> EventDetailSkeleton()
            DetailVisualState.Unavailable -> {
                val actionTitle =
                    if (source == EventDetailSource.Events) {
                        stringResource(R.string.event_detail_unavailable_see_events)
                    } else {
                        stringResource(R.string.event_detail_unavailable_go_back)
                    }
                CDStatePanel(
                    state =
                        DataStateUi.Empty(
                            title = stringResource(R.string.event_detail_unavailable_title),
                            body = stringResource(R.string.event_detail_unavailable_body),
                            actionLabel = actionTitle,
                            onAction = onBack,
                        ),
                )
            }
            DetailVisualState.Error ->
                CDStatePanel(
                    state =
                        DataStateUi.Error(
                            title = stringResource(R.string.state_error_default_title),
                            body = stringResource(R.string.events_error_body),
                            retryLabel = stringResource(R.string.state_error_retry),
                            onRetry = onRetry,
                        ),
                )
            DetailVisualState.Offline ->
                CDStatePanel(
                    state =
                        DataStateUi.Offline(
                            title = stringResource(R.string.state_offline_title),
                            body = stringResource(R.string.state_offline_body),
                            retryLabel = stringResource(R.string.state_error_retry),
                            onRetry = onRetry,
                        ),
                )
            DetailVisualState.Loaded ->
                detail?.let { currentDetail ->
                    LoadedDetailContent(
                        detail = currentDetail,
                        countdownLabel = countdownLabel,
                        toast = toast,
                        scrollState = scrollState,
                        onOpenLocation = onOpenLocation,
                        onRegister = { onRegister(currentDetail) },
                        onOpenTrip = onOpenTrip,
                        onDismissToast = onDismissToast,
                    )
                }
        }
    }
}

@Composable
private fun LoadedDetailContent(
    detail: EventDetail,
    countdownLabel: String?,
    toast: EventDetailToast?,
    scrollState: ScrollState,
    onOpenLocation: (EventLocation) -> Unit,
    onRegister: () -> Unit,
    onOpenTrip: () -> Unit,
    onDismissToast: () -> Unit,
) {
    val barScrollsInline = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
            ) {
                EventDetailHero(event = detail.event)
                EventDetailBand(stats = detail.bandStats)
                DetailSections(
                    detail = detail,
                    countdownLabel = countdownLabel,
                    onOpenLocation = onOpenLocation,
                    onOpenTrip = onOpenTrip,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = CrossdriveTheme.spacing.screenMargin,
                                end = CrossdriveTheme.spacing.screenMargin,
                                top = CrossdriveTheme.spacing.xxl,
                                bottom = CrossdriveTheme.spacing.detailSectionGap,
                            ),
                )
                if (barScrollsInline) {
                    EventDetailBar(
                        detail = detail,
                        onRegister = onRegister,
                        onOpenTrip = onOpenTrip,
                        pinned = false,
                    )
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
            EventDetailToastOverlay(
                toast = toast,
                onDismissToast = onDismissToast,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .then(if (barScrollsInline) Modifier.navigationBarsPadding() else Modifier)
                        .padding(CrossdriveTheme.spacing.screenMargin),
            )
        }
        if (!barScrollsInline) {
            EventDetailBar(
                detail = detail,
                onRegister = onRegister,
                onOpenTrip = onOpenTrip,
                pinned = true,
            )
        }
    }
}

@Composable
private fun DetailSections(
    detail: EventDetail,
    countdownLabel: String?,
    onOpenLocation: (EventLocation) -> Unit,
    onOpenTrip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coversTitle =
        detail.event.fee?.let { fee ->
            stringResource(R.string.event_detail_covers_title_with_fee, fee.formatted)
        } ?: stringResource(R.string.event_detail_covers_title_default)
    val order = if (detail.isGoing) GOING_SECTION_ORDER else GUEST_SECTION_ORDER

    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.detailSectionGap),
        modifier = modifier,
    ) {
        order.forEach { slot ->
            when (slot) {
                DetailSectionSlot.Going ->
                    EventGoingCard(
                        meetup = detail.meetup,
                        startDayLabel = detail.event.startDayLabel,
                        countdownLabel = countdownLabel,
                        waiverSigned = detail.registration?.waiverSigned ?: false,
                        onOpenTrip = onOpenTrip,
                    )
                DetailSectionSlot.Location -> EventLocationSection(detail.location, onOpenLocation)
                DetailSectionSlot.Why -> EventWhySection(detail.summary, detail.background)
                DetailSectionSlot.Covers ->
                    EventCoversSection(coversTitle, detail.covers, detail.coversFitGrid, detail.notCovered)
                DetailSectionSlot.Roles -> EventRolesSection(detail.roles)
                DetailSectionSlot.Bring -> EventBringSection(detail.bringList)
            }
        }
    }
}

private class EventDetailPreviewProvider : PreviewParameterProvider<EventDetailUiState> {
    override val values: Sequence<EventDetailUiState> =
        sequenceOf(
            EventDetailUiState(loadState = LoadState.Loaded(previewDetail())),
            EventDetailUiState(
                loadState =
                    LoadState.Loaded(
                        previewDetail(
                            registration =
                                EventRegistration(
                                    status = RegistrationStatus.Going,
                                    waiverSigned = false,
                                    isPaid = false,
                                ),
                            meetup = EventMeetup("Magallanes port", "5:30 AM"),
                        ),
                    ),
                countdownLabel = "Starts in 16 days",
            ),
            EventDetailUiState(loadState = LoadState.Loaded(previewDetail(isFull = true))),
            EventDetailUiState(loadState = LoadState.Loading),
            EventDetailUiState(loadState = LoadState.Failed("404"), isUnavailable = true),
            EventDetailUiState(loadState = LoadState.Failed("500")),
            EventDetailUiState(loadState = LoadState.Offline),
        )
}

@Preview(name = "EventDetailScreen States Light")
@Composable
private fun EventDetailScreenStatesPreview(
    @PreviewParameter(EventDetailPreviewProvider::class) state: EventDetailUiState,
) {
    CrossdriveTheme(darkTheme = false) {
        EventDetailScreen(
            state = state,
            source = EventDetailSource.Events,
            onBack = {},
            onRetry = {},
            onShare = {},
            onOpenLocation = {},
            onRegister = {},
            onOpenTrip = {},
            onDismissToast = {},
        )
    }
}

@Preview(name = "EventDetailScreen Dark Large", fontScale = 2.0f)
@Composable
private fun EventDetailScreenDarkLargePreview() {
    CrossdriveTheme(darkTheme = true) {
        EventDetailScreen(
            state = EventDetailUiState(loadState = LoadState.Loaded(previewDetail())),
            source = EventDetailSource.Events,
            onBack = {},
            onRetry = {},
            onShare = {},
            onOpenLocation = {},
            onRegister = {},
            onOpenTrip = {},
            onDismissToast = {},
        )
    }
}

private fun previewDetail(
    isFull: Boolean = false,
    registration: EventRegistration? = null,
    meetup: EventMeetup? = null,
): EventDetail =
    EventDetail(
        event =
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
                registeredCount = if (isFull) 34 else 22,
                isClosed = false,
                isFull = isFull,
            ),
        summary = "Many families here have not heard the good news about Jesus yet.",
        background = "Most families fish for a living, and we visit yearly since 2023.",
        photoUrls = emptyList(),
        roles =
            listOf(
                EventRole("kids", "Kids' camp", "Songs, stories and games", "kids", 3),
                EventRole("cooking", "Cooking", "Cook and eat with the families", "cooking", 4),
            ),
        peopleCount = 1200,
        location = EventLocation("Bagatao Island", "Magallanes, Sorsogon", 12.8075, 123.8761),
        covers =
            listOf(
                EventCover("boat", "Boat", "boat"),
                EventCover("meals", "Meals", "meals"),
                EventCover("stay", "Stay", "stay"),
            ),
        notCovered = "fare to Magallanes and snacks",
        bringList = listOf("Bible and notebook", "Water bottle", "Light rain jacket"),
        registration = registration,
        meetup = meetup,
        waiver = null,
        pay = null,
    )
