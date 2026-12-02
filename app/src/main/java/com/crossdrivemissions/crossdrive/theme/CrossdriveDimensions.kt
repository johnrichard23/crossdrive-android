package com.crossdrivemissions.crossdrive.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class CrossdriveSpacing(
    val tiny: Dp = 2.dp,
    val xxs: Dp = 4.dp,
    val tight: Dp = 6.dp,
    val xs: Dp = 8.dp,
    val tagHorizontal: Dp = 10.dp,
    val gridGap: Dp = 10.dp,
    val sm: Dp = 12.dp,
    val cardTopPadding: Dp = 14.dp,
    val sectionContentTop: Dp = 14.dp,
    val md: Dp = 16.dp,
    val bandPaddingVertical: Dp = 18.dp,
    val lg: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val detailSectionGap: Dp = 40.dp,
    val xxxl: Dp = 48.dp,
    val screenMargin: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
    val groupGap: Dp = 16.dp,
    val sectionGap: Dp = 32.dp,
    val sectionSpacing: Dp = 14.dp,
    val chipHorizontal: Dp = 16.dp,
    val stampVertical: Dp = 3.dp,
    val campTagVertical: Dp = 2.dp,
    val lanesGap: Dp = 6.dp,
    val metaIconGap: Dp = 8.dp,
    val hairline: Dp = 1.dp,
    val borderEmphasis: Dp = 1.5.dp,
    val ruleThickness: Dp = 2.dp,
    val quoteBarWidth: Dp = 3.dp,
    val progressBarHeight: Dp = 6.dp,
    val onboardingProgressHeight: Dp = 4.dp,
    val onboardingStepGap: Dp = 10.dp,
)

@Immutable
data class CrossdriveRadius(
    val tag: Dp = 4.dp,
    val control: Dp = 8.dp,
    val field: Dp = 8.dp,
    val goingTile: Dp = 10.dp,
    val button: Dp = 12.dp,
    val locationCard: Dp = 16.dp,
    val card: Dp = 20.dp,
    val pill: Dp = 999.dp,
)

@Immutable
data class CrossdriveSizes(
    val minTouchTarget: Dp = 48.dp,
    val fieldHeight: Dp = 48.dp,
    val primaryButtonHeight: Dp = 56.dp,
    val compactButtonHeight: Dp = 44.dp,
    val bringRowMinHeight: Dp = 54.dp,
    val iconBadgeSize: Dp = 40.dp,
    val goingTileSize: Dp = 32.dp,
    val mapPinBadge: Dp = 26.dp,
    val mapPinCore: Dp = 10.dp,
    val iconMeta: Dp = 16.dp,
    val iconRow: Dp = 20.dp,
    val iconTab: Dp = 24.dp,
    val metaIconColumn: Dp = 20.dp,
    val lanesWidth: Dp = 40.dp,
    val eventCardImageHeight: Dp = 110.dp,
    val detailHeroHeight: Dp = 340.dp,
    val detailHeroHeightLarge: Dp = 520.dp,
    val topBarBackdropOffset: Dp = 80.dp,
    val stateBodyMaxWidth: Dp = 290.dp,
    val skeletonTitleWidth: Dp = 180.dp,
    val skeletonLineHeight: Dp = 16.dp,
    val skeletonHeroHeight: Dp = 160.dp,
    val splashLockupWidth: Dp = 208.dp,
    val onboardingHeaderLogoHeight: Dp = 34.dp,
    val onboardingHeroHeight: Dp = 460.dp,
    val onboardingTopFadeHeight: Dp = 120.dp,
    val onboardingBottomFadeHeight: Dp = 250.dp,
    val onboardingCopyOverlap: Dp = 12.dp,
    val onboardingMarkBackdropSize: Dp = 440.dp,
    val onboardingMarkOffsetX: Dp = 128.dp,
    val onboardingMarkOffsetY: Dp = 16.dp,
    val fieldBorderFocused: Dp = 2.dp,
    val entryFieldRadius: Dp = 8.dp,
    val sheetCornerRadius: Dp = 22.dp,
    val sheetGrabberWidth: Dp = 36.dp,
    val sheetGrabberHeight: Dp = 5.dp,
    val tripChipRadius: Dp = 14.dp,
    val tripChipThumbSize: Dp = 40.dp,
    val tripChipThumbRadius: Dp = 10.dp,
    val entrySpinnerSize: Dp = 18.dp,
    val entrySpinnerStroke: Dp = 2.dp,
)

internal fun CrossdriveRadius.toMaterialShapes(): Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(tag),
        small = RoundedCornerShape(control),
        medium = RoundedCornerShape(button),
        large = RoundedCornerShape(card),
        extraLarge = RoundedCornerShape(pill),
    )
