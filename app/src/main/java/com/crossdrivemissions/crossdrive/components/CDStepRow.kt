package com.crossdrivemissions.crossdrive.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f

@Composable
fun CDStepRow(
    titles: List<String>,
    currentIndex: Int,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    if (titles.isEmpty()) return
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val showLabels = LocalDensity.current.fontScale < ACCESSIBILITY_FONT_SCALE
    val safeIndex = currentIndex.coerceIn(0, titles.lastIndex)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = accessibilityLabel },
    ) {
        if (titles.size > 1) {
            CDStepLine(stepCount = titles.size, activeIndex = safeIndex)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            titles.forEachIndexed { index, title ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.tiny),
                    modifier = Modifier.weight(1f),
                ) {
                    CDStepDot(
                        number = index + 1,
                        isCompleted = index < safeIndex,
                        isCurrent = index == safeIndex,
                    )
                    if (showLabels) {
                        val labelColor =
                            when {
                                index < safeIndex -> colors.accent
                                index == safeIndex -> colors.labelPrimary
                                else -> colors.labelSecondary
                            }
                        val labelStyle =
                            if (index <= safeIndex) {
                                typography.caption1.copy(fontWeight = FontWeight.SemiBold)
                            } else {
                                typography.caption1
                            }
                        Text(
                            text = title,
                            style = labelStyle,
                            color = labelColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CDStepLine(
    stepCount: Int,
    activeIndex: Int,
) {
    val colors = CrossdriveTheme.colors
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes
    val trackColor = colors.border
    val activeColor = colors.accent
    val linePx = with(LocalDensity.current) { spacing.stepLineThickness.toPx() }
    val dotPx = with(LocalDensity.current) { sizes.stepDotSize.toPx() }

    Canvas(modifier = Modifier.fillMaxWidth().height(sizes.stepDotSize)) {
        val slotWidth = size.width / stepCount
        val startX = slotWidth / 2f
        val endX = size.width - slotWidth / 2f
        val centerY = dotPx / 2f
        drawLine(
            color = trackColor,
            start = Offset(startX, centerY),
            end = Offset(endX, centerY),
            strokeWidth = linePx,
        )
        val progressEnd = startX + slotWidth * activeIndex
        if (progressEnd > startX) {
            drawLine(
                color = activeColor,
                start = Offset(startX, centerY),
                end = Offset(progressEnd, centerY),
                strokeWidth = linePx,
            )
        }
    }
}

@Composable
private fun CDStepDot(
    number: Int,
    isCompleted: Boolean,
    isCurrent: Boolean,
) {
    val colors = CrossdriveTheme.colors
    val typography = CrossdriveTheme.typography
    val spacing = CrossdriveTheme.spacing
    val sizes = CrossdriveTheme.sizes

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(sizes.stepDotSize)
                .clip(CircleShape)
                .background(if (isCompleted || isCurrent) colors.accent else colors.background)
                .then(
                    if (!isCompleted && !isCurrent) {
                        Modifier.border(spacing.stepDotBorder, colors.border, CircleShape)
                    } else {
                        Modifier
                    },
                ),
    ) {
        if (isCompleted) {
            Icon(
                painter = painterResource(R.drawable.ic_cd_check),
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(sizes.iconMeta),
            )
        } else {
            Text(
                text = number.toString(),
                style = typography.footnote.copy(fontWeight = FontWeight.SemiBold),
                color = if (isCurrent) colors.onAccent else colors.labelSecondary,
            )
        }
    }
}
