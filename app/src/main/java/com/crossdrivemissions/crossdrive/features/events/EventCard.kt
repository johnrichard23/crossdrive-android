package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.components.CDDateStamp
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDMetaRow
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.Instant

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val PRESSED_SCALE = 0.97f

/**
 * One event in the Events list (matches iOS EventCard.swift).
 */
@Composable
fun EventCard(
    event: Event,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRESSED_SCALE else 1f,
        animationSpec = CrossdriveTheme.motion.pressSpec(),
        label = "eventCardScale",
    )
    val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val stackVertically = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = cardShape,
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier =
            modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.semantics(mergeDescendants = true) {},
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            EventCardHeroImage(imageUrl = event.heroImageUrl)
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
                EventCardTags(event = event, stackVertically = stackVertically)
                Text(
                    text = event.title,
                    style = CrossdriveTheme.typography.title2,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                event.placeLine?.let { placeLine ->
                    CDMetaRow(icon = CDIcon.MapPin, text = placeLine)
                }
                event.feeLabel?.let { feeLabel ->
                    CDMetaRow(icon = CDIcon.Peso, text = feeLabel)
                }
                event.slotsTakenLabel?.let { taken ->
                    EventSlotsProgress(
                        takenLabel = taken,
                        slotsLabel = event.slotsLabel,
                        fraction = event.takenFraction,
                        stackVertically = stackVertically,
                    )
                }
            }
        }
    }
}

@Composable
private fun EventCardHeroImage(imageUrl: String?) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(CrossdriveTheme.sizes.eventCardImageHeight)
                .background(CrossdriveTheme.colors.surfacePressed)
                .clearAndSetSemantics {},
    ) {
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventCardTags(
    event: Event,
    stackVertically: Boolean,
) {
    if (stackVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs)) {
            EventKindTag(kind = event.kind)
            CDDateStamp(text = event.dateRangeLabel)
        }
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            EventKindTag(kind = event.kind)
            CDDateStamp(text = event.dateRangeLabel)
        }
    }
}

@Composable
private fun EventSlotsProgress(
    takenLabel: String,
    slotsLabel: String?,
    fraction: Float,
    stackVertically: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight)) {
        if (stackVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs)) {
                Text(
                    text = takenLabel,
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
                slotsLabel?.let { left ->
                    Text(
                        text = left,
                        style = CrossdriveTheme.typography.footnoteEmphasized,
                        color = CrossdriveTheme.colors.accent,
                    )
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = takenLabel,
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.labelSecondary,
                    modifier = Modifier.weight(1f),
                )
                slotsLabel?.let { left ->
                    Text(
                        text = left,
                        style = CrossdriveTheme.typography.footnoteEmphasized,
                        color = CrossdriveTheme.colors.accent,
                    )
                }
            }
        }
        val pillShape = RoundedCornerShape(CrossdriveTheme.radius.pill)
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.spacing.progressBarHeight)
                    .clip(pillShape)
                    .background(CrossdriveTheme.extras.meterTrack)
                    .clearAndSetSemantics {},
        ) {
            if (fraction > 0f) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .background(CrossdriveTheme.colors.accent),
                )
            }
        }
    }
}

@Preview(name = "EventCard Light")
@Composable
private fun EventCardLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            EventCard(
                event = previewEvent(),
                onClick = {},
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            )
        }
    }
}

@Preview(name = "EventCard Dark Large", fontScale = 2.0f)
@Composable
private fun EventCardDarkLargePreview() {
    CrossdriveTheme(darkTheme = true) {
        Surface(color = CrossdriveTheme.colors.background) {
            EventCard(
                event = previewEvent(),
                onClick = {},
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            )
        }
    }
}

private fun previewEvent(): Event =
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
    )
