package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * "Mission trip" on soft purple, or "Camp" outlined (matches iOS EventKindTag).
 */
@Composable
fun EventKindTag(
    kind: EventKind,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(CrossdriveTheme.radius.pill)
    when (kind) {
        EventKind.Trip ->
            Box(
                modifier =
                    modifier
                        .background(color = CrossdriveTheme.extras.brandSoft, shape = pillShape)
                        .padding(
                            horizontal = CrossdriveTheme.spacing.tagHorizontal,
                            vertical = CrossdriveTheme.spacing.stampVertical,
                        ),
            ) {
                Text(
                    text = stringResource(R.string.events_tag_trip),
                    style = CrossdriveTheme.typography.footnoteEmphasized,
                    color = CrossdriveTheme.extras.onBrandSoft,
                )
            }
        EventKind.Camp ->
            Box(
                modifier =
                    modifier
                        .border(
                            width = CrossdriveTheme.spacing.borderEmphasis,
                            color = CrossdriveTheme.colors.labelPrimary,
                            shape = pillShape,
                        ).padding(
                            horizontal = CrossdriveTheme.spacing.tagHorizontal,
                            vertical = CrossdriveTheme.spacing.campTagVertical,
                        ),
            ) {
                Text(
                    text = stringResource(R.string.events_tag_camp),
                    style = CrossdriveTheme.typography.footnoteEmphasized,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
            }
    }
}

@Preview(name = "EventKindTag Trip")
@Composable
private fun EventKindTagTripPreview() {
    CrossdriveTheme(darkTheme = false) {
        EventKindTag(kind = EventKind.Trip, modifier = Modifier.padding(CrossdriveTheme.spacing.xs))
    }
}

@Preview(name = "EventKindTag Camp")
@Composable
private fun EventKindTagCampPreview() {
    CrossdriveTheme(darkTheme = true) {
        EventKindTag(kind = EventKind.Camp, modifier = Modifier.padding(CrossdriveTheme.spacing.xs))
    }
}
