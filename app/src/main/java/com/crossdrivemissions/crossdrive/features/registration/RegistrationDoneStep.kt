package com.crossdrivemissions.crossdrive.features.registration

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.RegistrationRoleChoice
import com.crossdrivemissions.crossdrive.models.RegistrationStatus
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
internal fun RegistrationDoneStep(
    state: RegistrationUiState,
    onAction: (RegistrationAction) -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val result = state.result
    val isWaitlisted = result?.status == RegistrationStatus.Waitlisted
    val fee = state.detail.event.fee
    val subtitle = doneSubtitle(state = state, isWaitlisted = isWaitlisted)

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.tiny)) {
            Text(
                text =
                    stringResource(
                        if (isWaitlisted) R.string.reg_done_waitlist_title else R.string.reg_done_title,
                    ),
                style = typography.title1,
                color = colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = typography.callout,
                    color = colors.labelSecondary,
                )
            }
        }

        DoneTripCard(event = state.detail.event, isWaitlisted = isWaitlisted)

        if (result?.permitRequired == true) {
            DonePermitCard(guardianName = state.form.guardianName)
        }

        if (!isWaitlisted) {
            DoneChatCard(messengerName = state.form.messenger)
            if (fee != null && fee.amountMinor > 0) {
                DonePaySection(
                    fee = fee,
                    dueDateLabel = state.detail.event.feeDueDateLabel,
                    onSeeHowToPay = { onAction(RegistrationAction.OpenPay) },
                )
            }
        }
    }
}

@Composable
private fun doneSubtitle(
    state: RegistrationUiState,
    isWaitlisted: Boolean,
): String? =
    when {
        isWaitlisted -> stringResource(R.string.reg_done_waitlist_sub)
        state.form.role == RegistrationRoleChoice.Anywhere ->
            if (state.detail.event.kind == EventKind.Camp) {
                stringResource(R.string.reg_done_camp_sub)
            } else {
                stringResource(R.string.reg_done_team_anywhere)
            }
        state.form.role is RegistrationRoleChoice.Team ->
            state.selectedTeam?.let { stringResource(R.string.reg_done_team, it.name) }
        else -> null
    }

@Composable
private fun DoneTripCard(
    event: Event,
    isWaitlisted: Boolean,
) {
    val colors = CrossdriveTheme.colors
    val extras = CrossdriveTheme.extras
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.card)
    val metaLine = listOfNotNull(event.dateRangeLabel, event.place).joinToString(" · ")
    val chipText =
        stringResource(
            if (isWaitlisted) R.string.reg_done_status_waitlist else R.string.reg_done_status_confirm,
        )

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(spacing.hairline, colors.border, shape)
                .semantics(mergeDescendants = true) {},
    ) {
        if (!event.heroImageUrl.isNullOrBlank()) {
            AsyncImage(
                model = event.heroImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(sizes.doneTripHeroHeight),
            )
        } else {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(sizes.doneTripHeroHeight)
                        .background(colors.surfacePressed),
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            modifier = Modifier.fillMaxWidth().padding(spacing.md),
        ) {
            Text(
                text = event.title,
                style = typography.headline,
                color = colors.labelPrimary,
            )
            Text(
                text = metaLine,
                style = typography.subheadline,
                color = colors.labelSecondary,
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .defaultMinSize(minHeight = sizes.chipMinHeight)
                        .clip(RoundedCornerShape(radius.pill))
                        .background(extras.harvestSoft)
                        .padding(horizontal = spacing.sm, vertical = spacing.xxs),
            ) {
                Text(
                    text = chipText,
                    style = typography.footnoteEmphasized,
                    color = extras.onHarvestSoft,
                )
            }
        }
    }
}

@Composable
private fun DonePermitCard(guardianName: String) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val trimmed = guardianName.trim()

    DoneInfoCard {
        Text(
            text = stringResource(R.string.reg_done_permit_title),
            style = typography.headline,
            color = colors.labelPrimary,
        )
        Text(
            text =
                if (trimmed.isNotEmpty()) {
                    stringResource(R.string.reg_done_permit_named, trimmed)
                } else {
                    stringResource(R.string.reg_done_permit)
                },
            style = typography.subheadline,
            color = colors.labelSecondary,
        )
    }
}

@Composable
private fun DoneChatCard(messengerName: String) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val trimmed = messengerName.trim()

    DoneInfoCard {
        Text(
            text = stringResource(R.string.reg_done_chat_title),
            style = typography.headline,
            color = colors.labelPrimary,
        )
        Text(
            text =
                if (trimmed.isNotEmpty()) {
                    stringResource(R.string.reg_done_chat_named, trimmed)
                } else {
                    stringResource(R.string.reg_done_chat_unnamed)
                },
            style = typography.subheadline,
            color = colors.labelSecondary,
        )
    }
}

@Composable
private fun DoneInfoCard(content: @Composable () -> Unit) {
    val colors = CrossdriveTheme.colors
    val spacing = CrossdriveTheme.spacing
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.locationCard)

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(spacing.hairline, colors.border, shape)
                .padding(spacing.md),
    ) {
        content()
    }
}

@Composable
private fun DonePaySection(
    fee: Money,
    dueDateLabel: String,
    onSeeHowToPay: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
        modifier = Modifier.fillMaxWidth().padding(top = spacing.tiny),
    ) {
        Text(
            text = stringResource(R.string.reg_done_pay_heading, fee.formatted, dueDateLabel),
            style = typography.headline,
            color = colors.labelPrimary,
        )
        Text(
            text = stringResource(R.string.reg_done_pay_body),
            style = typography.subheadline,
            color = colors.labelSecondary,
        )
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier
                    .defaultMinSize(minHeight = sizes.minTouchTarget)
                    .clip(RoundedCornerShape(radius.control))
                    .clickable(role = Role.Button, onClick = onSeeHowToPay),
        ) {
            Text(
                text = stringResource(R.string.reg_done_see_pay),
                style = typography.footnoteEmphasized,
                color = colors.accent,
            )
        }
    }
}
