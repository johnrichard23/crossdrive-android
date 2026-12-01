package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.models.EventBandStat
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f

/**
 * Pine stats band under the hero: people count, travel time, and slots (matches iOS EventBand).
 */
@Composable
internal fun EventDetailBand(
    stats: List<EventBandStat>,
    modifier: Modifier = Modifier,
) {
    if (stats.isEmpty()) return
    val stackVertically = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(CrossdriveTheme.extras.pineBand)
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin),
    ) {
        if (stackVertically) {
            stats.forEachIndexed { index, stat ->
                if (index > 0) {
                    HorizontalDivider(
                        thickness = CrossdriveTheme.spacing.hairline,
                        color = CrossdriveTheme.extras.pineDivider,
                    )
                }
                StatCell(
                    stat = stat,
                    alignStart = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
            ) {
                stats.forEachIndexed { index, stat ->
                    if (index > 0) {
                        VerticalDivider(
                            thickness = CrossdriveTheme.spacing.hairline,
                            color = CrossdriveTheme.extras.pineDivider,
                            modifier =
                                Modifier
                                    .fillMaxHeight()
                                    .padding(vertical = CrossdriveTheme.spacing.bandPaddingVertical)
                                    .width(CrossdriveTheme.spacing.hairline),
                        )
                    }
                    StatCell(
                        stat = stat,
                        alignStart = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCell(
    stat: EventBandStat,
    alignStart: Boolean,
    modifier: Modifier = Modifier,
) {
    val alignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally
    val textAlign = if (alignStart) TextAlign.Start else TextAlign.Center
    Column(
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
        modifier =
            modifier
                .padding(
                    vertical = CrossdriveTheme.spacing.bandPaddingVertical,
                    horizontal = CrossdriveTheme.spacing.xxs,
                ).semantics(mergeDescendants = true) {},
    ) {
        Text(
            text = stat.value,
            style = CrossdriveTheme.typography.title3,
            color = CrossdriveTheme.extras.onPine,
            textAlign = textAlign,
        )
        Text(
            text = stat.label,
            style = CrossdriveTheme.typography.footnote,
            color = CrossdriveTheme.extras.onPineMuted,
            textAlign = textAlign,
        )
    }
}

@Preview(name = "EventDetailBand Light")
@Composable
private fun EventDetailBandLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        EventDetailBand(
            stats =
                listOf(
                    EventBandStat("1,200", "people"),
                    EventBandStat("1 hr", "by boat"),
                    EventBandStat("12", "slots left"),
                ),
        )
    }
}

@Preview(name = "EventDetailBand Large", fontScale = 2.0f)
@Composable
private fun EventDetailBandLargePreview() {
    CrossdriveTheme(darkTheme = true) {
        EventDetailBand(
            stats =
                listOf(
                    EventBandStat("1,200", "people"),
                    EventBandStat("1 hr", "by boat"),
                    EventBandStat("12", "slots left"),
                ),
        )
    }
}
