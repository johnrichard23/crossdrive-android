package com.crossdrivemissions.crossdrive.features.registration

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDStepRow
import com.crossdrivemissions.crossdrive.features.events.EventIcon
import com.crossdrivemissions.crossdrive.models.RegistrationRoleChoice
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val FULL_ROLE_ALPHA = 0.7f
private const val ROLE_GRID_COLUMNS = 2

@Composable
internal fun RegistrationTopBar(
    title: String,
    backLabel: String?,
    backContentDescription: String?,
    showCancel: Boolean,
    enabled: Boolean,
    onBack: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius

    Box(
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = sizes.minTouchTarget),
    ) {
        if (backLabel != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .align(Alignment.CenterStart)
                        .defaultMinSize(
                            minWidth = sizes.minTouchTarget,
                            minHeight = sizes.minTouchTarget,
                        )
                        .clip(RoundedCornerShape(radius.control))
                        .clickable(enabled = enabled, role = Role.Button, onClick = onBack)
                        .semantics {
                            if (backContentDescription != null) {
                                contentDescription = backContentDescription
                            }
                        },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_cd_chevron_left),
                    contentDescription = null,
                    tint = if (enabled) colors.accent else colors.labelTertiary,
                )
                Text(
                    text = backLabel,
                    style = typography.bodyEmphasized,
                    color = if (enabled) colors.accent else colors.labelTertiary,
                )
            }
        }
        if (title.isNotEmpty()) {
            Text(
                text = title,
                style = typography.headline,
                color = colors.labelPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).semantics { heading() },
            )
        }
        if (showCancel) {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .defaultMinSize(
                            minWidth = sizes.minTouchTarget,
                            minHeight = sizes.minTouchTarget,
                        )
                        .clip(RoundedCornerShape(radius.control))
                        .clickable(enabled = enabled, role = Role.Button, onClick = onCancel),
            ) {
                Text(
                    text = stringResource(R.string.entry_cancel),
                    style = typography.bodyEmphasized,
                    color = if (enabled) colors.accent else colors.labelTertiary,
                )
            }
        }
    }
}

@Composable
internal fun RegistrationStepBar(
    steps: List<RegistrationStep>,
    currentIndex: Int,
    modifier: Modifier = Modifier,
) {
    val titles = steps.map { registrationStepLabel(it) }
    val safeIndex = currentIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentTitle = titles.getOrElse(safeIndex) { "" }
    val a11yLabel = stringResource(R.string.reg_step_a11y, safeIndex + 1, steps.size, currentTitle)

    CDStepRow(
        titles = titles,
        currentIndex = safeIndex,
        accessibilityLabel = a11yLabel,
        modifier = modifier,
    )
}

@Composable
internal fun RegistrationRoleStep(
    state: RegistrationUiState,
    onAction: (RegistrationAction) -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val isEnabled = state.sendState != RegistrationSendState.Sending
    val singleColumn = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE

    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(
                text = stringResource(R.string.reg_role_heading),
                style = typography.title2,
                color = colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.reg_role_subtitle),
                style = typography.subheadline,
                color = colors.labelSecondary,
            )
        }

        RoleRowCard(
            title = stringResource(R.string.reg_role_anywhere),
            subtitle = stringResource(R.string.reg_role_anywhere_sub),
            selected = state.form.role == RegistrationRoleChoice.Anywhere,
            enabled = isEnabled,
            onClick = { onAction(RegistrationAction.ChooseRole(RegistrationRoleChoice.Anywhere)) },
        )

        val roles = state.detail.roles
        if (singleColumn) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                roles.forEach { role ->
                    RoleTeamCard(
                        icon = EventIcon.forKey(role.iconKey),
                        title = role.name,
                        subtitle = role.summary,
                        slotsLabel = role.slotsLabel,
                        isFull = role.isFull,
                        selected = (state.form.role as? RegistrationRoleChoice.Team)?.id == role.id,
                        enabled = !role.isFull && isEnabled,
                        onClick = {
                            onAction(RegistrationAction.ChooseRole(RegistrationRoleChoice.Team(role.id)))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                roles.chunked(ROLE_GRID_COLUMNS).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    ) {
                        pair.forEach { role ->
                            RoleTeamCard(
                                icon = EventIcon.forKey(role.iconKey),
                                title = role.name,
                                subtitle = role.summary,
                                slotsLabel = role.slotsLabel,
                                isFull = role.isFull,
                                selected =
                                    (state.form.role as? RegistrationRoleChoice.Team)?.id == role.id,
                                enabled = !role.isFull && isEnabled,
                                onClick = {
                                    onAction(
                                        RegistrationAction.ChooseRole(
                                            RegistrationRoleChoice.Team(role.id),
                                        ),
                                    )
                                },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleRowCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes

    RoleCardContainer(
        selected = selected,
        enabled = enabled,
        isFull = false,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (selected) Modifier.padding(end = sizes.radioIndicatorSize) else Modifier),
        ) {
            RoleIconBadge(icon = CDIcon.Globe, selected = selected)
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.tiny),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = typography.headline,
                    color = colors.labelPrimary,
                )
                Text(
                    text = subtitle,
                    style = typography.footnote,
                    color = colors.labelSecondary,
                )
            }
        }
    }
}

@Composable
private fun RoleTeamCard(
    icon: CDIcon,
    title: String,
    subtitle: String,
    slotsLabel: String?,
    isFull: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes

    RoleCardContainer(
        selected = selected,
        enabled = enabled,
        isFull = isFull,
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = sizes.roleCardMinHeight),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
            modifier = Modifier.fillMaxWidth(),
        ) {
            RoleIconBadge(icon = icon, selected = selected)
            Text(
                text = title,
                style = typography.headline,
                color = colors.labelPrimary,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = typography.footnote,
                    color = colors.labelSecondary,
                )
            }
            if (slotsLabel != null) {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = slotsLabel,
                    style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isFull) colors.labelSecondary else colors.accent,
                )
            }
        }
    }
}

@Composable
private fun RoleCardContainer(
    selected: Boolean,
    enabled: Boolean,
    isFull: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = CrossdriveTheme.colors
    val extras = CrossdriveTheme.extras
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius
    val shape = RoundedCornerShape(radius.locationCard)
    val borderWidth = if (selected) sizes.fieldBorderFocused else spacing.hairline
    val borderColor = if (selected) colors.accent else colors.border
    val backgroundColor = if (selected) extras.brandSoft else colors.surface
    val fullHint = stringResource(R.string.reg_role_full_hint)

    Box(
        modifier =
            modifier
                .alpha(if (isFull) FULL_ROLE_ALPHA else 1f)
                .clip(shape)
                .background(backgroundColor)
                .border(width = borderWidth, color = borderColor, shape = shape)
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = onClick,
                )
                .then(
                    if (isFull) {
                        Modifier.semantics { stateDescription = fullHint }
                    } else {
                        Modifier
                    },
                )
                .padding(spacing.sm),
    ) {
        content()
        if (selected) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(sizes.radioIndicatorSize)
                        .clip(CircleShape)
                        .background(colors.accent),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_cd_check),
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(sizes.iconMeta),
                )
            }
        }
    }
}

@Composable
private fun RoleIconBadge(
    icon: CDIcon,
    selected: Boolean,
) {
    val colors = CrossdriveTheme.colors
    val extras = CrossdriveTheme.extras
    val sizes = CrossdriveTheme.sizes
    val radius = CrossdriveTheme.radius

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(sizes.roleIconSize)
                .clip(RoundedCornerShape(radius.goingTile))
                .background(if (selected) colors.surface else extras.brandSoft),
    ) {
        CDIconView(
            icon = icon,
            contentDescription = null,
            tint = extras.onBrandSoft,
            modifier = Modifier.size(sizes.iconRow),
        )
    }
}

@Composable
internal fun registrationStepLabel(step: RegistrationStep): String =
    when (step) {
        RegistrationStep.Role -> stringResource(R.string.reg_step_role)
        RegistrationStep.Details -> stringResource(R.string.reg_step_details)
        RegistrationStep.Waiver -> stringResource(R.string.reg_step_waiver)
        RegistrationStep.Done -> stringResource(R.string.reg_step_done)
    }
