package com.crossdrivemissions.crossdrive.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * The Harvest date stamp, e.g. "Dec 12 to 14" (matches iOS CDDateStamp.swift).
 * Appears at most once per screen (Constitution §8).
 */
@Composable
fun CDDateStamp(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .background(
                    color = CrossdriveTheme.extras.harvest,
                    shape = RoundedCornerShape(CrossdriveTheme.radius.tag),
                ).padding(
                    horizontal = CrossdriveTheme.spacing.xs,
                    vertical = CrossdriveTheme.spacing.stampVertical,
                ),
    ) {
        Text(
            text = text,
            style = CrossdriveTheme.typography.footnoteEmphasized,
            color = CrossdriveTheme.extras.onHarvest,
        )
    }
}

@Preview(name = "CDDateStamp Light")
@Composable
private fun CDDateStampLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            CDDateStamp(
                text = "Dec 12 to 14",
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            )
        }
    }
}

@Preview(name = "CDDateStamp Large Font", fontScale = 2.0f)
@Composable
private fun CDDateStampLargeFontPreview() {
    CrossdriveTheme(darkTheme = true) {
        Surface(color = CrossdriveTheme.colors.background) {
            CDDateStamp(
                text = "Dec 12 to 14",
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            )
        }
    }
}
