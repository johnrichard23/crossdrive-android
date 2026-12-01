package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.models.EventMeetup
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f

/**
 * Top card shown to people who have joined this trip (matches iOS EventGoingCard).
 */
@Composable
internal fun EventGoingCard(
    meetup: EventMeetup?,
    startDayLabel: String,
    countdownLabel: String?,
    waiverSigned: Boolean,
    onOpenTrip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hideTiles = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE

    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            GoingBadgeRow(countdownLabel = countdownLabel)
            if (meetup != null) {
                HorizontalDivider(
                    thickness = CrossdriveTheme.spacing.hairline,
                    color = CrossdriveTheme.colors.separator,
                )
                MeetupRow(meetup = meetup, startDayLabel = startDayLabel, hideTile = hideTiles)
            }
            if (!waiverSigned) {
                HorizontalDivider(
                    thickness = CrossdriveTheme.spacing.hairline,
                    color = CrossdriveTheme.colors.separator,
                )
                WaiverRow(hideTile = hideTiles, onOpenTrip = onOpenTrip)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoingBadgeRow(countdownLabel: String?) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CrossdriveTheme.spacing.cardTopPadding,
                    vertical = CrossdriveTheme.spacing.sm,
                ).semantics(mergeDescendants = true) { heading() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
            modifier =
                Modifier
                    .background(
                        color = CrossdriveTheme.extras.successSoft,
                        shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
                    ).padding(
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
                text = stringResource(R.string.event_detail_going_badge),
                style = CrossdriveTheme.typography.footnoteEmphasized,
                color = CrossdriveTheme.colors.success,
            )
        }
        if (countdownLabel != null) {
            Text(
                text = countdownLabel,
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun MeetupRow(
    meetup: EventMeetup,
    startDayLabel: String,
    hideTile: Boolean,
) {
    val a11y = stringResource(R.string.event_detail_meet_a11y, meetup.point, startDayLabel, meetup.time)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = CrossdriveTheme.spacing.cardTopPadding,
                    vertical = CrossdriveTheme.spacing.sm,
                ).semantics(mergeDescendants = true) { contentDescription = a11y },
    ) {
        if (!hideTile) {
            GoingTile(
                icon = CDIcon.MapPin,
                tint = CrossdriveTheme.colors.accent,
                background = CrossdriveTheme.extras.brandSoft,
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = meetup.point,
                style = CrossdriveTheme.typography.bodyEmphasized,
                color = CrossdriveTheme.colors.labelPrimary,
            )
            Text(
                text = stringResource(R.string.event_detail_meet_line, startDayLabel, meetup.time),
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun WaiverRow(
    hideTile: Boolean,
    onOpenTrip: () -> Unit,
) {
    val hint = stringResource(R.string.event_detail_waiver_hint)
    Surface(
        onClick = onOpenTrip,
        color = CrossdriveTheme.colors.surface,
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                .semantics { onClick(label = hint, action = null) },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = CrossdriveTheme.spacing.cardTopPadding,
                        vertical = CrossdriveTheme.spacing.sm,
                    ),
        ) {
            if (!hideTile) {
                GoingTile(
                    icon = CDIcon.Document,
                    tint = CrossdriveTheme.extras.onHarvestSoft,
                    background = CrossdriveTheme.extras.harvestSoft,
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.event_detail_waiver_title),
                    style = CrossdriveTheme.typography.bodyEmphasized,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                Text(
                    text = stringResource(R.string.event_detail_waiver_body),
                    style = CrossdriveTheme.typography.subheadline,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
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
private fun GoingTile(
    icon: CDIcon,
    tint: Color,
    background: Color,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(CrossdriveTheme.sizes.goingTileSize)
                .background(color = background, shape = RoundedCornerShape(CrossdriveTheme.radius.goingTile))
                .clearAndSetSemantics {},
    ) {
        CDIconView(
            icon = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
        )
    }
}

@Preview(name = "EventGoingCard Light")
@Composable
private fun EventGoingCardPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            EventGoingCard(
                meetup = EventMeetup(point = "Magallanes port", time = "5:30 AM"),
                startDayLabel = "Saturday, Dec 12",
                countdownLabel = "Starts in 16 days",
                waiverSigned = false,
                onOpenTrip = {},
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            )
        }
    }
}
