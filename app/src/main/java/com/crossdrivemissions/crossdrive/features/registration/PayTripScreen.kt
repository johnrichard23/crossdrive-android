package com.crossdrivemissions.crossdrive.features.registration

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDStepRow
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.RegistrationResult
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
internal fun PayTripScreen(
    detail: EventDetail,
    registration: RegistrationResult,
    state: PayTripUiState,
    onShowAgain: () -> Unit,
    onRevealGCash: () -> Unit,
    onCopied: () -> Unit,
    onDismissToast: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val feeText = detail.event.fee?.formatted.orEmpty()
    val context = LocalContext.current

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.md),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.pay_title),
            style = typography.title1,
            color = colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )

        if (state.toast != null) {
            PayToastNote(toast = state.toast, onDismiss = onDismissToast)
        }

        PayFeeCard(
            feeText = feeText,
            eventTitle = detail.event.title,
            dueDateLabel = detail.event.feeDueDateLabel,
            progress = state.progress,
        )

        if (state.progress == PayProgress.Sent) {
            PaySentNote(
                feeText = feeText,
                showsHowToPay = state.showsHowToPay,
                onShowAgain = onShowAgain,
            )
        }

        if (state.showsHowToPay && state.progress != PayProgress.Paid) {
            val qrUrl = detail.pay?.qrUrl
            val gcash = detail.pay?.gcashNumber
            if (!qrUrl.isNullOrBlank()) {
                PayQrCard(qrUrl = qrUrl)
            }
            PayCopyCard(
                feeText = feeText,
                reference = registration.reference,
                gcashNumber = if (qrUrl.isNullOrBlank() || state.showGCash) gcash else null,
                onCopyValue = { value ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("payment", value))
                    onCopied()
                },
            )
            if (!qrUrl.isNullOrBlank() && !gcash.isNullOrBlank() && !state.showGCash) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = sizes.minTouchTarget)
                            .clip(RoundedCornerShape(radius.control))
                            .clickable(role = Role.Button, onClick = onRevealGCash),
                ) {
                    Text(
                        text = stringResource(R.string.pay_no_qr_gcash),
                        style = typography.footnoteEmphasized,
                        color = colors.accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun PayFeeCard(
    feeText: String,
    eventTitle: String,
    dueDateLabel: String,
    progress: PayProgress,
) {
    val colors = CrossdriveTheme.colors
    val extras = CrossdriveTheme.extras
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.locationCard)
    val badgeText =
        if (progress == PayProgress.Paid) {
            stringResource(R.string.pay_step_paid)
        } else {
            stringResource(R.string.pay_before_due, dueDateLabel)
        }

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
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = feeText,
                style = typography.largeTitle,
                color = colors.labelPrimary,
            )
            Text(
                text = badgeText,
                style = typography.footnoteEmphasized,
                color = extras.onHarvest,
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(radius.tag))
                        .background(extras.harvest)
                        .padding(horizontal = spacing.xs, vertical = spacing.stampVertical),
            )
        }

        Text(
            text = stringResource(R.string.pay_trip_fee_for, eventTitle),
            style = typography.footnote,
            color = colors.labelSecondary,
        )

        PayTracker(progress = progress, modifier = Modifier.padding(top = spacing.xs))
    }
}

@Composable
private fun PayTracker(
    progress: PayProgress,
    modifier: Modifier = Modifier,
) {
    val stops =
        listOf(
            PayProgress.ToPay to stringResource(R.string.pay_step_pay),
            PayProgress.Sent to stringResource(R.string.pay_step_sent),
            PayProgress.Paid to stringResource(R.string.pay_step_paid),
        )
    val activeIndex = stops.indexOfFirst { it.first == progress }.coerceAtLeast(0)
    val a11yLabel =
        stringResource(
            when (progress) {
                PayProgress.ToPay -> R.string.pay_a11y_to_pay
                PayProgress.Sent -> R.string.pay_a11y_sent
                PayProgress.Paid -> R.string.pay_a11y_paid
            },
        )

    CDStepRow(
        titles = stops.map { it.second },
        currentIndex = activeIndex,
        accessibilityLabel = a11yLabel,
        modifier = modifier,
    )
}

@Composable
private fun PaySentNote(
    feeText: String,
    showsHowToPay: Boolean,
    onShowAgain: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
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
        Text(
            text = stringResource(R.string.pay_sent_title),
            style = typography.headline,
            color = colors.labelPrimary,
        )
        Text(
            text = stringResource(R.string.pay_sent_body, feeText),
            style = typography.footnote,
            color = colors.labelSecondary,
        )
        if (!showsHowToPay) {
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier
                        .defaultMinSize(minHeight = sizes.minTouchTarget)
                        .clip(RoundedCornerShape(radius.control))
                        .clickable(role = Role.Button, onClick = onShowAgain),
            ) {
                Text(
                    text = stringResource(R.string.pay_show_again),
                    style = typography.footnoteEmphasized,
                    color = colors.accent,
                )
            }
        }
    }
}

@Composable
private fun PayQrCard(qrUrl: String) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.locationCard)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(spacing.hairline, colors.border, shape)
                .padding(spacing.md),
    ) {
        AsyncImage(
            model = qrUrl,
            contentDescription = stringResource(R.string.pay_scan_title),
            contentScale = ContentScale.Fit,
            modifier =
                Modifier
                    .size(sizes.qrCodeSize)
                    .clip(RoundedCornerShape(radius.button))
                    .background(colors.surfacePressed),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = stringResource(R.string.pay_scan_title),
                style = typography.headline,
                color = colors.labelPrimary,
            )
            Text(
                text = stringResource(R.string.pay_scan_sub),
                style = typography.footnote,
                color = colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun PayCopyCard(
    feeText: String,
    reference: String?,
    gcashNumber: String?,
    onCopyValue: (String) -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val spacing = CrossdriveTheme.spacing
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.locationCard)

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(spacing.hairline, colors.border, shape),
    ) {
        PayCopyRow(
            label = stringResource(R.string.pay_amount_label),
            value = feeText,
            onCopy = { onCopyValue(feeText) },
        )
        if (!reference.isNullOrBlank()) {
            HorizontalDivider(thickness = spacing.hairline, color = colors.separator)
            PayCopyRow(
                label = stringResource(R.string.pay_message_label),
                value = reference,
                onCopy = { onCopyValue(reference) },
            )
        }
        if (!gcashNumber.isNullOrBlank()) {
            HorizontalDivider(thickness = spacing.hairline, color = colors.separator)
            PayCopyRow(
                label = stringResource(R.string.pay_gcash_label),
                value = gcashNumber,
                onCopy = { onCopyValue(gcashNumber) },
            )
        }
    }
}

@Composable
private fun PayCopyRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = sizes.minTouchTarget)
                .padding(horizontal = spacing.md, vertical = spacing.xs),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = typography.caption1, color = colors.labelSecondary)
            Text(text = value, style = typography.headline, color = colors.labelPrimary)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .defaultMinSize(minWidth = sizes.minTouchTarget, minHeight = sizes.minTouchTarget)
                    .clip(RoundedCornerShape(radius.control))
                    .clickable(role = Role.Button, onClick = onCopy)
                    .padding(horizontal = spacing.xs),
        ) {
            Text(
                text = stringResource(R.string.pay_copy),
                style = typography.footnoteEmphasized,
                color = colors.accent,
            )
        }
    }
}

@Composable
private fun PayToastNote(
    toast: PayToast,
    onDismiss: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val text =
        when (toast) {
            PayToast.Copied -> stringResource(R.string.pay_toast_copied)
            PayToast.SendFailed -> stringResource(R.string.pay_toast_send_failed)
            PayToast.Offline -> stringResource(R.string.pay_toast_offline)
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(sizes.tripChipRadius))
                .background(colors.surfacePressed)
                .padding(start = spacing.sm, end = spacing.xs),
    ) {
        Text(
            text = text,
            style = typography.footnote,
            color = colors.labelPrimary,
            modifier = Modifier.weight(1f).padding(vertical = spacing.sm),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .defaultMinSize(minWidth = sizes.minTouchTarget, minHeight = sizes.minTouchTarget)
                    .clip(RoundedCornerShape(radius.control))
                    .clickable(role = Role.Button, onClick = onDismiss),
        ) {
            Text(
                text = stringResource(R.string.cd_dismiss),
                style = typography.footnoteEmphasized,
                color = colors.accent,
            )
        }
    }
}
