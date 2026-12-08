package com.crossdrivemissions.crossdrive.features.trips

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDDateStamp
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripLead
import com.crossdrivemissions.crossdrive.models.MyTripMeetup
import com.crossdrivemissions.crossdrive.models.MyTripToDo
import com.crossdrivemissions.crossdrive.models.ScheduleItem
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val CHEVRON_DOWN_DEGREES = 90f
private const val TOAST_AUTO_DISMISS_MS = 4_000L
private const val TICKET_DASH_PX = 10f
private const val DISABLED_ALPHA = 0.5f

private val MANILA_ZONE: ZoneId = ZoneId.of("Asia/Manila")
private val TIME_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(MANILA_ZONE)
private val LONG_DAY_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH).withZone(MANILA_ZONE)
private val MONTH_DAY_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH).withZone(MANILA_ZONE)

/**
 * Joined trip hub: status, countdown, to-do banner, Meet at ticket, Up next, Packing + reminder
 * (matches iOS MyTripView.swift).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyTripScreen(
    state: MyTripUiState,
    now: Instant,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onSelectTab: (MyTripTab) -> Unit,
    onOpenToDos: () -> Unit,
    onDismissToDos: () -> Unit,
    onPayFee: (MyTrip) -> Unit,
    onOpenDirections: (MyTripMeetup) -> Unit,
    onCallLead: (MyTripLead) -> Unit,
    onOpenSchedule: (String) -> Unit,
    onTogglePacking: (String) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onDismissToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trip = state.loadState.valueOrNull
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = trip?.event?.name.orEmpty(),
                        style = CrossdriveTheme.typography.headline,
                        color = CrossdriveTheme.colors.labelPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    Surface(
                        onClick = onBack,
                        color = CrossdriveTheme.colors.background,
                        modifier = Modifier.defaultMinSize(
                            minWidth = CrossdriveTheme.sizes.minTouchTarget,
                            minHeight = CrossdriveTheme.sizes.minTouchTarget,
                        ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CDIconView(
                                icon = CDIcon.ChevronLeft,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = CrossdriveTheme.colors.labelPrimary,
                                modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                            )
                        }
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = CrossdriveTheme.colors.background,
                    ),
            )
        },
        containerColor = CrossdriveTheme.colors.background,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            when (val loadState = state.loadState) {
                LoadState.Loading -> {
                    val blockColor = CrossdriveTheme.colors.surfacePressed
                    val loadingLabel = stringResource(R.string.cd_loading_skeleton)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(CrossdriveTheme.spacing.screenMargin)
                                .cdShimmer()
                                .semantics { contentDescription = loadingLabel },
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                                    .height(CrossdriveTheme.spacing.xl)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                                    .background(blockColor),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(CrossdriveTheme.sizes.minTouchTarget)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.button))
                                    .background(blockColor),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(CrossdriveTheme.sizes.homeSkeletonTripHeight)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                                    .background(blockColor),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(CrossdriveTheme.sizes.skeletonLineHeight)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                                    .background(blockColor),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                                    .height(CrossdriveTheme.spacing.lg)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                                    .background(blockColor),
                        )
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(CrossdriveTheme.sizes.iconBadgeSize)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                                    .background(blockColor),
                        )
                    }
                }
                LoadState.Offline ->
                    CDStatePanel(
                        state =
                            DataStateUi.Offline(
                                title = stringResource(R.string.state_offline_title),
                                body = stringResource(R.string.state_offline_body),
                                retryLabel = stringResource(R.string.state_error_retry),
                                onRetry = onRetry,
                            ),
                    )
                is LoadState.Failed ->
                    CDStatePanel(
                        state =
                            DataStateUi.Error(
                                title = stringResource(R.string.my_trip_error_title),
                                body = stringResource(R.string.events_error_body),
                                retryLabel = stringResource(R.string.state_error_retry),
                                onRetry = onRetry,
                            ),
                    )
                is LoadState.Loaded ->
                    MyTripLoadedContent(
                        trip = loadState.value,
                        state = state,
                        now = now,
                        onRefresh = onRefresh,
                        onSelectTab = onSelectTab,
                        onOpenToDos = onOpenToDos,
                        onOpenDirections = onOpenDirections,
                        onCallLead = onCallLead,
                        onOpenSchedule = onOpenSchedule,
                        onTogglePacking = onTogglePacking,
                        onToggleReminder = onToggleReminder,
                        onOpenNotificationSettings = onOpenNotificationSettings,
                    )
            }

            MyTripToastOverlay(
                visible = state.toast != null,
                toast = displayedToast,
                onDismiss = onDismissToast,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(CrossdriveTheme.spacing.screenMargin),
            )
        }
    }

    if (state.isShowingToDos && trip != null) {
        MyTripToDoSheet(
            trip = trip,
            onDismiss = onDismissToDos,
            onPay = {
                onDismissToDos()
                onPayFee(trip)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MyTripLoadedContent(
    trip: MyTrip,
    state: MyTripUiState,
    now: Instant,
    onRefresh: () -> Unit,
    onSelectTab: (MyTripTab) -> Unit,
    onOpenToDos: () -> Unit,
    onOpenDirections: (MyTripMeetup) -> Unit,
    onCallLead: (MyTripLead) -> Unit,
    onOpenSchedule: (String) -> Unit,
    onTogglePacking: (String) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        top = CrossdriveTheme.spacing.xs,
                        bottom = CrossdriveTheme.spacing.sectionGap,
                    ),
        ) {
            if (!state.isOnline) {
                Text(
                    text = stringResource(R.string.my_trip_offline_note),
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.surface,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(
                                CrossdriveTheme.colors.labelPrimary,
                                RoundedCornerShape(CrossdriveTheme.radius.button),
                            ).padding(CrossdriveTheme.spacing.sm),
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tagHorizontal),
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            ) {
                MyTripStatusTag(status = trip.status)
                val daysUntil = trip.daysUntilStart(now)
                val countdown =
                    when {
                        daysUntil < 0L -> null
                        daysUntil == 0L -> stringResource(R.string.my_trip_countdown_today)
                        daysUntil == 1L -> stringResource(R.string.my_trip_countdown_tomorrow)
                        else -> stringResource(R.string.my_trip_countdown_days, daysUntil.toInt())
                    }
                countdown?.let { label ->
                    Text(
                        text = label,
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.labelSecondary,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }
            if (trip.toDos.isNotEmpty()) {
                MyTripToDoBanner(toDos = trip.toDos, onClick = onOpenToDos)
            }
            MyTripTabPicker(selectedTab = state.selectedTab, onSelectTab = onSelectTab)
            when (state.selectedTab) {
                MyTripTab.Trip -> {
                    trip.meetup?.let { meetup ->
                        MyTripMeetCard(
                            meetup = meetup,
                            lead = trip.lead,
                            onDirections = { onOpenDirections(meetup) },
                            onCallLead = { trip.lead?.let(onCallLead) },
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                    ) {
                        CDIconView(
                            icon = CDIcon.Download,
                            contentDescription = null,
                            tint = CrossdriveTheme.colors.labelSecondary,
                            modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                        )
                        Text(
                            text = stringResource(R.string.my_trip_saved_offline),
                            style = CrossdriveTheme.typography.footnote,
                            color = CrossdriveTheme.colors.labelSecondary,
                        )
                    }
                    MyTripUpNextSection(
                        upNext = state.upNext(now),
                        onOpenSchedule = { onOpenSchedule(trip.id) },
                    )
                }
                MyTripTab.Packing ->
                    MyTripPackingTab(
                        trip = trip,
                        isOnline = state.isOnline,
                        reminderNeedsSettings = state.reminderNeedsSettings,
                        onTogglePacking = onTogglePacking,
                        onToggleReminder = onToggleReminder,
                        onOpenNotificationSettings = onOpenNotificationSettings,
                    )
            }
        }
    }
}

@Composable
private fun MyTripToDoBanner(
    toDos: List<MyTripToDo>,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(CrossdriveTheme.radius.button)
    val title =
        if (toDos.size == 1) {
            stringResource(R.string.my_trip_todo_one)
        } else {
            stringResource(R.string.my_trip_todo_many, toDos.size)
        }
    val parts =
        toDos.map { toDo ->
            when (toDo) {
                is MyTripToDo.Fee -> stringResource(R.string.my_trip_todo_short_fee)
                is MyTripToDo.Permit -> stringResource(R.string.my_trip_todo_short_permit)
                MyTripToDo.Waiver -> stringResource(R.string.my_trip_todo_short_waiver)
            }
        }
    val detail =
        when (parts.size) {
            0 -> ""
            1 -> parts[0]
            2 -> "${parts[0]} and ${parts[1]}"
            else -> parts.dropLast(1).joinToString(", ") + ", and " + parts.last()
        }.replaceFirstChar { it.uppercase(Locale.getDefault()) }
    Surface(
        onClick = onClick,
        shape = shape,
        color = CrossdriveTheme.extras.harvestSoft,
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                .semantics(mergeDescendants = true) {},
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier =
                Modifier.padding(
                    start = CrossdriveTheme.spacing.cardTopPadding,
                    end = CrossdriveTheme.spacing.sm,
                    top = CrossdriveTheme.spacing.xs,
                    bottom = CrossdriveTheme.spacing.xs,
                ),
        ) {
            if (LocalDensity.current.fontScale < ACCESSIBILITY_FONT_SCALE) {
                CDIconView(
                    icon = CDIcon.Document,
                    contentDescription = null,
                    tint = CrossdriveTheme.extras.onHarvestSoft,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = CrossdriveTheme.typography.footnoteEmphasized,
                    color = CrossdriveTheme.extras.onHarvestSoft,
                )
                Text(
                    text = detail,
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.extras.onHarvestSoft,
                )
            }
            CDIconView(
                icon = CDIcon.ChevronRight,
                contentDescription = null,
                tint = CrossdriveTheme.extras.onHarvestSoft,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
            )
        }
    }
}

@Composable
private fun MyTripTabPicker(
    selectedTab: MyTripTab,
    onSelectTab: (MyTripTab) -> Unit,
) {
    val useMenu = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    if (useMenu) {
        var expanded by remember { mutableStateOf(false) }
        val pickerLabel = stringResource(R.string.my_trip_tabs_label)
        val currentTitle =
            when (selectedTab) {
                MyTripTab.Trip -> stringResource(R.string.my_trip_tab_trip)
                MyTripTab.Packing -> stringResource(R.string.my_trip_tab_packing)
            }
        Box {
            Surface(
                onClick = { expanded = true },
                shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
                color = CrossdriveTheme.colors.surfacePressed,
                modifier =
                    Modifier
                        .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "$pickerLabel, $currentTitle"
                        },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                    modifier =
                        Modifier.padding(
                            horizontal = CrossdriveTheme.spacing.chipHorizontal,
                            vertical = CrossdriveTheme.spacing.sm,
                        ),
                ) {
                    Text(
                        text = currentTitle,
                        style = CrossdriveTheme.typography.bodyEmphasized,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                    CDIconView(
                        icon = CDIcon.ChevronRight,
                        contentDescription = null,
                        tint = CrossdriveTheme.colors.labelPrimary,
                        modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta).rotate(CHEVRON_DOWN_DEGREES),
                    )
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                MyTripTab.entries.forEach { tab ->
                    val title =
                        when (tab) {
                            MyTripTab.Trip -> stringResource(R.string.my_trip_tab_trip)
                            MyTripTab.Packing -> stringResource(R.string.my_trip_tab_packing)
                        }
                    DropdownMenuItem(
                        text = { Text(text = title, style = CrossdriveTheme.typography.body) },
                        onClick = {
                            expanded = false
                            onSelectTab(tab)
                        },
                    )
                }
            }
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(
                        color = CrossdriveTheme.colors.surfacePressed,
                        shape = RoundedCornerShape(CrossdriveTheme.radius.control),
                    ).padding(CrossdriveTheme.spacing.xxs),
        ) {
            MyTripTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(CrossdriveTheme.radius.control),
                    color = if (isSelected) CrossdriveTheme.colors.surface else CrossdriveTheme.colors.surfacePressed,
                    modifier =
                        Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                            .semantics { selected = isSelected },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = CrossdriveTheme.spacing.xs),
                    ) {
                        Text(
                            text =
                                when (tab) {
                                    MyTripTab.Trip -> stringResource(R.string.my_trip_tab_trip)
                                    MyTripTab.Packing -> stringResource(R.string.my_trip_tab_packing)
                                },
                            style =
                                if (isSelected) {
                                    CrossdriveTheme.typography.footnoteEmphasized
                                } else {
                                    CrossdriveTheme.typography.subheadline
                                },
                            color =
                                if (isSelected) {
                                    CrossdriveTheme.colors.labelPrimary
                                } else {
                                    CrossdriveTheme.colors.labelSecondary
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyTripMeetCard(
    meetup: MyTripMeetup,
    lead: MyTripLead?,
    onDirections: () -> Unit,
    onCallLead: () -> Unit,
) {
    val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val backgroundColor = CrossdriveTheme.colors.background
    val dividerColor = CrossdriveTheme.extras.pineDivider
    val hasPhone = !lead?.phone.isNullOrBlank()
    val hasCoords = meetup.latitude != null && meetup.longitude != null
    val stackButtons = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(CrossdriveTheme.extras.pineGround, cardShape)
                .padding(
                    start = CrossdriveTheme.spacing.lg,
                    end = CrossdriveTheme.spacing.lg,
                    top = CrossdriveTheme.spacing.lg,
                    bottom = CrossdriveTheme.spacing.bandPaddingVertical,
                ),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
            modifier = Modifier.semantics(mergeDescendants = true) {},
        ) {
            Text(
                text = stringResource(R.string.my_trip_meet_at),
                style = CrossdriveTheme.typography.footnote,
                color = CrossdriveTheme.extras.onPineMuted,
            )
            Text(
                text = meetup.point,
                style = CrossdriveTheme.typography.title2,
                color = CrossdriveTheme.extras.onPine,
            )
            Text(
                text = TIME_FMT.format(meetup.startsAt),
                style = CrossdriveTheme.typography.largeTitle,
                color = CrossdriveTheme.extras.onPine,
                maxLines = 1,
            )
            CDDateStamp(
                text = LONG_DAY_FMT.format(meetup.startsAt),
                modifier = Modifier.padding(top = CrossdriveTheme.spacing.tight),
            )
        }

        val borderWidth = CrossdriveTheme.spacing.borderEmphasis
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = CrossdriveTheme.spacing.md),
        ) {
            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.spacing.md),
            ) {
                val y = size.height / 2f
                drawLine(
                    color = dividerColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = borderWidth.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(TICKET_DASH_PX, TICKET_DASH_PX)),
                )
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(CrossdriveTheme.spacing.md)
                            .background(backgroundColor, CircleShape),
                )
                Box(
                    modifier =
                        Modifier
                            .size(CrossdriveTheme.spacing.md)
                            .background(backgroundColor, CircleShape),
                )
            }
        }

        if (hasCoords || (lead != null && hasPhone)) {
            val directionsLabel = stringResource(R.string.my_trip_directions)
            val callLabel = lead?.let { stringResource(R.string.my_trip_call_lead, it.name) }
            val actions =
                buildList {
                    if (hasCoords) add(directionsLabel to onDirections)
                    if (callLabel != null && hasPhone) add(callLabel to onCallLead)
                }
            if (stackButtons) {
                Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap)) {
                    actions.forEach { (label, action) ->
                        Surface(
                            onClick = action,
                            shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                            color = CrossdriveTheme.extras.pineGround,
                            border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.extras.pineLine),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.sm),
                            ) {
                                Text(
                                    text = label,
                                    style = CrossdriveTheme.typography.footnoteEmphasized,
                                    color = CrossdriveTheme.extras.onPine,
                                )
                            }
                        }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap)) {
                    actions.forEach { (label, action) ->
                        Surface(
                            onClick = action,
                            shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                            color = CrossdriveTheme.extras.pineGround,
                            border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.extras.pineLine),
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.sm),
                            ) {
                                Text(
                                    text = label,
                                    style = CrossdriveTheme.typography.footnoteEmphasized,
                                    color = CrossdriveTheme.extras.onPine,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyTripUpNextSection(
    upNext: ScheduleItem?,
    onOpenSchedule: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
        modifier = Modifier.padding(top = CrossdriveTheme.spacing.xxs),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.my_trip_up_next),
                style = CrossdriveTheme.typography.title3,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier =
                    Modifier
                        .align(Alignment.CenterVertically)
                        .semantics { heading() },
            )
            TextButton(
                onClick = onOpenSchedule,
                modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.my_trip_see_schedule),
                    style = CrossdriveTheme.typography.footnoteEmphasized,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
        upNext?.let { item ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.semantics(mergeDescendants = true) {},
            ) {
                Box(
                    modifier =
                        Modifier
                            .padding(top = CrossdriveTheme.spacing.xxs)
                            .size(CrossdriveTheme.sizes.iconMeta)
                            .border(
                                width = CrossdriveTheme.spacing.ruleThickness,
                                color = CrossdriveTheme.colors.accent,
                                shape = CircleShape,
                            ),
                )
                Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny)) {
                    Text(
                        text = TIME_FMT.format(item.startsAt),
                        style = CrossdriveTheme.typography.bodyEmphasized,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                    Text(
                        text = item.title,
                        style = CrossdriveTheme.typography.body,
                        color = CrossdriveTheme.colors.labelSecondary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyTripPackingTab(
    trip: MyTrip,
    isOnline: Boolean,
    reminderNeedsSettings: Boolean,
    onTogglePacking: (String) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md)) {
        if (trip.bring.isNotEmpty()) {
            val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
            Surface(
                shape = cardShape,
                color = CrossdriveTheme.colors.surface,
                border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier =
                        Modifier.padding(
                            start = CrossdriveTheme.spacing.md,
                            end = CrossdriveTheme.spacing.md,
                            top = CrossdriveTheme.spacing.md,
                            bottom = CrossdriveTheme.spacing.xxs,
                        ),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.my_trip_packing_title),
                            style = CrossdriveTheme.typography.title3,
                            color = CrossdriveTheme.colors.labelPrimary,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text =
                                stringResource(
                                    R.string.my_trip_packing_count,
                                    trip.packedCount,
                                    trip.bring.size,
                                ),
                            style = CrossdriveTheme.typography.subheadline,
                            color = CrossdriveTheme.colors.labelSecondary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = {
                            if (trip.bring.isEmpty()) 0f else trip.packedCount.toFloat() / trip.bring.size
                        },
                        color = CrossdriveTheme.colors.accent,
                        trackColor = CrossdriveTheme.colors.surfacePressed,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(top = CrossdriveTheme.spacing.gridGap, bottom = CrossdriveTheme.spacing.xs)
                                .height(CrossdriveTheme.spacing.progressBarHeight)
                                .clip(RoundedCornerShape(CrossdriveTheme.radius.pill)),
                    )
                    if (!isOnline) {
                        Text(
                            text = stringResource(R.string.my_trip_packing_connect),
                            style = CrossdriveTheme.typography.footnote,
                            color = CrossdriveTheme.colors.labelSecondary,
                            modifier = Modifier.padding(bottom = CrossdriveTheme.spacing.xs),
                        )
                    }
                    trip.bring.forEach { item ->
                        val isPacked = item.id in trip.packed
                        val packedStateLabel =
                            stringResource(
                                if (isPacked) {
                                    R.string.my_trip_packing_a11y_packed
                                } else {
                                    R.string.my_trip_packing_a11y_not_packed
                                },
                            )
                        val boxShape = RoundedCornerShape(CrossdriveTheme.radius.control)
                        val borderColor =
                            if (isPacked) {
                                CrossdriveTheme.colors.accent
                            } else {
                                CrossdriveTheme.colors.labelTertiary
                            }
                        val fillColor =
                            if (isPacked) {
                                CrossdriveTheme.colors.accent
                            } else {
                                CrossdriveTheme.colors.surface
                            }
                        HorizontalDivider(color = CrossdriveTheme.colors.surfacePressed)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                                    .clickable(
                                        enabled = isOnline,
                                        role = Role.Checkbox,
                                        onClick = { onTogglePacking(item.id) },
                                    ).semantics(mergeDescendants = true) {
                                        stateDescription = packedStateLabel
                                    }.padding(vertical = CrossdriveTheme.spacing.tight),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier =
                                    Modifier
                                        .size(CrossdriveTheme.sizes.iconTab)
                                        .background(
                                            fillColor.copy(alpha = if (isOnline) 1f else DISABLED_ALPHA),
                                            boxShape,
                                        ).border(CrossdriveTheme.spacing.ruleThickness, borderColor, boxShape),
                            ) {
                                if (isPacked) {
                                    CDIconView(
                                        icon = CDIcon.Check,
                                        contentDescription = null,
                                        tint = CrossdriveTheme.colors.onAccent,
                                        modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                                    )
                                }
                            }
                            Text(
                                text = item.title,
                                style = CrossdriveTheme.typography.body,
                                color = CrossdriveTheme.colors.labelPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
            color = CrossdriveTheme.colors.surface,
            border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.my_trip_reminder_title),
                            style = CrossdriveTheme.typography.bodyEmphasized,
                            color = CrossdriveTheme.colors.labelPrimary,
                        )
                        Text(
                            text = stringResource(R.string.my_trip_reminder_body),
                            style = CrossdriveTheme.typography.footnote,
                            color = CrossdriveTheme.colors.labelSecondary,
                        )
                    }
                    Switch(
                        checked = trip.remindNightBefore,
                        onCheckedChange = onToggleReminder,
                        enabled = isOnline,
                        colors =
                            SwitchDefaults.colors(
                                checkedThumbColor = CrossdriveTheme.colors.onAccent,
                                checkedTrackColor = CrossdriveTheme.colors.accent,
                            ),
                    )
                }
                if (reminderNeedsSettings) {
                    TextButton(
                        onClick = onOpenNotificationSettings,
                        modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.my_trip_reminder_settings),
                            style = CrossdriveTheme.typography.footnoteEmphasized,
                            color = CrossdriveTheme.colors.accent,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyTripToDoSheet(
    trip: MyTrip,
    onDismiss: () -> Unit,
    onPay: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CrossdriveTheme.colors.background,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        bottom = CrossdriveTheme.spacing.xxl,
                    ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.my_trip_todo_sheet_title),
                    style = CrossdriveTheme.typography.title2,
                    color = CrossdriveTheme.colors.labelPrimary,
                    modifier =
                        Modifier
                            .weight(1f)
                            .semantics { heading() },
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.my_trip_todo_done),
                        style = CrossdriveTheme.typography.bodyEmphasized,
                        color = CrossdriveTheme.colors.accent,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
                color = CrossdriveTheme.colors.surface,
                border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    trip.toDos.forEachIndexed { index, toDo ->
                        if (index > 0) {
                            HorizontalDivider(color = CrossdriveTheme.colors.separator)
                        }
                        MyTripToDoRow(toDo = toDo, onPay = onPay)
                    }
                }
            }

            if (trip.waiverSigned) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                ) {
                    CDIconView(
                        icon = CDIcon.Check,
                        contentDescription = null,
                        tint = CrossdriveTheme.colors.success,
                        modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                    )
                    Text(
                        text = stringResource(R.string.my_trip_todo_waiver_signed),
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.success,
                    )
                }
            }
        }
    }
}

@Composable
private fun MyTripToDoRow(
    toDo: MyTripToDo,
    onPay: () -> Unit,
) {
    val (title, detail, icon) =
        when (toDo) {
            is MyTripToDo.Fee -> {
                val due = toDo.payBy?.let { MONTH_DAY_FMT.format(it) }.orEmpty()
                Triple(
                    stringResource(R.string.my_trip_todo_fee_title),
                    if (due.isNotEmpty()) {
                        stringResource(R.string.my_trip_todo_fee_detail_due, toDo.amount.formatted, due)
                    } else {
                        toDo.amount.formatted
                    },
                    CDIcon.Peso,
                )
            }
            is MyTripToDo.Permit ->
                Triple(
                    stringResource(R.string.my_trip_todo_permit_title),
                    stringResource(R.string.my_trip_todo_permit_detail, toDo.name),
                    CDIcon.People,
                )
            MyTripToDo.Waiver ->
                Triple(
                    stringResource(R.string.my_trip_todo_waiver_title),
                    stringResource(R.string.my_trip_todo_waiver_detail),
                    CDIcon.Bible,
                )
        }
    val rowModifier =
        if (toDo is MyTripToDo.Fee) {
            Modifier.clickable(onClick = onPay)
        } else {
            Modifier
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier =
            rowModifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                .padding(horizontal = CrossdriveTheme.spacing.cardTopPadding, vertical = CrossdriveTheme.spacing.sm)
                .semantics(mergeDescendants = true) {},
    ) {
        CDIconView(
            icon = icon,
            contentDescription = null,
            tint = CrossdriveTheme.extras.onHarvestSoft,
            modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = CrossdriveTheme.typography.bodyEmphasized,
                color = CrossdriveTheme.colors.labelPrimary,
            )
            Text(
                text = detail,
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
        if (toDo is MyTripToDo.Fee) {
            CDIconView(
                icon = CDIcon.ChevronRight,
                contentDescription = null,
                tint = CrossdriveTheme.colors.labelTertiary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
            )
        }
    }
}

@Composable
private fun MyTripToastOverlay(
    visible: Boolean,
    toast: MyTripToast?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = CrossdriveTheme.motion
    AnimatedVisibility(
        visible = visible,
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
        modifier = modifier,
    ) {
        toast?.let { activeToast ->
            val message =
                when (activeToast) {
                    MyTripToast.SaveFailed -> stringResource(R.string.my_trip_save_failed)
                    MyTripToast.Offline -> stringResource(R.string.events_toast_offline)
                    MyTripToast.ServerError -> stringResource(R.string.events_toast_server_error)
                    MyTripToast.GenericError -> stringResource(R.string.events_toast_generic_error)
                    MyTripToast.NoMapsApp -> stringResource(R.string.event_detail_toast_no_maps)
                    MyTripToast.NoDialerApp -> stringResource(R.string.my_trip_toast_no_dialer)
                }
            Surface(
                shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier.padding(
                            start = CrossdriveTheme.spacing.md,
                            end = CrossdriveTheme.spacing.xs,
                            top = CrossdriveTheme.spacing.xs,
                            bottom = CrossdriveTheme.spacing.xs,
                        ),
                ) {
                    Text(
                        text = message,
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.background,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.events_toast_dismiss),
                            style = CrossdriveTheme.typography.footnoteEmphasized,
                            color = CrossdriveTheme.colors.background,
                        )
                    }
                }
            }
        }
    }
}
