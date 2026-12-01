package com.crossdrivemissions.crossdrive.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class CrossdriveSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val xxxl: Dp = 48.dp,
    val screenMargin: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
    val groupGap: Dp = 16.dp,
    val sectionGap: Dp = 32.dp,
    val stampVertical: Dp = 3.dp,
    val lanesGap: Dp = 6.dp,
    val hairline: Dp = 1.dp,
    val ruleThickness: Dp = 2.dp,
)

@Immutable
data class CrossdriveRadius(
    val tag: Dp = 4.dp,
    val control: Dp = 8.dp,
    val field: Dp = 8.dp,
    val button: Dp = 12.dp,
    val card: Dp = 20.dp,
    val pill: Dp = 999.dp,
)

@Immutable
data class CrossdriveSizes(
    val minTouchTarget: Dp = 48.dp,
    val fieldHeight: Dp = 48.dp,
    val primaryButtonHeight: Dp = 56.dp,
    val compactButtonHeight: Dp = 44.dp,
    val iconMeta: Dp = 16.dp,
    val iconRow: Dp = 20.dp,
    val iconTab: Dp = 24.dp,
    val lanesWidth: Dp = 40.dp,
    val stateBodyMaxWidth: Dp = 290.dp,
    val skeletonTitleWidth: Dp = 180.dp,
    val skeletonLineHeight: Dp = 16.dp,
    val skeletonHeroHeight: Dp = 160.dp,
)

internal fun CrossdriveRadius.toMaterialShapes(): Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(tag),
        small = RoundedCornerShape(control),
        medium = RoundedCornerShape(button),
        large = RoundedCornerShape(card),
        extraLarge = RoundedCornerShape(pill),
    )
