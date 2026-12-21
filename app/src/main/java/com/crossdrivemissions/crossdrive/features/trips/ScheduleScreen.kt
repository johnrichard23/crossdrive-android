package com.crossdrivemissions.crossdrive.features.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDDateStamp
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDOfflineBanner
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.trips.MyTripsRepository
import com.crossdrivemissions.crossdrive.features.main.ActivityDetailRoute
import com.crossdrivemissions.crossdrive.features.main.MyTripRoute
import com.crossdrivemissions.crossdrive.features.main.ScheduleRoute
import com.crossdrivemissions.crossdrive.features.profile.ProfileSubscreenTopBar
import com.crossdrivemissions.crossdrive.models.ScheduleDay
import com.crossdrivemissions.crossdrive.models.ScheduleItem
import com.crossdrivemissions.crossdrive.models.SchedulePhase
import com.crossdrivemissions.crossdrive.models.ScheduleTimeline
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val SCHEDULE_LARGE_FONT_SCALE = 1.5f
private const val MINUTE_TICK_MS = 60_000L
private const val ON_SELECTED_SUBTITLE_ALPHA = 0.8f
private const val SKELETON_DAY_COUNT = 3
private const val SKELETON_ROW_COUNT = 4
private const val SKELETON_TITLE_FRACTION = 0.55f
private const val SKELETON_PLACE_FRACTION = 0.35f

private val SCHEDULE_WEEKDAY_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
private val SCHEDULE_DAY_OF_MONTH_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d", Locale.ENGLISH)
private val SCHEDULE_LONG_DAY_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)
private val SCHEDULE_CLOCK_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("h:mm", Locale.ENGLISH).withZone(ScheduleTimeline.MANILA_ZONE)
private val SCHEDULE_PERIOD_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("a", Locale.ENGLISH).withZone(ScheduleTimeline.MANILA_ZONE)
internal val SCHEDULE_TIME_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(ScheduleTimeline.MANILA_ZONE)

/**
 * Joined trip schedule: day tabs, offline/saved line, and activities with Now/Next/Moved badges
 * (matches iOS ScheduleView.swift and ScheduleRow.swift).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    state: ScheduleUiState,
    isOffline: Boolean,
    now: Instant,
    onBack: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onOpenActivity: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismissToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.toastMessage) {
        val message = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissToast()
    }

    Scaffold(
        topBar = {
            ProfileSubscreenTopBar(
                title = stringResource(R.string.schedule_title),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = CrossdriveTheme.colors.background,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            when (state.content) {
                ScheduleContent.Loading -> ScheduleSkeleton()
                ScheduleContent.Ready ->
                    state.timeline?.let { timeline ->
                        ScheduleReadyBody(
                            state = state,
                            timeline = timeline,
                            isOffline = isOffline,
                            now = now,
                            onSelectDay = onSelectDay,
                            onOpenActivity = onOpenActivity,
                            onRefresh = onRefresh,
                        )
                    }
                ScheduleContent.NotConfirmed ->
                    ScheduleNotice(
                        icon = CDIcon.Document,
                        title = stringResource(R.string.schedule_not_confirmed_title),
                        body =
                            stringResource(
                                if (state.isWaitlisted) {
                                    R.string.schedule_not_confirmed_waitlisted
                                } else {
                                    R.string.schedule_not_confirmed_pending
                                },
                            ),
                        onBack = onBack,
                    )
                ScheduleContent.NotPublished ->
                    ScheduleNotice(
                        icon = CDIcon.Calendar,
                        title = stringResource(R.string.schedule_not_published_title),
                        body = stringResource(R.string.schedule_not_published_body),
                        onBack = onBack,
                    )
                is ScheduleContent.Failed ->
                    CDStatePanel(
                        state =
                            DataStateUi.Error(
                                title = stringResource(R.string.schedule_error_title),
                                body = stringResource(R.string.schedule_error_body),
                                retryLabel = stringResource(R.string.state_error_retry),
                                onRetry = onRefresh,
                            ),
                    )
                ScheduleContent.Offline ->
                    CDStatePanel(
                        state =
                            DataStateUi.Offline(
                                title = stringResource(R.string.state_offline_title),
                                body = stringResource(R.string.state_offline_body),
                                retryLabel = stringResource(R.string.state_error_retry),
                                onRetry = onRefresh,
                            ),
                    )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleReadyBody(
    state: ScheduleUiState,
    timeline: ScheduleTimeline,
    isOffline: Boolean,
    now: Instant,
    onSelectDay: (LocalDate) -> Unit,
    onOpenActivity: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val activeDay = state.effectiveDay(now)
    val items = remember(timeline, activeDay) { timeline.itemsOn(activeDay) }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = CrossdriveTheme.spacing.screenMargin),
        ) {
            if (isOffline) {
                item(key = "offline") {
                    CDOfflineBanner(message = stringResource(R.string.schedule_offline_note))
                }
            }
            item(key = "days") {
                ScheduleDayTabs(
                    days = timeline.days,
                    selectedDay = activeDay,
                    onSelectDay = onSelectDay,
                    modifier = Modifier.padding(top = CrossdriveTheme.spacing.xs),
                )
            }
            if (!isOffline) {
                item(key = "saved") {
                    val savedText =
                        state.updatedAt?.let { updated ->
                            stringResource(R.string.schedule_saved_updated, SCHEDULE_TIME_FMT.format(updated))
                        } ?: stringResource(R.string.schedule_saved_on_phone)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                    ) {
                        CDIconView(
                            icon = CDIcon.Check,
                            contentDescription = null,
                            tint = CrossdriveTheme.colors.labelSecondary,
                            modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                        )
                        Text(
                            text = savedText,
                            style = CrossdriveTheme.typography.footnote,
                            color = CrossdriveTheme.colors.labelSecondary,
                        )
                    }
                }
            }
            items(items, key = { it.id }) { item ->
                ScheduleActivityRow(
                    item = item,
                    phase = timeline.phase(item, now),
                    tag = state.teamTag(item),
                    onClick = { onOpenActivity(item.id) },
                )
            }
            item(key = "bottom_spacer") {
                Box(modifier = Modifier.height(CrossdriveTheme.spacing.groupGap))
            }
        }
    }
}

@Composable
private fun ScheduleDayTabs(
    days: List<ScheduleDay>,
    selectedDay: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val useScroll = days.size > SKELETON_DAY_COUNT || LocalDensity.current.fontScale >= SCHEDULE_LARGE_FONT_SCALE
    val rowModifier =
        if (useScroll) {
            modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        } else {
            modifier.fillMaxWidth()
        }
    Row(
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
        modifier = rowModifier,
    ) {
        days.forEach { day ->
            val isOn = day.date == selectedDay
            val bgColor = if (isOn) CrossdriveTheme.colors.labelPrimary else CrossdriveTheme.colors.surface
            val primaryText = if (isOn) CrossdriveTheme.colors.background else CrossdriveTheme.colors.labelPrimary
            val secondaryText =
                if (isOn) {
                    CrossdriveTheme.colors.background.copy(alpha = ON_SELECTED_SUBTITLE_ALPHA)
                } else {
                    CrossdriveTheme.colors.labelSecondary
                }
            val borderColor = if (isOn) CrossdriveTheme.colors.labelPrimary else CrossdriveTheme.colors.separator
            val a11yLabel =
                stringResource(R.string.schedule_day_a11y, SCHEDULE_LONG_DAY_FMT.format(day.date), day.number)
            val shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier =
                    (if (useScroll) Modifier else Modifier.weight(1f))
                        .defaultMinSize(minHeight = CrossdriveTheme.sizes.scheduleDayTabMinHeight)
                        .clip(shape)
                        .background(bgColor)
                        .border(CrossdriveTheme.spacing.hairline, borderColor, shape)
                        .clickable(role = Role.Tab, onClick = { onSelectDay(day.date) })
                        .padding(
                            horizontal = CrossdriveTheme.spacing.sm,
                            vertical = CrossdriveTheme.spacing.xs,
                        ).semantics(mergeDescendants = true) {
                            contentDescription = a11yLabel
                            selected = isOn
                        },
            ) {
                Text(
                    text = SCHEDULE_WEEKDAY_FMT.format(day.date),
                    style = CrossdriveTheme.typography.footnote,
                    color = secondaryText,
                    maxLines = 1,
                )
                Text(
                    text = SCHEDULE_DAY_OF_MONTH_FMT.format(day.date),
                    style = CrossdriveTheme.typography.title2,
                    color = primaryText,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.schedule_day_number, day.number),
                    style = CrossdriveTheme.typography.caption1,
                    color = secondaryText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ScheduleActivityRow(
    item: ScheduleItem,
    phase: SchedulePhase,
    tag: ScheduleTeamTag,
    onClick: () -> Unit,
) {
    val isLargeFont = LocalDensity.current.fontScale >= SCHEDULE_LARGE_FONT_SCALE
    val isPast = phase == SchedulePhase.Past
    val isNow = phase == SchedulePhase.Now
    val shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard)
    val borderColor =
        when (phase) {
            SchedulePhase.Now -> CrossdriveTheme.colors.accent
            SchedulePhase.Past -> CrossdriveTheme.extras.meterTrack
            SchedulePhase.Next, SchedulePhase.Later -> CrossdriveTheme.colors.separator
        }
    val cardBg = if (isPast) CrossdriveTheme.colors.background else CrossdriveTheme.colors.surface

    val timeBlock: @Composable () -> Unit = {
        if (isLargeFont) {
            Row(horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs)) {
                Text(
                    text = SCHEDULE_CLOCK_FMT.format(item.startsAt),
                    style = CrossdriveTheme.typography.bodyEmphasized,
                    color = if (isPast) CrossdriveTheme.colors.labelSecondary else CrossdriveTheme.colors.labelPrimary,
                )
                Text(
                    text = SCHEDULE_PERIOD_FMT.format(item.startsAt),
                    style = CrossdriveTheme.typography.caption1,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .width(CrossdriveTheme.sizes.scheduleTimeColumnWidth)
                        .padding(top = CrossdriveTheme.spacing.sm),
            ) {
                Text(
                    text = SCHEDULE_CLOCK_FMT.format(item.startsAt),
                    style = CrossdriveTheme.typography.bodyEmphasized,
                    color = if (isPast) CrossdriveTheme.colors.labelSecondary else CrossdriveTheme.colors.labelPrimary,
                )
                Text(
                    text = SCHEDULE_PERIOD_FMT.format(item.startsAt),
                    style = CrossdriveTheme.typography.caption1,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
        }
    }

    val cardBlock: @Composable (Modifier) -> Unit = { mod ->
        Surface(
            color = cardBg,
            shape = shape,
            border =
                BorderStroke(
                    width = if (isNow) CrossdriveTheme.spacing.ruleThickness else CrossdriveTheme.spacing.hairline,
                    color = borderColor,
                ),
            modifier = mod.clip(shape).clickable(role = Role.Button, onClick = onClick),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = CrossdriveTheme.spacing.cardTopPadding,
                            vertical = CrossdriveTheme.spacing.sm,
                        ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = item.title,
                        style =
                            if (isPast) {
                                CrossdriveTheme.typography.body
                            } else {
                                CrossdriveTheme.typography.bodyEmphasized
                            },
                        color =
                            if (isPast) {
                                CrossdriveTheme.colors.labelSecondary
                            } else {
                                CrossdriveTheme.colors.labelPrimary
                            },
                        modifier = Modifier.weight(1f),
                    )
                    SchedulePhaseBadge(phase = phase, movedFrom = item.movedFrom)
                }
                item.place?.let { place ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                    ) {
                        CDIconView(
                            icon = CDIcon.MapPin,
                            contentDescription = null,
                            tint = CrossdriveTheme.colors.labelSecondary,
                            modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                        )
                        Text(
                            text = place,
                            style = CrossdriveTheme.typography.subheadline,
                            color = CrossdriveTheme.colors.labelSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                ScheduleTeamTagPill(tag = tag)
            }
        }
    }

    if (isLargeFont) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        ) {
            timeBlock()
            cardBlock(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        ) {
            timeBlock()
            cardBlock(Modifier.weight(1f))
        }
    }
}

@Composable
private fun SchedulePhaseBadge(
    phase: SchedulePhase,
    movedFrom: Instant?,
) {
    when {
        phase == SchedulePhase.Now ->
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                        .background(CrossdriveTheme.colors.accent)
                        .padding(
                            horizontal = CrossdriveTheme.spacing.xs,
                            vertical = CrossdriveTheme.spacing.stampVertical,
                        ),
            ) {
                Text(
                    text = stringResource(R.string.schedule_badge_now),
                    style = CrossdriveTheme.typography.caption1,
                    color = CrossdriveTheme.colors.onAccent,
                )
            }
        movedFrom != null && phase != SchedulePhase.Past ->
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                        .background(CrossdriveTheme.extras.harvestSoft)
                        .padding(
                            horizontal = CrossdriveTheme.spacing.xs,
                            vertical = CrossdriveTheme.spacing.stampVertical,
                        ),
            ) {
                Text(
                    text = stringResource(R.string.schedule_badge_moved_from, SCHEDULE_CLOCK_FMT.format(movedFrom)),
                    style = CrossdriveTheme.typography.caption1,
                    color = CrossdriveTheme.extras.onHarvestSoft,
                )
            }
        phase == SchedulePhase.Next ->
            CDDateStamp(text = stringResource(R.string.schedule_badge_next))
    }
}

@Composable
internal fun ScheduleTeamTagPill(
    tag: ScheduleTeamTag,
    modifier: Modifier = Modifier,
) {
    val label =
        when {
            tag.teamName == null -> stringResource(R.string.schedule_team_everyone)
            tag.isMine -> stringResource(R.string.schedule_team_mine, tag.teamName)
            else -> tag.teamName
        }
    val bgColor = if (tag.isMine) CrossdriveTheme.extras.brandSoft else CrossdriveTheme.colors.surfacePressed
    val textColor = if (tag.isMine) CrossdriveTheme.extras.onBrandSoft else CrossdriveTheme.colors.labelSecondary

    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                .background(bgColor)
                .padding(
                    horizontal = CrossdriveTheme.spacing.tagHorizontal,
                    vertical = CrossdriveTheme.spacing.stampVertical,
                ),
    ) {
        Text(
            text = label,
            style = CrossdriveTheme.typography.caption1,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScheduleNotice(
    icon: CDIcon,
    title: String,
    body: String,
    onBack: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap, Alignment.CenterVertically),
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CrossdriveTheme.spacing.xl, vertical = CrossdriveTheme.spacing.xl),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(CrossdriveTheme.sizes.scheduleNoticeIconSize)
                    .clip(CircleShape)
                    .background(CrossdriveTheme.extras.brandSoft)
                    .clearAndSetSemantics {},
        ) {
            CDIconView(
                icon = icon,
                contentDescription = null,
                tint = CrossdriveTheme.extras.onBrandSoft,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconTab),
            )
        }
        Text(
            text = title,
            style = CrossdriveTheme.typography.title2,
            color = CrossdriveTheme.colors.labelPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = body,
            style = CrossdriveTheme.typography.body,
            color = CrossdriveTheme.colors.labelSecondary,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(CrossdriveTheme.radius.button),
            border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.accent),
            modifier =
                Modifier
                    .padding(top = CrossdriveTheme.spacing.xs)
                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
        ) {
            Text(
                text = stringResource(R.string.schedule_back_to_trip),
                style = CrossdriveTheme.typography.buttonLabel,
                color = CrossdriveTheme.colors.accent,
            )
        }
    }
}

@Composable
private fun ScheduleSkeleton() {
    val loadingA11y = stringResource(R.string.schedule_loading_a11y)
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(top = CrossdriveTheme.spacing.xs, bottom = CrossdriveTheme.spacing.groupGap)
                .cdShimmer()
                .semantics { contentDescription = loadingA11y },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        ) {
            repeat(SKELETON_DAY_COUNT) {
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(CrossdriveTheme.sizes.scheduleDayTabMinHeight)
                            .clip(RoundedCornerShape(CrossdriveTheme.radius.locationCard))
                            .background(CrossdriveTheme.colors.surfacePressed),
                )
            }
        }
        repeat(SKELETON_ROW_COUNT) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            ) {
                Box(
                    modifier =
                        Modifier
                            .padding(top = CrossdriveTheme.spacing.sm)
                            .width(CrossdriveTheme.sizes.scheduleSkeletonTimeWidth)
                            .height(CrossdriveTheme.sizes.skeletonLineHeight)
                            .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                            .background(CrossdriveTheme.colors.surfacePressed),
                )
                Surface(
                    color = CrossdriveTheme.colors.surface,
                    shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
                    border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                        modifier = Modifier.fillMaxWidth().padding(CrossdriveTheme.spacing.cardTopPadding),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(SKELETON_TITLE_FRACTION)
                                    .height(CrossdriveTheme.sizes.skeletonLineHeight)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                                    .background(CrossdriveTheme.colors.surfacePressed),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(SKELETON_PLACE_FRACTION)
                                    .height(CrossdriveTheme.sizes.skeletonLineHeight)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                                    .background(CrossdriveTheme.colors.surfacePressed),
                        )
                    }
                }
            }
        }
    }
}

fun NavGraphBuilder.myTripDestinations(
    navController: NavHostController,
    myTripContent: @Composable (tripId: String, onOpenSchedule: () -> Unit, onBack: () -> Unit) -> Unit,
    scheduleContent: @Composable (
        tripId: String,
        onOpenActivity: (String) -> Unit,
        onBack: () -> Unit,
    ) -> Unit,
    activityDetailContent: @Composable (tripId: String, itemId: String, onBack: () -> Unit) -> Unit,
) {
    composable<MyTripRoute> { backStackEntry ->
        val route = backStackEntry.toRoute<MyTripRoute>()
        myTripContent(
            route.tripId,
            {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.navigate(ScheduleRoute(route.tripId))
                }
            },
            {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                }
            },
        )
    }
    composable<ScheduleRoute> { backStackEntry ->
        val route = backStackEntry.toRoute<ScheduleRoute>()
        scheduleContent(
            route.tripId,
            { itemId ->
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.navigate(ActivityDetailRoute(route.tripId, itemId))
                }
            },
            {
                if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                    navController.popBackStack()
                }
            },
        )
    }
    composable<ActivityDetailRoute> { backStackEntry ->
        val route = backStackEntry.toRoute<ActivityDetailRoute>()
        activityDetailContent(route.tripId, route.itemId) {
            if (navController.currentBackStackEntry?.id == backStackEntry.id) {
                navController.popBackStack()
            }
        }
    }
}

@Composable
fun ScheduleRouteHost(
    tripId: String,
    resetToken: Int,
    isOffline: Boolean,
    repository: MyTripsRepository,
    dispatchers: DispatcherProvider,
    onBack: () -> Unit,
    onOpenActivity: (String) -> Unit,
) {
    val scheduleViewModel: ScheduleViewModel =
        viewModel(
            key = "schedule_${resetToken}_$tripId",
            factory =
                ScheduleViewModel.factory(
                    tripId = tripId,
                    repository = repository,
                    dispatchers = dispatchers,
                ),
        )
    val state by scheduleViewModel.uiState.collectAsStateWithLifecycle()
    var now by remember { mutableStateOf(Instant.now()) }
    var wasOffline by remember { mutableStateOf(isOffline) }

    LaunchedEffect(scheduleViewModel) {
        scheduleViewModel.load()
    }
    LaunchedEffect(scheduleViewModel, isOffline) {
        if (wasOffline && !isOffline) {
            scheduleViewModel.load()
        }
        wasOffline = isOffline
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(MINUTE_TICK_MS)
            now = Instant.now()
        }
    }

    ScheduleScreen(
        state = state,
        isOffline = isOffline,
        now = now,
        onBack = onBack,
        onSelectDay = scheduleViewModel::selectDay,
        onOpenActivity = onOpenActivity,
        onRefresh = scheduleViewModel::load,
        onDismissToast = scheduleViewModel::consumeToast,
    )
}
