package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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

private const val SKELETON_CARD_COUNT = 3
private const val SHORT_LINE_FRACTION = 0.6f
private const val MEDIUM_LINE_FRACTION = 0.85f

/**
 * Full-bleed skeleton matching EventDetailScreen hero and section cards (Constitution §8).
 */
@Composable
internal fun EventDetailSkeleton(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(R.string.cd_loading_skeleton)
    val placeholder = CrossdriveTheme.colors.surfacePressed
    val lineShape = RoundedCornerShape(CrossdriveTheme.radius.control)

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(CrossdriveTheme.colors.background)
                .cdShimmer()
                .semantics { contentDescription = loadingLabel },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(CrossdriveTheme.sizes.detailHeroHeight)
                    .background(placeholder)
                    .clearAndSetSemantics {},
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(CrossdriveTheme.spacing.screenMargin),
        ) {
            repeat(SKELETON_CARD_COUNT) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(CrossdriveTheme.sizes.skeletonTitleWidth)
                                .height(CrossdriveTheme.spacing.xl)
                                .background(placeholder, lineShape),
                    )
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(MEDIUM_LINE_FRACTION)
                                .height(CrossdriveTheme.sizes.skeletonLineHeight)
                                .background(placeholder, lineShape),
                    )
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(SHORT_LINE_FRACTION)
                                .height(CrossdriveTheme.sizes.skeletonLineHeight)
                                .background(placeholder, lineShape),
                    )
                }
            }
        }
    }
}

@Preview(name = "EventDetailSkeleton Light")
@Composable
private fun EventDetailSkeletonPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            EventDetailSkeleton()
        }
    }
}
