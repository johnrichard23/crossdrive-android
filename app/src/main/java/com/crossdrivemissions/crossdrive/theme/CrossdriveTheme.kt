package com.crossdrivemissions.crossdrive.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalCrossdrivePalette = staticCompositionLocalOf { DayPalette }
private val LocalCrossdriveExtraColors = staticCompositionLocalOf { DayExtraColors }
private val LocalCrossdriveTypography = staticCompositionLocalOf { CrossdriveTypeScale() }
private val LocalCrossdriveSpacing = staticCompositionLocalOf { CrossdriveSpacing() }
private val LocalCrossdriveRadius = staticCompositionLocalOf { CrossdriveRadius() }
private val LocalCrossdriveSizes = staticCompositionLocalOf { CrossdriveSizes() }
private val LocalCrossdriveMotion =
    staticCompositionLocalOf { CrossdriveMotion.forReducedMotion(reducedMotion = false) }

/**
 * Root Compose theme for Crossdrive.
 * Note: CompositionLocals here hold read-only UI tokens only — never app dependencies (Constitution §4).
 */
@Composable
fun CrossdriveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = rememberSystemReducedMotion(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) NightPalette else DayPalette
    val extras = if (darkTheme) NightExtraColors else DayExtraColors
    val typography = remember { CrossdriveTypeScale() }
    val spacing = remember { CrossdriveSpacing() }
    val radius = remember { CrossdriveRadius() }
    val sizes = remember { CrossdriveSizes() }
    val motion = remember(reducedMotion) { CrossdriveMotion.forReducedMotion(reducedMotion) }
    val materialColors = remember(darkTheme) { palette.toMaterialColorScheme(extras, darkTheme) }
    val materialTypography = remember { typography.toMaterialTypography() }
    val materialShapes = remember { radius.toMaterialShapes() }

    CompositionLocalProvider(
        LocalCrossdrivePalette provides palette,
        LocalCrossdriveExtraColors provides extras,
        LocalCrossdriveTypography provides typography,
        LocalCrossdriveSpacing provides spacing,
        LocalCrossdriveRadius provides radius,
        LocalCrossdriveSizes provides sizes,
        LocalCrossdriveMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = materialTypography,
            shapes = materialShapes,
            content = content,
        )
    }
}

object CrossdriveTheme {
    val colors: CrossdrivePalette
        @Composable
        @ReadOnlyComposable
        get() = LocalCrossdrivePalette.current

    val extras: CDExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCrossdriveExtraColors.current

    val typography: CrossdriveTypeScale
        @Composable
        @ReadOnlyComposable
        get() = LocalCrossdriveTypography.current

    val spacing: CrossdriveSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalCrossdriveSpacing.current

    val radius: CrossdriveRadius
        @Composable
        @ReadOnlyComposable
        get() = LocalCrossdriveRadius.current

    val sizes: CrossdriveSizes
        @Composable
        @ReadOnlyComposable
        get() = LocalCrossdriveSizes.current

    val motion: CrossdriveMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalCrossdriveMotion.current
}
