package com.crossdrivemissions.crossdrive.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * The two-lane brand device: two thin rules, one above the other (matches iOS CDLanes.swift).
 */
@Composable
fun CDLanes(
    modifier: Modifier = Modifier,
    color: Color = CrossdriveTheme.colors.accent,
) {
    val ruleHeight = CrossdriveTheme.spacing.ruleThickness
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.lanesGap),
        modifier =
            modifier
                .width(CrossdriveTheme.sizes.lanesWidth)
                .clearAndSetSemantics {},
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(ruleHeight)
                    .background(color),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(ruleHeight)
                    .background(color),
        )
    }
}

@Preview(name = "CDLanes Light")
@Composable
private fun CDLanesLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            CDLanes(modifier = Modifier.padding(CrossdriveTheme.spacing.md))
        }
    }
}

@Preview(name = "CDLanes Dark")
@Composable
private fun CDLanesDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        Surface(color = CrossdriveTheme.colors.background) {
            CDLanes(modifier = Modifier.padding(CrossdriveTheme.spacing.md))
        }
    }
}
