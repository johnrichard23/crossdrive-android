package com.crossdrivemissions.crossdrive.features.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDDateStamp
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDMetaRow
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.features.events.EventKindTag
import com.crossdrivemissions.crossdrive.features.events.EventsSkeleton
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripStatus
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MANILA_ZONE: ZoneId = ZoneId.of("Asia/Manila")
private val MONTH_DAY_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH).withZone(MANILA_ZONE)
private val DAY_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d", Locale.ENGLISH).withZone(MANILA_ZONE)
private val SHORT_DAY_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH).withZone(MANILA_ZONE)
private val TIME_FMT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withZone(MANILA_ZONE)

/**
 * Events > My events list (matches iOS MyEventsList.swift).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyEventsList(
    state: MyTripsUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSeeOpenEvents: () -> Unit,
    onSignIn: () -> Unit,
    onTripClick: (MyTrip) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (val loadState = state.loadState) {
        LoadState.Loading -> EventsSkeleton(modifier = modifier)
        LoadState.Offline ->
            CDStatePanel(
                state =
                    DataStateUi.Offline(
                        title = stringResource(R.string.state_offline_title),
                        body = stringResource(R.string.state_offline_body),
                        retryLabel = stringResource(R.string.state_error_retry),
                        onRetry = onRetry,
                    ),
                modifier = modifier,
            )
        is LoadState.Failed ->
            CDStatePanel(
                state =
                    DataStateUi.Error(
                        title = stringResource(R.string.my_events_error_title),
                        body = stringResource(R.string.events_error_body),
                        retryLabel = stringResource(R.string.state_error_retry),
                        onRetry = onRetry,
                    ),
                modifier = modifier,
            )
        is LoadState.Loaded -> {
            val trips = loadState.value
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = modifier.fillMaxSize(),
            ) {
                if (trips.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                    ) {
                        CDStatePanel(
                            state =
                                DataStateUi.Empty(
                                    title = stringResource(R.string.my_events_empty_title),
                                    body = stringResource(R.string.my_events_empty_body),
                                    actionLabel = stringResource(R.string.events_see_open),
                                    onAction = onSeeOpenEvents,
                                ),
                            modifier = Modifier.weight(1f),
                        )
                        if (state.isGuest) {
                            TextButton(
                                onClick = onSignIn,
                                modifier = Modifier.padding(bottom = CrossdriveTheme.spacing.lg),
                            ) {
                                Text(
                                    text = stringResource(R.string.my_events_sign_in),
                                    style = CrossdriveTheme.typography.buttonLabel,
                                    color = CrossdriveTheme.colors.accent,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding =
                            PaddingValues(
                                start = CrossdriveTheme.spacing.screenMargin,
                                end = CrossdriveTheme.spacing.screenMargin,
                                bottom = CrossdriveTheme.spacing.groupGap,
                            ),
                        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(trips, key = { it.id }) { trip ->
                            MyTripCard(trip = trip, onClick = { onTripClick(trip) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyTripCard(
    trip: MyTrip,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
    Surface(
        onClick = onClick,
        shape = cardShape,
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.eventCardImageHeight)
                        .background(CrossdriveTheme.colors.surfacePressed),
            ) {
                val url = trip.event.heroImageUrl
                if (url != null) {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = CrossdriveTheme.spacing.md,
                            end = CrossdriveTheme.spacing.md,
                            top = CrossdriveTheme.spacing.cardTopPadding,
                            bottom = CrossdriveTheme.spacing.md,
                        ),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                ) {
                    EventKindTag(kind = trip.event.kind)
                    MyTripStatusTag(status = trip.status)
                    CDDateStamp(text = tripDateRangeLabel(trip))
                }
                Text(
                    text = trip.event.name,
                    style = CrossdriveTheme.typography.title2,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                val locationLine = tripMeetLine(trip) ?: trip.event.place
                locationLine?.let { line ->
                    CDMetaRow(icon = CDIcon.MapPin, text = line)
                }
                tripFeeLine(trip)?.let { feeLine ->
                    CDMetaRow(icon = CDIcon.Peso, text = feeLine)
                }
            }
        }
    }
}

@Composable
fun MyTripStatusTag(
    status: MyTripStatus,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(CrossdriveTheme.radius.pill)
    when (status) {
        MyTripStatus.Going -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
                modifier =
                    modifier
                        .background(CrossdriveTheme.extras.successSoft, pillShape)
                        .padding(
                            horizontal = CrossdriveTheme.spacing.tagHorizontal,
                            vertical = CrossdriveTheme.spacing.stampVertical,
                        ),
            ) {
                CDIconView(
                    icon = CDIcon.Check,
                    contentDescription = null,
                    tint = CrossdriveTheme.colors.success,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                )
                Text(
                    text =
                        stringResource(
                            if (compact) R.string.my_events_status_going_compact else R.string.my_events_status_going,
                        ),
                    style = CrossdriveTheme.typography.footnoteEmphasized,
                    color = CrossdriveTheme.colors.success,
                )
            }
        }
        MyTripStatus.Pending ->
            StatusPill(
                text =
                    stringResource(
                        if (compact) R.string.my_events_status_pending_compact else R.string.my_events_status_pending,
                    ),
                foreground = CrossdriveTheme.extras.onHarvestSoft,
                fill = CrossdriveTheme.extras.harvestSoft,
                modifier = modifier,
            )
        MyTripStatus.Waitlisted ->
            StatusPill(
                text =
                    stringResource(
                        if (compact) {
                            R.string.my_events_status_waitlisted_compact
                        } else {
                            R.string.my_events_status_waitlisted
                        },
                    ),
                foreground = CrossdriveTheme.colors.labelPrimary,
                fill = CrossdriveTheme.extras.chipFill,
                modifier = modifier,
            )
    }
}

@Composable
private fun StatusPill(
    text: String,
    foreground: Color,
    fill: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = CrossdriveTheme.typography.footnoteEmphasized,
        color = foreground,
        modifier =
            modifier
                .background(fill, RoundedCornerShape(CrossdriveTheme.radius.pill))
                .padding(
                    horizontal = CrossdriveTheme.spacing.tagHorizontal,
                    vertical = CrossdriveTheme.spacing.stampVertical,
                ),
    )
}

@Composable
private fun tripMeetLine(trip: MyTrip): String? {
    val meetup = trip.meetup ?: return null
    return stringResource(
        R.string.my_events_meet_line,
        SHORT_DAY_FMT.format(meetup.startsAt),
        TIME_FMT.format(meetup.startsAt),
        meetup.point,
    )
}

@Composable
private fun tripFeeLine(trip: MyTrip): String? {
    val fee = trip.event.fee
    return when {
        trip.status == MyTripStatus.Waitlisted || fee == null -> null
        trip.paid -> stringResource(R.string.my_events_fee_paid)
        else -> stringResource(R.string.my_events_fee_not_paid, fee.formatted)
    }
}

internal fun tripDateRangeLabel(trip: MyTrip): String {
    val startZoned = trip.event.startsAt.atZone(MANILA_ZONE)
    val endZoned = trip.event.endsAt?.atZone(MANILA_ZONE)
    val start = MONTH_DAY_FMT.format(startZoned)
    val end = endZoned?.let { MONTH_DAY_FMT.format(it) }
    return when {
        endZoned == null || end == start -> start
        startZoned.month == endZoned.month && startZoned.year == endZoned.year ->
            "$start to ${DAY_FMT.format(endZoned)}"
        else -> "$start to $end"
    }
}
