package com.crossdrivemissions.crossdrive.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val SHIMMER_MIN_ALPHA = 0.45f
private const val SHIMMER_MAX_ALPHA = 1f

/**
 * Subtle loading pulse matching iOS `.dsLoading(true)` while staying off when the system
 * "remove animations" accessibility setting is active (Constitution §8).
 */
@Composable
fun Modifier.cdShimmer(): Modifier {
    val motion = CrossdriveTheme.motion
    if (motion.reducedMotion) return this
    val transition = rememberInfiniteTransition(label = "cdShimmer")
    val pulseAlpha by transition.animateFloat(
        initialValue = SHIMMER_MIN_ALPHA,
        targetValue = SHIMMER_MAX_ALPHA,
        animationSpec = motion.shimmerSpec(),
        label = "cdShimmerAlpha",
    )
    return graphicsLayer { alpha = pulseAlpha }
}
