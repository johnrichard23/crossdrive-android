package com.crossdrivemissions.crossdrive.features.trips

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.crossdrivemissions.crossdrive.features.profile.ProfileSubscreenTopBar
import com.crossdrivemissions.crossdrive.models.MyTripLead
import com.crossdrivemissions.crossdrive.models.MyTripTeam
import com.crossdrivemissions.crossdrive.models.ScheduleItem
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.Instant
import java.util.Locale

private const val ACTIVITY_LARGE_FONT_SCALE = 1.5f

/**
 * Single schedule activity detail (matches iOS ScheduleItemView.swift):
 * time range, title, team tag, summary, Where (+ Directions), Bring, Ask (+ Call), After this.
 */
@Composable
fun ActivityDetailScreen(
    item: ScheduleItem?,
    teamTag: ScheduleTeamTag?,
    nextItem: ScheduleItem?,
    isOffline: Boolean,
    onBack: () -> Unit,
    onOpenDirections: (Double, Double, String) -> Unit,
    onCallLead: (MyTripLead) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val loadingA11y = stringResource(R.string.schedule_loading_a11y)
    Scaffold(
        topBar = {
            ProfileSubscreenTopBar(
                title = "",
                onBack = onBack,
            )
        },
        containerColor = CrossdriveTheme.colors.background,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            if (isOffline && item != null) {
                CDOfflineBanner(message = stringResource(R.string.schedule_offline_note))
            }
            when {
                isLoading ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                                .padding(top = CrossdriveTheme.spacing.xs, bottom = CrossdriveTheme.spacing.groupGap)
                                .cdShimmer()
                                .semantics { contentDescription = loadingA11y },
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                                    .height(CrossdriveTheme.sizes.skeletonLineHeight)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.control))
                                    .background(CrossdriveTheme.colors.surfacePressed)
                                    .clearAndSetSemantics {},
                        )
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(CrossdriveTheme.sizes.skeletonHeroHeight)
                                    .clip(RoundedCornerShape(CrossdriveTheme.radius.card))
                                    .background(CrossdriveTheme.colors.surfacePressed)
                                    .clearAndSetSemantics {},
                        )
                    }
                item == null || teamTag == null ->
                    CDStatePanel(
                        state =
                            DataStateUi.Empty(
                                title = stringResource(R.string.activity_unavailable_title),
                                body = stringResource(R.string.activity_unavailable_body),
                                actionLabel = stringResource(R.string.schedule_back_to_trip),
                                onAction = onBack,
                            ),
                    )
                else ->
                    ActivityDetailBody(
                        item = item,
                        teamTag = teamTag,
                        nextItem = nextItem,
                        onOpenDirections = onOpenDirections,
                        onCallLead = onCallLead,
                    )
            }
        }
    }
}

@Composable
private fun ActivityDetailBody(
    item: ScheduleItem,
    teamTag: ScheduleTeamTag,
    nextItem: ScheduleItem?,
    onOpenDirections: (Double, Double, String) -> Unit,
    onCallLead: (MyTripLead) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .padding(top = CrossdriveTheme.spacing.xs, bottom = CrossdriveTheme.spacing.groupGap),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
            modifier = Modifier.semantics(mergeDescendants = true) {},
        ) {
            CDDateStamp(text = formatActivityTimeRange(item))
            Text(
                text = item.title,
                style = CrossdriveTheme.typography.title1,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            ScheduleTeamTagPill(tag = teamTag)
        }

        item.summary?.takeIf { it.isNotBlank() }?.let { summary ->
            Text(
                text = summary,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
                modifier = Modifier.padding(top = CrossdriveTheme.spacing.tiny),
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            item.place?.takeIf { it.isNotBlank() }?.let { place ->
                val lat = item.latitude
                val lng = item.longitude
                val hasCoords = lat != null && lng != null
                ActivityDetailSection(
                    title = stringResource(R.string.activity_section_where),
                    icon = CDIcon.MapPin,
                    value = place,
                    actionLabel = if (hasCoords) stringResource(R.string.activity_directions) else null,
                    onAction = if (lat != null && lng != null) { { onOpenDirections(lat, lng, place) } } else null,
                )
            }
            item.bring?.takeIf { it.isNotBlank() }?.let { bring ->
                ActivityDetailSection(
                    title = stringResource(R.string.activity_section_bring),
                    icon = CDIcon.Document,
                    value = bring,
                    actionLabel = null,
                    onAction = null,
                )
            }
            item.ask?.let { lead ->
                val hasPhone = !lead.phone.isNullOrBlank()
                ActivityDetailSection(
                    title = stringResource(R.string.activity_section_ask),
                    icon = CDIcon.User,
                    value = formatAskLine(lead, item.team),
                    actionLabel = if (hasPhone) stringResource(R.string.activity_call_lead, lead.name) else null,
                    onAction = if (hasPhone) { { onCallLead(lead) } } else null,
                )
            }
        }

        if (nextItem != null) {
            ActivityAfterThisRow(next = nextItem)
        }
    }
}

@Composable
private fun ActivityDetailSection(
    title: String,
    icon: CDIcon,
    value: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = CrossdriveTheme.spacing.cardTopPadding),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
            modifier = Modifier.semantics(mergeDescendants = true) {},
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
            ) {
                CDIconView(
                    icon = icon,
                    contentDescription = null,
                    tint = CrossdriveTheme.colors.labelSecondary,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                )
                Text(
                    text = title,
                    style = CrossdriveTheme.typography.footnoteEmphasized,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
            Text(
                text = value,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelPrimary,
            )
        }
        if (actionLabel != null && onAction != null) {
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.accent),
                modifier =
                    Modifier
                        .padding(top = CrossdriveTheme.spacing.xxs)
                        .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text = actionLabel,
                    style = CrossdriveTheme.typography.buttonLabel,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
    }
    HorizontalDivider(
        thickness = CrossdriveTheme.spacing.hairline,
        color = CrossdriveTheme.extras.meterTrack,
    )
}

@Composable
private fun ActivityAfterThisRow(next: ScheduleItem) {
    val isLargeFont = LocalDensity.current.fontScale >= ACTIVITY_LARGE_FONT_SCALE
    val nextLine =
        stringResource(
            R.string.activity_after_this_value,
            SCHEDULE_TIME_FMT.format(next.startsAt),
            next.title,
        )
    if (isLargeFont) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = CrossdriveTheme.spacing.xs)
                    .semantics(mergeDescendants = true) {},
        ) {
            Text(
                text = stringResource(R.string.activity_after_this),
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
            Text(
                text = nextLine,
                style = CrossdriveTheme.typography.footnoteEmphasized,
                color = CrossdriveTheme.colors.labelPrimary,
            )
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = CrossdriveTheme.spacing.xs)
                    .semantics(mergeDescendants = true) {},
        ) {
            Text(
                text = stringResource(R.string.activity_after_this),
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
            Text(
                text = nextLine,
                style = CrossdriveTheme.typography.footnoteEmphasized,
                color = CrossdriveTheme.colors.labelPrimary,
            )
        }
    }
}

@Composable
private fun formatActivityTimeRange(item: ScheduleItem): String {
    val start = SCHEDULE_TIME_FMT.format(item.startsAt)
    val endsAt = item.endsAt ?: return start
    return stringResource(R.string.activity_time_range, start, SCHEDULE_TIME_FMT.format(endsAt))
}

@Composable
private fun formatAskLine(
    lead: MyTripLead,
    team: MyTripTeam?,
): String =
    if (team == null) {
        lead.name
    } else {
        stringResource(R.string.activity_ask_team_lead, lead.name, team.name.lowercase(Locale.ENGLISH))
    }

@Composable
fun ActivityDetailRouteHost(
    tripId: String,
    itemId: String,
    resetToken: Int,
    isOffline: Boolean,
    repository: MyTripsRepository,
    dispatchers: DispatcherProvider,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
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
    LaunchedEffect(scheduleViewModel) {
        if (state.timeline == null) scheduleViewModel.load()
    }
    val item = state.timeline?.itemById(itemId)
    ActivityDetailScreen(
        item = item,
        teamTag = item?.let(state::teamTag),
        nextItem = state.timeline?.itemAfter(itemId),
        isOffline = isOffline,
        isLoading = state.content == ScheduleContent.Loading,
        onBack = onBack,
        onOpenDirections = { lat, lng, place -> openActivityDirections(context, lat, lng, place) },
        onCallLead = { lead -> openActivityDialer(context, lead) },
    )
}

private fun openActivityDirections(
    context: Context,
    lat: Double,
    lng: Double,
    place: String,
) {
    val label = Uri.encode(place)
    val uri = "geo:$lat,$lng?q=$lat,$lng($label)".toUri()
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}

private fun openActivityDialer(
    context: Context,
    lead: MyTripLead,
) {
    val digits = lead.phone?.filter { it.isDigit() || it == '+' }.orEmpty()
    if (digits.isNotEmpty()) {
        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$digits".toUri())) }
    }
}

@Preview(name = "Activity Detail Light")
@Composable
private fun ActivityDetailPreview() {
    val sample =
        ScheduleItem(
            id = "film",
            startsAt = Instant.parse("2026-12-12T02:30:00Z"),
            endsAt = Instant.parse("2026-12-12T04:00:00Z"),
            title = "Youth short film workshop",
            summary = "Shoot short interviews with the youth in the chapel yard.",
            place = "Behia Chapel Yard",
            latitude = 12.8075,
            longitude = 123.8761,
            team = MyTripTeam("film", "Film crew"),
            bring = "Phone with full battery and power bank",
            ask = MyTripLead("Mark", "0917 555 0111"),
            movedFrom = null,
        )
    CrossdriveTheme(darkTheme = false) {
        ActivityDetailScreen(
            item = sample,
            teamTag = ScheduleTeamTag("Film crew", isMine = true),
            nextItem = null,
            isOffline = false,
            onBack = {},
            onOpenDirections = { _, _, _ -> },
            onCallLead = {},
        )
    }
}
