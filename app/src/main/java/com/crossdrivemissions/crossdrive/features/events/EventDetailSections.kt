package com.crossdrivemissions.crossdrive.features.events

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.models.EventCover
import com.crossdrivemissions.crossdrive.models.EventLocation
import com.crossdrivemissions.crossdrive.models.EventRole
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f
private const val LOCATION_PRESSED_SCALE = 0.98f

/**
 * Section title followed by its content (matches iOS EventSection).
 * Plain on purpose so nothing pulls the eye off the words on a long detail page.
 */
@Composable
internal fun EventSection(
    title: String,
    modifier: Modifier = Modifier,
    contentSpacing: Dp = CrossdriveTheme.spacing.sm,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = CrossdriveTheme.typography.title3,
            color = CrossdriveTheme.colors.labelPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(contentSpacing),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = CrossdriveTheme.spacing.sectionContentTop),
        ) {
            content()
        }
    }
}

@Composable
internal fun EventLocationSection(
    location: EventLocation?,
    onOpenLocation: (EventLocation) -> Unit,
) {
    if (location == null) return
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) LOCATION_PRESSED_SCALE else 1f,
        animationSpec = CrossdriveTheme.motion.pressSpec(),
        label = "locationCardScale",
    )
    val openMapsLabel = stringResource(R.string.event_detail_open_maps)

    EventSection(title = stringResource(R.string.event_detail_where_title)) {
        Surface(
            onClick = { onOpenLocation(location) },
            interactionSource = interactionSource,
            shape = RoundedCornerShape(CrossdriveTheme.radius.locationCard),
            color = CrossdriveTheme.colors.surface,
            border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }.semantics(mergeDescendants = true) {
                        role = Role.Button
                        onClick(label = openMapsLabel, action = null)
                    },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                modifier = Modifier.fillMaxWidth().padding(CrossdriveTheme.spacing.md),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(CrossdriveTheme.sizes.iconBadgeSize)
                            .background(
                                color = CrossdriveTheme.extras.brandSoft,
                                shape = CircleShape,
                            ).clearAndSetSemantics {},
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(CrossdriveTheme.sizes.mapPinBadge)
                                .background(CrossdriveTheme.colors.accent, CircleShape),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(CrossdriveTheme.sizes.mapPinCore)
                                    .background(CrossdriveTheme.colors.onAccent, CircleShape),
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = location.name,
                        style = CrossdriveTheme.typography.headline,
                        color = CrossdriveTheme.colors.labelPrimary,
                    )
                    location.area?.let { area ->
                        Text(
                            text = area,
                            style = CrossdriveTheme.typography.subheadline,
                            color = CrossdriveTheme.colors.labelSecondary,
                        )
                    }
                    Text(
                        text = openMapsLabel,
                        style = CrossdriveTheme.typography.footnoteEmphasized,
                        color = CrossdriveTheme.colors.accent,
                    )
                }
                CDIconView(
                    icon = CDIcon.ChevronRight,
                    contentDescription = null,
                    tint = CrossdriveTheme.colors.labelTertiary,
                    modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
                )
            }
        }
    }
}

@Composable
internal fun EventWhySection(
    quote: String,
    background: String,
) {
    if (quote.isEmpty() && background.isEmpty()) return
    EventSection(title = stringResource(R.string.event_detail_why_title)) {
        if (quote.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Box(
                    modifier =
                        Modifier
                            .width(CrossdriveTheme.spacing.quoteBarWidth)
                            .fillMaxHeight()
                            .background(CrossdriveTheme.colors.accent)
                            .clearAndSetSemantics {},
                )
                Spacer(modifier = Modifier.width(CrossdriveTheme.spacing.sm))
                Text(
                    text = quote,
                    style = CrossdriveTheme.typography.title2,
                    color = CrossdriveTheme.colors.labelPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (background.isNotEmpty()) {
            Text(
                text = background,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
internal fun EventCoversSection(
    title: String,
    covers: List<EventCover>,
    fitsGrid: Boolean,
    notCovered: String?,
) {
    if (covers.isEmpty()) return
    val stackVertically = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    EventSection(title = title) {
        if (fitsGrid && !stackVertically) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            ) {
                covers.forEach { cover ->
                    CoverTile(
                        cover = cover,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                covers.forEach { cover ->
                    EventRow(iconKey = cover.iconKey, title = cover.name, subtitle = null)
                }
            }
        }
        if (notCovered != null) {
            val prefix = stringResource(R.string.event_detail_not_covered_prefix)
            Text(
                text =
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                            append(prefix)
                        }
                        append(" ")
                        append(notCovered)
                    },
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
        }
    }
}

@Composable
private fun CoverTile(
    cover: EventCover,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(CrossdriveTheme.radius.button)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.gridGap),
        modifier =
            modifier
                .background(CrossdriveTheme.colors.surface, shape)
                .border(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator, shape)
                .padding(vertical = CrossdriveTheme.spacing.md, horizontal = CrossdriveTheme.spacing.xs)
                .semantics(mergeDescendants = true) {},
    ) {
        EventIconBadge(key = cover.iconKey)
        Text(
            text = cover.name,
            style = CrossdriveTheme.typography.headline,
            color = CrossdriveTheme.colors.labelPrimary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun EventRolesSection(roles: List<EventRole>) {
    if (roles.isEmpty()) return
    EventSection(
        title = stringResource(R.string.event_detail_roles_title),
        contentSpacing = CrossdriveTheme.spacing.tiny,
    ) {
        roles.forEach { role ->
            EventRow(
                iconKey = role.iconKey,
                title = role.name,
                subtitle = role.summary.takeIf { it.isNotEmpty() },
            )
        }
    }
}

@Composable
private fun EventRow(
    iconKey: String?,
    title: String,
    subtitle: String?,
) {
    val stackTop = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
    Column(modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Row(
            verticalAlignment = if (stackTop) Alignment.Top else Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier = Modifier.fillMaxWidth().padding(vertical = CrossdriveTheme.spacing.cardTopPadding),
        ) {
            EventIconBadge(key = iconKey)
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = title,
                    style = CrossdriveTheme.typography.headline,
                    color = CrossdriveTheme.colors.labelPrimary,
                )
                subtitle?.let { line ->
                    Text(
                        text = line,
                        style = CrossdriveTheme.typography.subheadline,
                        color = CrossdriveTheme.colors.labelSecondary,
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = CrossdriveTheme.spacing.hairline,
            color = CrossdriveTheme.colors.separator,
        )
    }
}

@Composable
private fun EventIconBadge(key: String?) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(CrossdriveTheme.sizes.iconBadgeSize)
                .background(
                    color = CrossdriveTheme.extras.brandSoft,
                    shape = RoundedCornerShape(CrossdriveTheme.radius.button),
                ).clearAndSetSemantics {},
    ) {
        CDIconView(
            icon = EventIcon.forKey(key),
            contentDescription = null,
            tint = CrossdriveTheme.extras.onBrandSoft,
            modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
        )
    }
}

@Composable
internal fun EventBringSection(items: List<String>) {
    if (items.isEmpty()) return
    EventSection(
        title = stringResource(R.string.event_detail_bring_title),
        contentSpacing = CrossdriveTheme.spacing.tiny,
    ) {
        items.forEach { item ->
            Column(modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = CrossdriveTheme.sizes.bringRowMinHeight)
                            .padding(vertical = CrossdriveTheme.spacing.xs),
                ) {
                    CDIconView(
                        icon = CDIcon.Check,
                        contentDescription = null,
                        tint = CrossdriveTheme.colors.accent,
                        modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                    )
                    Text(
                        text = item,
                        style = CrossdriveTheme.typography.body,
                        color = CrossdriveTheme.colors.labelPrimary,
                        modifier = Modifier.weight(1f),
                    )
                }
                HorizontalDivider(
                    thickness = CrossdriveTheme.spacing.hairline,
                    color = CrossdriveTheme.colors.separator,
                )
            }
        }
    }
}

@Preview(name = "EventSections Light")
@Composable
private fun EventSectionsPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xl),
                modifier = Modifier.padding(CrossdriveTheme.spacing.md),
            ) {
                EventLocationSection(
                    location = EventLocation("Bagatao Island", "Magallanes, Sorsogon", 12.8075, 123.8761),
                    onOpenLocation = {},
                )
                EventWhySection(quote = "Many families here have not heard yet.", background = "Visited since 2023.")
            }
        }
    }
}
