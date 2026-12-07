package com.crossdrivemissions.crossdrive.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val DETAILS_PILL_ALPHA = 0.92f

/**
 * Guest "Next event" card (matches iOS HomeTripCard.swift):
 * gold date tile with trip title & route, fact chips, and rounded photo with frosted Details pill.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeTripCard(
    trip: HomeTripUi,
    onOpenTrip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stackHeader = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
    Surface(
        shape = cardShape,
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
            modifier = Modifier.padding(CrossdriveTheme.spacing.cardTopPadding),
        ) {
            if (stackHeader) {
                Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap)) {
                    HomeDateTile(trip = trip)
                    HomeTripHeaderText(trip = trip)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                ) {
                    HomeDateTile(trip = trip)
                    HomeTripHeaderText(trip = trip, modifier = Modifier.weight(1f))
                }
            }

            if (trip.statusChip != null || trip.chips.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                ) {
                    trip.statusChip?.let { status ->
                        HomeFactChip(
                            text = status,
                            background = CrossdriveTheme.extras.harvestSoft,
                            foreground = CrossdriveTheme.extras.onHarvestSoft,
                        )
                    }
                    trip.chips.forEach { chip ->
                        HomeFactChip(
                            text = chip,
                            background = CrossdriveTheme.colors.surfacePressed,
                            foreground = CrossdriveTheme.colors.labelPrimary,
                        )
                    }
                }
            }

            val photoShape = RoundedCornerShape(CrossdriveTheme.radius.card)
            val detailsLabel = stringResource(R.string.home_details)
            Surface(
                onClick = onOpenTrip,
                shape = photoShape,
                color = CrossdriveTheme.extras.pineGround,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.homeTripPhotoHeight)
                        .semantics {
                            contentDescription = "$detailsLabel, ${trip.title}"
                        },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val url = trip.heroImageUrl
                    if (url != null) {
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
                        color = CrossdriveTheme.colors.surface.copy(alpha = DETAILS_PILL_ALPHA),
                        border =
                            BorderStroke(
                                CrossdriveTheme.spacing.hairline,
                                CrossdriveTheme.colors.separator,
                            ),
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(CrossdriveTheme.spacing.sm)
                                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.lg),
                        ) {
                            Text(
                                text = detailsLabel,
                                style = CrossdriveTheme.typography.buttonLabel,
                                color = CrossdriveTheme.colors.labelPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shown when no trip is planned yet; Mission stories still render below it.
 */
@Composable
fun HomeNoTripCard(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
            modifier = Modifier.padding(CrossdriveTheme.spacing.lg),
        ) {
            Text(
                text = stringResource(R.string.home_no_trip_title),
                style = CrossdriveTheme.typography.title3,
                color = CrossdriveTheme.colors.labelPrimary,
            )
            Text(
                text = stringResource(R.string.home_no_trip_body),
                style = CrossdriveTheme.typography.callout,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun HomeDateTile(trip: HomeTripUi) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier =
            Modifier
                .defaultMinSize(
                    minWidth = CrossdriveTheme.sizes.homeDateTileMinSize,
                    minHeight = CrossdriveTheme.sizes.homeDateTileMinSize,
                )
                .clip(RoundedCornerShape(CrossdriveTheme.radius.button))
                .background(CrossdriveTheme.extras.harvest)
                .padding(
                    horizontal = CrossdriveTheme.spacing.xs,
                    vertical = CrossdriveTheme.spacing.tight,
                ).semantics(mergeDescendants = true) {
                    contentDescription = trip.spokenDate
                },
    ) {
        Text(
            text = trip.dayNumber,
            style = CrossdriveTheme.typography.title3,
            color = CrossdriveTheme.extras.onHarvest,
        )
        Text(
            text = trip.monthAbbreviation,
            style = CrossdriveTheme.typography.caption2,
            color = CrossdriveTheme.extras.onHarvest,
        )
    }
}

@Composable
private fun HomeTripHeaderText(
    trip: HomeTripUi,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
        modifier = modifier,
    ) {
        Text(
            text = trip.title,
            style = CrossdriveTheme.typography.headline,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        trip.placeLine?.let { line ->
            Text(
                text = line,
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun HomeFactChip(
    text: String,
    background: androidx.compose.ui.graphics.Color,
    foreground: androidx.compose.ui.graphics.Color,
) {
    Text(
        text = text,
        style = CrossdriveTheme.typography.footnote,
        color = foreground,
        modifier =
            Modifier
                .background(background, RoundedCornerShape(CrossdriveTheme.radius.pill))
                .padding(
                    horizontal = CrossdriveTheme.spacing.tagHorizontal,
                    vertical = CrossdriveTheme.spacing.xxs,
                ),
    )
}
