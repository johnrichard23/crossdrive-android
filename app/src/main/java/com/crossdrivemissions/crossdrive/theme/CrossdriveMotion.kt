package com.crossdrivemissions.crossdrive.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Motion tokens from docs/design-system.md §8: press 120ms, enter 250ms, exit 180ms, settle 400ms.
 * Collapses to 0ms when the system "remove animations" setting is active (Constitution §8).
 */
@Immutable
data class CrossdriveMotion(
    val reducedMotion: Boolean,
    val pressMillis: Int,
    val enterMillis: Int,
    val exitMillis: Int,
    val settleMillis: Int,
    val shimmerMillis: Int = SHIMMER_MS,
) {
    fun <T> pressSpec(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = pressMillis, easing = FastOutSlowInEasing)

    fun <T> enterSpec(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = enterMillis, easing = FastOutSlowInEasing)

    fun <T> exitSpec(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = exitMillis, easing = FastOutSlowInEasing)

    fun <T> settleSpec(): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        }

    fun shimmerSpec(): InfiniteRepeatableSpec<Float> =
        infiniteRepeatable(
            animation = tween(durationMillis = shimmerMillis.coerceAtLeast(1), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        )

    companion object {
        private const val PRESS_MS = 120
        private const val ENTER_MS = 250
        private const val EXIT_MS = 180
        private const val SETTLE_MS = 400
        private const val SHIMMER_MS = 1_100

        fun forReducedMotion(reducedMotion: Boolean): CrossdriveMotion =
            if (reducedMotion) {
                CrossdriveMotion(
                    reducedMotion = true,
                    pressMillis = 0,
                    enterMillis = 0,
                    exitMillis = 0,
                    settleMillis = 0,
                    shimmerMillis = 0,
                )
            } else {
                CrossdriveMotion(
                    reducedMotion = false,
                    pressMillis = PRESS_MS,
                    enterMillis = ENTER_MS,
                    exitMillis = EXIT_MS,
                    settleMillis = SETTLE_MS,
                    shimmerMillis = SHIMMER_MS,
                )
            }
    }
}

@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    var reducedMotion by remember(context) { mutableStateOf(readReducedMotion(context)) }
    DisposableEffect(context) {
        val resolver = context.contentResolver
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    reducedMotion = readReducedMotion(context)
                }
            }
        runCatching {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer,
            )
        }
        onDispose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }
    return reducedMotion
}

private fun readReducedMotion(context: Context): Boolean {
    val scale =
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
    return scale == 0f
}
