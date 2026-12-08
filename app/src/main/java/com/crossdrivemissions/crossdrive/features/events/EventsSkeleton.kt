package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.cdShimmer
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val SKELETON_CARD_COUNT = 2
private const val SHORT_LINE_FRACTION = 0.65f
private const val MEDIUM_LINE_FRACTION = 0.8f

/**
 * Card-shaped loading placeholders matching EventCard geometry (Constitution §8).
 */
@Composable
fun EventsSkeleton(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(R.string.cd_loading_skeleton)
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                .cdShimmer()
                .semantics { contentDescription = loadingLabel },
    ) {
        repeat(SKELETON_CARD_COUNT) {
            EventCardSkeleton()
        }
    }
}

@Composable
private fun EventCardSkeleton() {
    val cardShape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val lineShape = RoundedCornerShape(CrossdriveTheme.radius.control)
    val placeholder = CrossdriveTheme.colors.surfacePressed

    Surface(
        shape = cardShape,
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.eventCardImageHeight)
                        .background(placeholder),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                modifier = Modifier.fillMaxWidth().padding(CrossdriveTheme.spacing.md),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs)) {
                    Box(
                        modifier =
                            Modifier
                                .width(CrossdriveTheme.spacing.xxxl)
                                .height(CrossdriveTheme.spacing.lg)
                                .background(placeholder, RoundedCornerShape(CrossdriveTheme.radius.pill)),
                    )
                    Box(
                        modifier =
                            Modifier
                                .width(CrossdriveTheme.spacing.xxxl)
                                .height(CrossdriveTheme.spacing.lg)
                                .background(placeholder, RoundedCornerShape(CrossdriveTheme.radius.tag)),
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(MEDIUM_LINE_FRACTION)
                            .height(CrossdriveTheme.spacing.xl)
                            .background(placeholder, lineShape),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(SHORT_LINE_FRACTION)
                            .height(CrossdriveTheme.sizes.skeletonLineHeight)
                            .background(placeholder, lineShape),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(CrossdriveTheme.spacing.progressBarHeight)
                            .background(placeholder, RoundedCornerShape(CrossdriveTheme.radius.pill)),
                )
            }
        }
    }
}

@Preview(name = "EventsSkeleton Light")
@Composable
private fun EventsSkeletonPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            EventsSkeleton(modifier = Modifier.padding(top = CrossdriveTheme.spacing.md))
        }
    }
}
