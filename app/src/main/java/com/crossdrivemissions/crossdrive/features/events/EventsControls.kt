package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val CHEVRON_DOWN_DEGREES = 90f
private const val CHIP_PRESSED_SCALE = 0.97f

@Composable
internal fun EventsScopePicker(
    selectedScope: EventsScope,
    onSelectScope: (EventsScope) -> Unit,
    modifier: Modifier = Modifier,
) {
    val useMenu = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    if (useMenu) {
        EventsScopeMenu(
            selectedScope = selectedScope,
            onSelectScope = onSelectScope,
            modifier = modifier,
        )
    } else {
        EventsScopeSegmentedBar(
            selectedScope = selectedScope,
            onSelectScope = onSelectScope,
            modifier = modifier,
        )
    }
}

@Composable
private fun EventsScopeMenu(
    selectedScope: EventsScope,
    onSelectScope: (EventsScope) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val pickerLabel = stringResource(R.string.events_scope_picker_label)
    val currentTitle = scopeTitle(selectedScope)
    Box(modifier = modifier) {
        Surface(
            onClick = { menuExpanded = true },
            shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
            color = CrossdriveTheme.colors.surfacePressed,
            modifier =
                Modifier
                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$pickerLabel, $currentTitle"
                    },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                modifier =
                    Modifier.padding(
                        horizontal = CrossdriveTheme.spacing.chipHorizontal,
                        vertical = CrossdriveTheme.spacing.sm,
                    ),
            ) {
                Text(
                    text = currentTitle,
                    style = CrossdriveTheme.typography.bodyEmphasized,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                CDIconView(
                    icon = CDIcon.ChevronRight,
                    contentDescription = null,
                    tint = CrossdriveTheme.colors.labelPrimary,
                    modifier =
                        Modifier
                            .size(CrossdriveTheme.sizes.iconMeta)
                            .rotate(CHEVRON_DOWN_DEGREES),
                )
            }
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            EventsScope.entries.forEach { scope ->
                DropdownMenuItem(
                    text = { Text(text = scopeTitle(scope), style = CrossdriveTheme.typography.body) },
                    onClick = {
                        menuExpanded = false
                        onSelectScope(scope)
                    },
                )
            }
        }
    }
}

@Composable
private fun EventsScopeSegmentedBar(
    selectedScope: EventsScope,
    onSelectScope: (EventsScope) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
        color = CrossdriveTheme.colors.surfacePressed,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xxs),
            modifier = Modifier.fillMaxWidth().padding(CrossdriveTheme.spacing.xxs),
        ) {
            EventsScope.entries.forEach { scope ->
                val isSelected = scope == selectedScope
                Surface(
                    onClick = { onSelectScope(scope) },
                    shape = RoundedCornerShape(CrossdriveTheme.radius.pill),
                    color = if (isSelected) CrossdriveTheme.colors.surface else Color.Transparent,
                    modifier =
                        Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                            .semantics { selected = isSelected },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = scopeTitle(scope),
                            style =
                                if (isSelected) {
                                    CrossdriveTheme.typography.footnoteEmphasized
                                } else {
                                    CrossdriveTheme.typography.footnote
                                },
                            color =
                                if (isSelected) {
                                    CrossdriveTheme.colors.labelPrimary
                                } else {
                                    CrossdriveTheme.colors.labelSecondary
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun EventsFilterChips(
    selectedKind: EventKind?,
    onSelectKind: (EventKind?) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
        contentPadding = PaddingValues(horizontal = CrossdriveTheme.spacing.screenMargin),
        modifier = Modifier.fillMaxWidth(),
    ) {
        item {
            FilterChipButton(
                label = stringResource(R.string.events_filter_all),
                isSelected = selectedKind == null,
                onClick = { onSelectKind(null) },
            )
        }
        items(EventKind.entries) { kind ->
            FilterChipButton(
                label =
                    when (kind) {
                        EventKind.Trip -> stringResource(R.string.events_filter_trips)
                        EventKind.Camp -> stringResource(R.string.events_filter_camps)
                    },
                isSelected = selectedKind == kind,
                onClick = { onSelectKind(kind) },
            )
        }
    }
}

@Composable
private fun FilterChipButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) CHIP_PRESSED_SCALE else 1f,
        animationSpec = CrossdriveTheme.motion.pressSpec(),
        label = "filterChipScale",
    )
    val pillShape = RoundedCornerShape(CrossdriveTheme.radius.pill)
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = pillShape,
        color = if (isSelected) CrossdriveTheme.colors.labelPrimary else CrossdriveTheme.colors.surface,
        border =
            if (isSelected) {
                null
            } else {
                BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator)
            },
        modifier =
            Modifier
                .defaultMinSize(
                    minWidth = CrossdriveTheme.sizes.minTouchTarget,
                    minHeight = CrossdriveTheme.sizes.minTouchTarget,
                ).graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.semantics { selected = isSelected },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.chipHorizontal),
        ) {
            Text(
                text = label,
                style =
                    if (isSelected) {
                        CrossdriveTheme.typography.footnoteEmphasized
                    } else {
                        CrossdriveTheme.typography.subheadline
                    },
                color =
                    if (isSelected) {
                        CrossdriveTheme.colors.background
                    } else {
                        CrossdriveTheme.colors.labelPrimary
                    },
            )
        }
    }
}

@Composable
private fun scopeTitle(scope: EventsScope): String =
    when (scope) {
        EventsScope.Upcoming -> stringResource(R.string.events_scope_upcoming)
        EventsScope.Mine -> stringResource(R.string.events_scope_mine)
    }
