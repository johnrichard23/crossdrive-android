package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDDateStamp
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.Instant

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val SCRIM_START_STOP = 0.44f
private const val SCRIM_END_STOP = 1.0f
private const val SCRIM_END_ALPHA = 0.9f
private const val SUBTITLE_ALPHA = 0.92f

/**
 * Full-bleed hero image, Pine scrim, Harvest date stamp, kind pill, title, and place/duration line
 * (matches iOS EventDetailHero.swift).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EventDetailHero(
    event: Event,
    modifier: Modifier = Modifier,
) {
    val stackVertically = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    val minHeight =
        if (stackVertically) {
            CrossdriveTheme.sizes.detailHeroHeightLarge
        } else {
            CrossdriveTheme.sizes.detailHeroHeight
        }
    val scrimBrush =
        Brush.verticalGradient(
            SCRIM_START_STOP to Color.Transparent,
            SCRIM_END_STOP to CrossdriveTheme.extras.pineGround.copy(alpha = SCRIM_END_ALPHA),
        )

    Box(
        contentAlignment = Alignment.BottomStart,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .background(CrossdriveTheme.extras.pineGround),
    ) {
        if (event.heroImageUrl != null) {
            AsyncImage(
                model = event.heroImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .matchParentSize()
                        .clearAndSetSemantics {},
            )
        }
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(scrimBrush)
                    .clearAndSetSemantics {},
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        top = CrossdriveTheme.sizes.minTouchTarget + CrossdriveTheme.spacing.md,
                        bottom = CrossdriveTheme.spacing.md,
                    ),
        ) {
            if (stackVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs)) {
                    CDDateStamp(text = event.dateRangeLabel)
                    HeroKindPill(kind = event.kind)
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    CDDateStamp(text = event.dateRangeLabel)
                    HeroKindPill(kind = event.kind)
                }
            }
            Text(
                text = event.title,
                style = CrossdriveTheme.typography.title1,
                color = CrossdriveTheme.extras.onPine,
                modifier = Modifier.semantics { heading() },
            )
            event.detailSubtitle?.let { subtitle ->
                Text(
                    text = subtitle,
                    style = CrossdriveTheme.typography.callout,
                    color = CrossdriveTheme.extras.onPine.copy(alpha = SUBTITLE_ALPHA),
                )
            }
        }
    }
}

@Composable
private fun HeroKindPill(kind: EventKind) {
    val label =
        when (kind) {
            EventKind.Trip -> stringResource(R.string.events_tag_trip)
            EventKind.Camp -> stringResource(R.string.events_tag_camp)
        }
    Box(
        modifier =
            Modifier
                .background(
                    color = CrossdriveTheme.extras.brandSoft,
                    shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
                ).padding(
                    horizontal = CrossdriveTheme.spacing.tagHorizontal,
                    vertical = CrossdriveTheme.spacing.stampVertical,
                ),
    ) {
        Text(
            text = label,
            style = CrossdriveTheme.typography.footnoteEmphasized,
            color = CrossdriveTheme.extras.onBrandSoft,
        )
    }
}

@Preview(name = "EventDetailHero Light")
@Composable
private fun EventDetailHeroPreview() {
    CrossdriveTheme(darkTheme = false) {
        EventDetailHero(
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
                    registeredCount = 22,
                    isClosed = false,
                ),
        )
    }
}
