package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme
import java.time.Instant

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val PRIMARY_PRESSED_SCALE = 0.97f

/**
 * Bottom action bar showing fee/status and primary CTA (matches iOS EventDetailBar).
 */
@Composable
internal fun EventDetailBar(
    detail: EventDetail,
    onRegister: () -> Unit,
    onOpenTrip: () -> Unit,
    modifier: Modifier = Modifier,
    pinned: Boolean = true,
) {
    val barState = eventDetailBarState(detail)
    val stackVertically = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    val title = barTitleText(barState.title)
    val note = barState.note?.let { barNoteText(it) }
    val actionLabel = barState.action?.let { barActionText(it) }
    val actionClick = barState.action?.let { resolveBarAction(it, onRegister, onOpenTrip) }

    Surface(
        color = CrossdriveTheme.colors.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (pinned) Modifier.navigationBarsPadding() else Modifier),
        ) {
            if (pinned) {
                HorizontalDivider(
                    thickness = CrossdriveTheme.spacing.hairline,
                    color = CrossdriveTheme.colors.separator,
                )
            }
            if (stackVertically) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = CrossdriveTheme.spacing.screenMargin,
                                vertical = CrossdriveTheme.spacing.cardTopPadding,
                            ),
                ) {
                    BarStatusText(title = title, note = note)
                    if (actionLabel != null && actionClick != null) {
                        BarPrimaryButton(
                            label = actionLabel,
                            onClick = actionClick,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = CrossdriveTheme.spacing.screenMargin,
                                vertical = CrossdriveTheme.spacing.sm,
                            ),
                ) {
                    BarStatusText(title = title, note = note)
                    if (actionLabel != null && actionClick != null) {
                        BarPrimaryButton(
                            label = actionLabel,
                            onClick = actionClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarStatusText(
    title: String,
    note: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = CrossdriveTheme.typography.title3,
            color = CrossdriveTheme.colors.labelPrimary,
        )
        if (note != null) {
            Text(
                text = note,
                style = CrossdriveTheme.typography.footnote,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun BarPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRIMARY_PRESSED_SCALE else 1f,
        animationSpec = CrossdriveTheme.motion.pressSpec(),
        label = "barPrimaryButtonScale",
    )

    Button(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(CrossdriveTheme.radius.button),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = CrossdriveTheme.colors.accent,
                contentColor = CrossdriveTheme.colors.onAccent,
            ),
        modifier =
            modifier
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.primaryButtonHeight)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
    ) {
        Text(
            text = label,
            style = CrossdriveTheme.typography.buttonLabel,
        )
    }
}

private fun resolveBarAction(
    action: BarAction,
    onRegister: () -> Unit,
    onOpenTrip: () -> Unit,
): () -> Unit =
    when (action) {
        BarAction.Register, BarAction.JoinWaitlist -> onRegister
        BarAction.OpenMyTrip -> onOpenTrip
    }

@Composable
private fun barTitleText(title: BarTitle): String =
    when (title) {
        is BarTitle.Amount -> title.formatted
        BarTitle.Free -> stringResource(R.string.event_detail_free)
        BarTitle.Full -> stringResource(R.string.event_detail_full_title)
        BarTitle.Waitlisted -> stringResource(R.string.event_detail_waitlisted_title)
        BarTitle.Closed -> stringResource(R.string.event_detail_closed_title)
    }

@Composable
private fun barNoteText(note: BarNote): String =
    when (note) {
        is BarNote.Text -> note.text
        BarNote.WaitlistNotice -> stringResource(R.string.event_detail_full_note)
        BarNote.Paid -> stringResource(R.string.event_detail_paid)
        BarNote.NotPaid -> stringResource(R.string.event_detail_not_paid)
    }

@Composable
private fun barActionText(action: BarAction): String =
    when (action) {
        BarAction.Register -> stringResource(R.string.event_detail_register)
        BarAction.JoinWaitlist -> stringResource(R.string.event_detail_waitlist_action)
        BarAction.OpenMyTrip -> stringResource(R.string.event_detail_open_my_trip)
    }

@Preview(name = "EventDetailBar Register")
@Composable
private fun EventDetailBarPreview() {
    CrossdriveTheme(darkTheme = false) {
        EventDetailBar(
            detail =
                EventDetail(
                    event =
                        Event(
                            id = "behia",
                            kind = EventKind.Trip,
                            title = "Behia Mission Trip",
                            place = "Bagatao Island",
                            startsAt = Instant.parse("2026-12-11T22:00:00Z"),
                            endsAt = Instant.parse("2026-12-14T10:00:00Z"),
                            travelTime = "1 hr by boat",
                            fee = Money(150_000L),
                            capacity = 34,
                            registeredCount = 22,
                            isClosed = false,
                        ),
                    summary = "",
                    background = "",
                    photoUrls = emptyList(),
                    roles = emptyList(),
                    peopleCount = null,
                    location = null,
                    covers = emptyList(),
                    notCovered = null,
                    bringList = emptyList(),
                    registration = null,
                    meetup = null,
                    waiver = null,
                    pay = null,
                ),
            onRegister = {},
            onOpenTrip = {},
        )
    }
}
