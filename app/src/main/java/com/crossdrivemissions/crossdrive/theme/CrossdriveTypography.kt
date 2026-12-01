package com.crossdrivemissions.crossdrive.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.crossdrivemissions.crossdrive.R

val OutfitFontFamily =
    FontFamily(
        Font(R.font.outfit_semibold, weight = FontWeight.SemiBold),
        Font(R.font.outfit_bold, weight = FontWeight.Bold),
    )

val DmSansFontFamily =
    FontFamily(
        Font(R.font.dm_sans_regular, weight = FontWeight.Normal),
        Font(R.font.dm_sans_medium, weight = FontWeight.Medium),
        Font(R.font.dm_sans_semibold, weight = FontWeight.SemiBold),
    )

val NewsreaderFontFamily =
    FontFamily(
        Font(R.font.newsreader_regular, weight = FontWeight.Normal, style = FontStyle.Normal),
        Font(R.font.newsreader_italic, weight = FontWeight.Normal, style = FontStyle.Italic),
    )

/**
 * Type scale per role from docs/design-system.md §4.
 * All sizes are in sp so user font scaling is never capped.
 */
@Immutable
data class CrossdriveTypeScale(
    val largeTitle: TextStyle =
        TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 34.sp,
            lineHeight = 40.sp,
        ),
    val title1: TextStyle =
        TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
        ),
    val title2: TextStyle =
        TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
        ),
    val title3: TextStyle =
        TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
        ),
    val stateTitle: TextStyle =
        TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
        ),
    val headline: TextStyle =
        TextStyle(
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        ),
    val body: TextStyle =
        TextStyle(
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
    val bodyEmphasized: TextStyle =
        TextStyle(
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
    val callout: TextStyle =
        TextStyle(
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 26.sp,
        ),
    val subheadline: TextStyle =
        TextStyle(
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
    val footnote: TextStyle =
        TextStyle(
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
    val footnoteEmphasized: TextStyle =
        TextStyle(
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
    val caption1: TextStyle =
        TextStyle(
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
    val caption2: TextStyle =
        TextStyle(
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        ),
    val buttonLabel: TextStyle =
        TextStyle(
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
    val verse: TextStyle =
        TextStyle(
            fontFamily = NewsreaderFontFamily,
            fontWeight = FontWeight.Normal,
            fontStyle = FontStyle.Italic,
            fontSize = 18.sp,
            lineHeight = 28.sp,
        ),
)

internal fun CrossdriveTypeScale.toMaterialTypography(): Typography =
    Typography(
        displaySmall = largeTitle,
        headlineLarge = title1,
        headlineMedium = stateTitle,
        headlineSmall = title2,
        titleLarge = title2,
        titleMedium = title3,
        titleSmall = headline,
        bodyLarge = body,
        bodyMedium = subheadline,
        bodySmall = caption1,
        labelLarge = buttonLabel,
        labelMedium = footnote,
        labelSmall = caption2,
    )
