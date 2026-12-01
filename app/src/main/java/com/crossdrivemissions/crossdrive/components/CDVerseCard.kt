package com.crossdrivemissions.crossdrive.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * Scripture card on Pine ground with Newsreader Italic and merged accessibility semantics
 * so TalkBack reads the verse and its reference together (docs/design-system.md §7 & §12).
 */
@Composable
fun CDVerseCard(
    verse: String,
    reference: String,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .background(
                    color = CrossdriveTheme.extras.pineGround,
                    shape = RoundedCornerShape(CrossdriveTheme.radius.card),
                ).padding(CrossdriveTheme.spacing.lg),
    ) {
        CDLanes(color = CrossdriveTheme.extras.lanesOnPine)
        Text(
            text = verse,
            style = CrossdriveTheme.typography.verse,
            color = CrossdriveTheme.extras.onPine,
        )
        Text(
            text = reference,
            style = CrossdriveTheme.typography.footnote,
            color = CrossdriveTheme.extras.onPineMuted,
        )
    }
}

@Preview(name = "CDVerseCard Light")
@Composable
private fun CDVerseCardLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            CDVerseCard(
                verse = "How beautiful are the feet of those who bring good news.",
                reference = "Romans 10:15",
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            )
        }
    }
}

@Preview(name = "CDVerseCard Dark Large Font", fontScale = 2.0f)
@Composable
private fun CDVerseCardDarkLargePreview() {
    CrossdriveTheme(darkTheme = true) {
        Surface(color = CrossdriveTheme.colors.background) {
            CDVerseCard(
                verse = "How beautiful are the feet of those who bring good news.",
                reference = "Romans 10:15",
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            )
        }
    }
}
