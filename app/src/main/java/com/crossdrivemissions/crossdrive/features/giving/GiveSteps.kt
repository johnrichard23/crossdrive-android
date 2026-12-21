package com.crossdrivemissions.crossdrive.features.giving

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDDateStamp
import com.crossdrivemissions.crossdrive.models.Gift
import com.crossdrivemissions.crossdrive.models.GiftFrequency
import com.crossdrivemissions.crossdrive.models.MinistryFund
import com.crossdrivemissions.crossdrive.models.MinistryKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.Pledge
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
internal fun GiveAmountStep(
    state: GiveUiState,
    onSelectFrequency: (GiftFrequency) -> Unit,
    onChoosePreset: (Int) -> Unit,
    onCustomAmount: (String) -> Boolean,
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }
    val minimumText = remember { Money(GiveUiState.MINIMUM_PESOS * 100L).formatted }

    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.give_your_gift),
            style = CrossdriveTheme.typography.title1,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.give_disclaimer),
            style = CrossdriveTheme.typography.subheadline,
            color = CrossdriveTheme.colors.labelSecondary,
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            GiftFrequency.entries.forEachIndexed { index, freq ->
                val label =
                    when (freq) {
                        GiftFrequency.Once -> stringResource(R.string.give_freq_once)
                        GiftFrequency.Monthly -> stringResource(R.string.give_freq_monthly)
                        GiftFrequency.Yearly -> stringResource(R.string.give_freq_yearly)
                    }
                SegmentedButton(
                    selected = state.frequency == freq,
                    enabled = !state.isSending,
                    onClick = { onSelectFrequency(freq) },
                    shape = SegmentedButtonDefaults.itemShape(index, GiftFrequency.entries.size),
                    label = { Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = state.gift.amount.formatted,
                style = CrossdriveTheme.typography.largeTitle,
                color = CrossdriveTheme.colors.labelPrimary,
            )
            when (state.frequency) {
                GiftFrequency.Monthly -> stringResource(R.string.give_label_month)
                GiftFrequency.Yearly -> stringResource(R.string.give_label_year)
                GiftFrequency.Once -> null
            }?.let { period ->
                Text(
                    text = period,
                    style = CrossdriveTheme.typography.headline,
                    color = CrossdriveTheme.colors.labelSecondary,
                    modifier = Modifier.padding(bottom = CrossdriveTheme.spacing.xxs),
                )
            }
            Box(modifier = Modifier.weight(1f))
            TextButton(
                onClick = {
                    customText = ""
                    showCustomDialog = true
                },
                enabled = !state.isSending,
                modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.give_change),
                    style = CrossdriveTheme.typography.buttonLabel,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
        GivePresetChips(
            presets = state.presets,
            selectedPesos = state.pesos,
            enabled = !state.isSending,
            onChoosePreset = onChoosePreset,
        )
        if (state.ministry.kind == MinistryKind.School) {
            state.ministry.fund?.let { fund ->
                GiveSchoolImpactCard(state = state, fund = fund)
            }
        }
    }

    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text(text = stringResource(R.string.give_your_gift)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs)) {
                    Text(
                        text = stringResource(R.string.give_amount_from, minimumText),
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.labelSecondary,
                    )
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it },
                        singleLine = true,
                        placeholder = { Text(text = stringResource(R.string.give_amount_hint)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCustomAmount(customText)
                        showCustomDialog = false
                    },
                ) {
                    Text(text = stringResource(R.string.give_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text(text = stringResource(R.string.give_cancel))
                }
            },
        )
    }
}

@Composable
private fun GivePresetChips(
    presets: List<Int>,
    selectedPesos: Int,
    enabled: Boolean,
    onChoosePreset: (Int) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
        modifier = Modifier.fillMaxWidth(),
    ) {
        presets.forEach { pesos ->
            val isSelected = selectedPesos == pesos
            val bg = if (isSelected) CrossdriveTheme.colors.labelPrimary else CrossdriveTheme.colors.surface
            val fg = if (isSelected) CrossdriveTheme.colors.background else CrossdriveTheme.colors.labelPrimary
            val border = if (isSelected) bg else CrossdriveTheme.colors.separator
            Surface(
                color = bg,
                shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
                border = BorderStroke(CrossdriveTheme.spacing.hairline, border),
                modifier =
                    Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                        .clip(RoundedCornerShape(CrossdriveTheme.radius.pill))
                        .clickable(
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onChoosePreset(pesos) },
                        ).semantics { selected = isSelected },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = Gift(GiftFrequency.Once, pesos).amount.formatted,
                        style = CrossdriveTheme.typography.footnoteEmphasized,
                        color = fg,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun GiveSchoolImpactCard(
    state: GiveUiState,
    fund: MinistryFund,
) {
    val raised = fund.raised
    val goal = fund.goal
    val progress =
        if (raised != null && goal != null && goal.amountMinor > 0L) {
            (raised.amountMinor.toFloat() / goal.amountMinor.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    val shareText =
        when (state.schoolShare) {
            SchoolShare.Part -> stringResource(R.string.give_share_part)
            SchoolShare.One -> stringResource(R.string.give_share_one)
            SchoolShare.MoreThanOne -> stringResource(R.string.give_share_more)
            null -> null
        }

    Surface(
        color = CrossdriveTheme.colors.surface,
        shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
            modifier = Modifier.fillMaxWidth().padding(CrossdriveTheme.spacing.cardTopPadding),
        ) {
            Text(
                text =
                    stringResource(
                        if (state.coversWholeKid) R.string.give_school_whole else R.string.give_school_part,
                    ),
                style = CrossdriveTheme.typography.footnoteEmphasized,
                color = CrossdriveTheme.colors.labelPrimary,
            )
            LinearProgressIndicator(
                progress = { progress },
                color = CrossdriveTheme.colors.accent,
                trackColor = CrossdriveTheme.extras.meterTrack,
                modifier = Modifier.fillMaxWidth().height(CrossdriveTheme.sizes.ministryFundProgressHeight),
            )
            if (raised != null && goal != null) {
                Text(
                    text = stringResource(R.string.give_raised_of, raised.formatted, goal.formatted),
                    style = CrossdriveTheme.typography.footnote,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
            if (shareText != null) {
                val line =
                    if (state.frequency == GiftFrequency.Monthly) {
                        stringResource(
                            R.string.give_year_line_monthly,
                            state.gift.amount.formatted,
                            state.yearTotalMoney.formatted,
                            shareText,
                        )
                    } else {
                        stringResource(R.string.give_year_line_other, state.yearTotalMoney.formatted, shareText)
                    }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
                ) {
                    CDDateStamp(text = stringResource(R.string.give_your_gift))
                    Text(
                        text = line,
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.labelSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun GivePledgeStep(
    state: GiveUiState,
    onCopy: (String) -> Unit,
    onToggleRemind: (Boolean) -> Unit,
) {
    val saved = state.savedGift
    val isOnce = saved.frequency == GiftFrequency.Once
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight)) {
            Text(
                text = stringResource(if (isOnce) R.string.give_send_once_title else R.string.give_send_first_title),
                style = CrossdriveTheme.typography.title1,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text =
                    stringResource(
                        if (isOnce) R.string.give_pledge_lead_once else R.string.give_pledge_lead_recurring,
                        saved.amount.formatted,
                    ),
                style = CrossdriveTheme.typography.callout,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
        state.pledge?.let { pledge ->
            GivePledgeSlip(
                pledge = pledge,
                amountFormatted = saved.amount.formatted,
                paysByBank = state.paysByBank,
                onCopy = onCopy,
            )
        }
        if (saved.frequency == GiftFrequency.Monthly) {
            Surface(
                color = CrossdriveTheme.colors.surface,
                shape = RoundedCornerShape(CrossdriveTheme.sizes.tripChipRadius),
                border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = CrossdriveTheme.spacing.cardTopPadding,
                                vertical = CrossdriveTheme.spacing.xs,
                            ),
                ) {
                    Text(
                        text = stringResource(R.string.give_remind_monthly),
                        style = CrossdriveTheme.typography.callout,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                    Switch(
                        checked = state.remindMonthly,
                        enabled = !state.isSending,
                        onCheckedChange = onToggleRemind,
                    )
                }
            }
        }
    }
}

@Composable
private fun GivePledgeSlip(
    pledge: Pledge,
    amountFormatted: String,
    paysByBank: Boolean,
    onCopy: (String) -> Unit,
) {
    val shape = RoundedCornerShape(CrossdriveTheme.radius.card)
    val bank = pledge.bank
    Surface(
        color = CrossdriveTheme.colors.surface,
        shape = shape,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = Modifier.fillMaxWidth().clip(shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(CrossdriveTheme.extras.brandSoft)
                        .padding(
                            horizontal = CrossdriveTheme.spacing.md,
                            vertical = CrossdriveTheme.spacing.sm,
                        ),
            ) {
                Text(
                    text = stringResource(R.string.give_your_reference),
                    style = CrossdriveTheme.typography.subheadline,
                    color = CrossdriveTheme.extras.onBrandSoft,
                )
                SelectionContainer {
                    Text(
                        text = pledge.reference,
                        style = CrossdriveTheme.typography.title2,
                        color = CrossdriveTheme.extras.onBrandSoft,
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.md)) {
                if (paysByBank && bank != null) {
                    GiveSlipRow(
                        number = 1,
                        title = stringResource(R.string.give_step_send_bank, amountFormatted),
                        detail =
                            stringResource(
                                R.string.give_step_send_bank_detail,
                                bank.name,
                                bank.account,
                                pledge.accountName,
                            ),
                        copyValue = bank.account,
                        onCopy = onCopy,
                    )
                } else {
                    GiveSlipRow(
                        number = 1,
                        title = stringResource(R.string.give_step_send_gcash, amountFormatted),
                        detail =
                            stringResource(
                                R.string.give_step_send_gcash_detail,
                                pledge.gcashNumber,
                                pledge.accountName,
                            ),
                        copyValue = pledge.gcashNumber,
                        onCopy = onCopy,
                    )
                }
                HorizontalDivider(color = CrossdriveTheme.colors.separator)
                GiveSlipRow(
                    number = 2,
                    title = stringResource(R.string.give_step_reference, pledge.reference),
                    detail = stringResource(R.string.give_step_reference_detail),
                    copyValue = pledge.reference,
                    onCopy = onCopy,
                )
                HorizontalDivider(color = CrossdriveTheme.colors.separator)
                GiveSlipRow(
                    number = 3,
                    title = stringResource(R.string.give_step_confirm),
                    detail = stringResource(R.string.give_step_confirm_detail),
                    copyValue = null,
                    onCopy = onCopy,
                )
            }
        }
    }
}

@Composable
private fun GiveSlipRow(
    number: Int,
    title: String,
    detail: String,
    copyValue: String?,
    onCopy: (String) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier = Modifier.fillMaxWidth().padding(vertical = CrossdriveTheme.spacing.sm),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(CrossdriveTheme.sizes.giveStepNumberSize)
                    .clip(CircleShape)
                    .background(CrossdriveTheme.colors.labelPrimary)
                    .clearAndSetSemantics {},
        ) {
            Text(
                text = number.toString(),
                style = CrossdriveTheme.typography.footnoteEmphasized,
                color = CrossdriveTheme.colors.background,
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
            modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {},
        ) {
            Text(
                text = title,
                style = CrossdriveTheme.typography.callout,
                color = CrossdriveTheme.colors.labelPrimary,
            )
            Text(
                text = detail,
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
        if (copyValue != null) {
            TextButton(
                onClick = { onCopy(copyValue) },
                modifier = Modifier.defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.give_copy),
                    style = CrossdriveTheme.typography.buttonLabel,
                    color = CrossdriveTheme.colors.accent,
                )
            }
        }
    }
}

@Composable
internal fun GiveThanksStep(
    state: GiveUiState,
    userName: String?,
) {
    val firstName = userName?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.takeIf { it.isNotEmpty() }
    val title =
        if (firstName != null) {
            stringResource(R.string.give_thanks_name, firstName)
        } else {
            stringResource(R.string.give_thanks_plain)
        }
    val saved = state.savedGift
    val isOnce = saved.frequency == GiftFrequency.Once
    val message =
        when {
            state.ministry.kind == MinistryKind.School && isOnce ->
                stringResource(R.string.give_thanks_school_once, saved.amount.formatted)
            state.ministry.kind == MinistryKind.School ->
                stringResource(R.string.give_thanks_school_recurring, saved.amount.formatted)
            else ->
                stringResource(R.string.give_thanks_ministry, saved.amount.formatted, state.ministry.name)
        }
    val waitingText =
        stringResource(
            if (isOnce) R.string.give_waiting_once else R.string.give_waiting_first,
            saved.amount.formatted,
        )

    Column(modifier = Modifier.fillMaxWidth()) {
        val heroUrl = state.ministry.imageUrl
        if (heroUrl != null) {
            AsyncImage(
                model = heroUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(CrossdriveTheme.sizes.giveHeroHeight),
            )
        } else {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(CrossdriveTheme.sizes.giveHeroHeight)
                        .background(CrossdriveTheme.extras.pineBand),
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CrossdriveTheme.spacing.screenMargin)
                    .padding(top = CrossdriveTheme.spacing.xl, bottom = CrossdriveTheme.spacing.xl),
        ) {
            Text(
                text = title,
                style = CrossdriveTheme.typography.largeTitle,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = message,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelPrimary,
            )
            Text(
                text = stringResource(R.string.pray_request_author),
                style = CrossdriveTheme.typography.headline,
                color = CrossdriveTheme.colors.labelPrimary,
            )
            Surface(
                color = CrossdriveTheme.extras.harvestSoft,
                shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
                    modifier = Modifier.padding(CrossdriveTheme.spacing.sm),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(CrossdriveTheme.sizes.giveWaitingDotSize)
                                .clip(CircleShape)
                                .background(CrossdriveTheme.extras.harvest),
                    )
                    Text(
                        text = waitingText,
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.extras.onHarvestSoft,
                    )
                }
            }
        }
    }
}
