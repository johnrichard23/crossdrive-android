package com.crossdrivemissions.crossdrive.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The ONLY file in Crossdrive Android where hex Color(0x...) literals are written (Constitution §8).
 * Values match iOS Extensions/Theme+Crossdrive.swift and docs/design-system.md §3 & §15.
 */
@Immutable
data class CrossdrivePalette(
    val accent: Color,
    val accentPressed: Color,
    val accentLoading: Color,
    val onAccent: Color,
    val background: Color,
    val surface: Color,
    val surfacePressed: Color,
    val disabledFill: Color,
    val onDisabledFill: Color,
    val labelPrimary: Color,
    val labelSecondary: Color,
    val labelTertiary: Color,
    val border: Color,
    val separator: Color,
    val success: Color,
    val warning: Color,
    val destructive: Color,
    val info: Color,
)

@Immutable
data class CDExtraColors(
    val harvest: Color,
    val onHarvest: Color,
    val harvestSoft: Color,
    val onHarvestSoft: Color,
    val brandSoft: Color,
    val onBrandSoft: Color,
    val brandSoftPressed: Color,
    val successSoft: Color,
    val chipFill: Color,
    val pineGround: Color,
    val onPine: Color,
    val onPineMuted: Color,
    val pineBand: Color,
    val pineDivider: Color,
    val pineLine: Color,
    val lanesOnPine: Color,
    val accentOnPine: Color,
    val pineRing: Color,
    val meterTrack: Color,
    val captionMuted: Color,
    val onScrimMuted: Color,
)

internal val DayPalette =
    CrossdrivePalette(
        accent = Color(0xFF6A44B4),
        accentPressed = Color(0xFF573693),
        accentLoading = Color(0xFFA893D4),
        onAccent = Color(0xFFFFFFFF),
        background = Color(0xFFF5F7F6),
        surface = Color(0xFFFFFFFF),
        surfacePressed = Color(0xFFE7ECEB),
        disabledFill = Color(0xFFC9CFCE),
        onDisabledFill = Color(0xFF4A5857),
        labelPrimary = Color(0xFF151E1D),
        labelSecondary = Color(0xFF4A5857),
        labelTertiary = Color(0xFF6F7D7C),
        border = Color(0xFFC3CCCA),
        separator = Color(0xFFD3DBDA),
        success = Color(0xFF1E7048),
        warning = Color(0xFF8A5D0B),
        destructive = Color(0xFFB3261E),
        info = Color(0xFF2B62A3),
    )

internal val NightPalette =
    CrossdrivePalette(
        accent = Color(0xFFB9A0EA),
        accentPressed = Color(0xFF9C7AD6),
        accentLoading = Color(0xFF8D77BC),
        onAccent = Color(0xFF151E1D),
        background = Color(0xFF151E1D),
        surface = Color(0xFF1F2A29),
        surfacePressed = Color(0xFF2E3B3A),
        disabledFill = Color(0xFF2E3B3A),
        onDisabledFill = Color(0xFF6F7E7D),
        labelPrimary = Color(0xFFEEF2F1),
        labelSecondary = Color(0xFFA3AFAE),
        labelTertiary = Color(0xFF6F7E7D),
        border = Color(0xFF43514F),
        separator = Color(0xFF2E3B3A),
        success = Color(0xFF6FD39E),
        warning = Color(0xFFF2C96E),
        destructive = Color(0xFFFF9A90),
        info = Color(0xFF93BDF0),
    )

internal val DayExtraColors =
    CDExtraColors(
        harvest = Color(0xFFE8A93A),
        onHarvest = Color(0xFF151E1D),
        harvestSoft = Color(0xFFFBF0D9),
        onHarvestSoft = Color(0xFF8A5D0B),
        brandSoft = Color(0xFFECE4FA),
        onBrandSoft = Color(0xFF573693),
        brandSoftPressed = Color(0xFFDFD2F6),
        successSoft = Color(0xFFE2F3EA),
        chipFill = Color(0xFFDFE1F0),
        pineGround = Color(0xFF151E1D),
        onPine = Color(0xFFEEF2F1),
        onPineMuted = Color(0xFFA3AFAE),
        pineBand = Color(0xFF1F2E2C),
        pineDivider = Color(0xFF3A4B49),
        pineLine = Color(0xFF6F7E7D),
        lanesOnPine = Color(0xFF9C7AD6),
        accentOnPine = Color(0xFFB9A0EA),
        pineRing = Color(0xFF2E3F3C),
        meterTrack = Color(0xFFE3E8E7),
        captionMuted = Color(0xFF5A6A69),
        onScrimMuted = Color(0xFFDDE6E4),
    )

internal val NightExtraColors =
    CDExtraColors(
        harvest = Color(0xFFE8A93A),
        onHarvest = Color(0xFF151E1D),
        harvestSoft = Color(0xFF3A2E14),
        onHarvestSoft = Color(0xFFF2C877),
        brandSoft = Color(0xFF2B2442),
        onBrandSoft = Color(0xFFD4C4F5),
        brandSoftPressed = Color(0xFF362D52),
        successSoft = Color(0xFF16352A),
        chipFill = Color(0xFF2B2F44),
        pineGround = Color(0xFF0E1514),
        onPine = Color(0xFFEEF2F1),
        onPineMuted = Color(0xFFA3AFAE),
        pineBand = Color(0xFF243634),
        pineDivider = Color(0xFF34504D),
        pineLine = Color(0xFF6F7E7D),
        lanesOnPine = Color(0xFF9C7AD6),
        accentOnPine = Color(0xFFB9A0EA),
        pineRing = Color(0xFF34504D),
        meterTrack = Color(0xFF2E3B3A),
        captionMuted = Color(0xFFA3AFAE),
        onScrimMuted = Color(0xFFDDE6E4),
    )

internal fun CrossdrivePalette.toMaterialColorScheme(
    extras: CDExtraColors,
    darkTheme: Boolean,
): ColorScheme =
    if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = extras.brandSoft,
            onPrimaryContainer = extras.onBrandSoft,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = extras.brandSoft,
            onSecondaryContainer = extras.onBrandSoft,
            background = background,
            onBackground = labelPrimary,
            surface = surface,
            onSurface = labelPrimary,
            surfaceVariant = surfacePressed,
            onSurfaceVariant = labelSecondary,
            surfaceContainer = surface,
            surfaceContainerHigh = surfacePressed,
            outline = border,
            outlineVariant = separator,
            error = destructive,
            onError = onAccent,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = extras.brandSoft,
            onPrimaryContainer = extras.onBrandSoft,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = extras.brandSoft,
            onSecondaryContainer = extras.onBrandSoft,
            background = background,
            onBackground = labelPrimary,
            surface = surface,
            onSurface = labelPrimary,
            surfaceVariant = surfacePressed,
            onSurfaceVariant = labelSecondary,
            surfaceContainer = surface,
            surfaceContainerHigh = surfacePressed,
            outline = border,
            outlineVariant = separator,
            error = destructive,
            onError = onAccent,
        )
    }
