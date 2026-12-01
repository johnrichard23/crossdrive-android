package com.crossdrivemissions.crossdrive.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * One line of metadata with a leading icon aligned to the first line of text
 * (matches iOS CDMetaRow.swift).
 */
@Composable
fun CDMetaRow(
    icon: CDIcon,
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = CrossdriveTheme.typography.subheadline,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.metaIconGap),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .width(CrossdriveTheme.sizes.metaIconColumn)
                    .clearAndSetSemantics {},
        ) {
            Text(
                text = "M",
                style = style,
                modifier = Modifier.alpha(0f),
            )
            CDIconView(
                icon = icon,
                contentDescription = null,
                tint = CrossdriveTheme.colors.labelSecondary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
            )
        }
        Text(
            text = text,
            style = style,
            color = CrossdriveTheme.colors.labelSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Preview(name = "CDMetaRow Light")
@Composable
private fun CDMetaRowLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.surface) {
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            ) {
                CDMetaRow(icon = CDIcon.MapPin, text = "Bagatao Island · 1 hr by boat")
                CDMetaRow(icon = CDIcon.Peso, text = "₱1,500 per person")
            }
        }
    }
}

@Preview(name = "CDMetaRow Large Font", fontScale = 2.0f)
@Composable
private fun CDMetaRowLargeFontPreview() {
    CrossdriveTheme(darkTheme = true) {
        Surface(color = CrossdriveTheme.colors.surface) {
            CDMetaRow(
                icon = CDIcon.MapPin,
                text = "A longer location line that wraps onto a second line cleanly",
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            )
        }
    }
}
