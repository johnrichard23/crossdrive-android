package com.crossdrivemissions.crossdrive.features.ministries

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.MinistryKind
import com.crossdrivemissions.crossdrive.models.MinistrySection
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

private const val ACCESSIBILITY_FONT_SCALE = 1.5f

/**
 * Guest-first Ministries tab screen matching iOS MinistriesView.swift and S34-Ministries.dc.html.
 */
@Composable
fun MinistriesScreen(
    state: MinistriesUiState,
    onSelectKind: (MinistryKind?) -> Unit,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    onOpenMinistry: ((String) -> Unit)? = null,
    onGive: ((Ministry) -> Unit)? = null,
    toastMessage: String? = null,
    onDismissToast: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val message = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissToast()
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(CrossdriveTheme.colors.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.tab_ministries),
                style = CrossdriveTheme.typography.largeTitle,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier =
                    Modifier
                        .padding(
                            start = CrossdriveTheme.spacing.screenMargin,
                            end = CrossdriveTheme.spacing.screenMargin,
                            top = CrossdriveTheme.spacing.xs,
                            bottom = CrossdriveTheme.spacing.sm,
                        ).semantics { heading() },
            )
            MinistriesBody(
                state = state,
                onSelectKind = onSelectKind,
                onRetry = onRetry,
                onOpenMinistry = onOpenMinistry,
                onGive = onGive,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(CrossdriveTheme.spacing.screenMargin),
        )
    }
}

@Composable
private fun MinistriesBody(
    state: MinistriesUiState,
    onSelectKind: (MinistryKind?) -> Unit,
    onRetry: (() -> Unit)?,
    onOpenMinistry: ((String) -> Unit)?,
    onGive: ((Ministry) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    when (val loadState = state.loadState) {
        LoadState.Loading -> MinistriesSkeleton(modifier = modifier)
        LoadState.Offline ->
            CDStatePanel(
                state =
                    DataStateUi.Offline(
                        title = stringResource(R.string.state_offline_title),
                        body = stringResource(R.string.state_offline_body),
                        retryLabel = onRetry?.let { stringResource(R.string.state_error_retry) },
                        onRetry = onRetry,
                    ),
                modifier = modifier,
            )
        is LoadState.Failed ->
            CDStatePanel(
                state =
                    DataStateUi.Error(
                        title = stringResource(R.string.ministries_error_title),
                        body = stringResource(R.string.ministries_error_body),
                        retryLabel = stringResource(R.string.state_error_retry),
                        onRetry = onRetry ?: {},
                    ),
                modifier = modifier,
            )
        is LoadState.Loaded ->
            if (loadState.value.isEmpty()) {
                CDStatePanel(
                    state =
                        DataStateUi.Empty(
                            title = stringResource(R.string.ministries_empty_title),
                            body = stringResource(R.string.ministries_empty_body),
                        ),
                    modifier = modifier,
                )
            } else {
                MinistriesLoadedList(
                    state = state,
                    onSelectKind = onSelectKind,
                    onOpenMinistry = onOpenMinistry,
                    onGive = onGive,
                    modifier = modifier,
                )
            }
    }
}

@Composable
private fun MinistriesLoadedList(
    state: MinistriesUiState,
    onSelectKind: (MinistryKind?) -> Unit,
    onOpenMinistry: ((String) -> Unit)?,
    onGive: ((Ministry) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = CrossdriveTheme.spacing.groupGap),
    ) {
        if (state.kinds.size > 1) {
            MinistriesFilterChips(
                kinds = state.kinds,
                selectedKind = state.effectiveKind,
                onSelectKind = onSelectKind,
            )
        }
        state.sections.forEach { section ->
            MinistrySectionBlock(
                section = section,
                onOpenMinistry = onOpenMinistry,
                onGive = onGive,
            )
        }
    }
}

@Composable
private fun MinistriesFilterChips(
    kinds: List<MinistryKind>,
    selectedKind: MinistryKind?,
    onSelectKind: (MinistryKind?) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.xs),
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = CrossdriveTheme.spacing.screenMargin),
    ) {
        MinistryFilterChip(
            label = stringResource(R.string.ministries_all),
            isSelected = selectedKind == null,
            onClick = { onSelectKind(null) },
        )
        kinds.forEach { kind ->
            MinistryFilterChip(
                label = ministryKindTitle(kind),
                isSelected = selectedKind == kind,
                onClick = { onSelectKind(kind) },
            )
        }
    }
}

@Composable
private fun MinistryFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val chipShape = RoundedCornerShape(CrossdriveTheme.radius.pill)
    Surface(
        onClick = onClick,
        shape = chipShape,
        color = if (isSelected) CrossdriveTheme.colors.labelPrimary else CrossdriveTheme.colors.surface,
        border =
            if (isSelected) {
                null
            } else {
                BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator)
            },
        modifier =
            Modifier
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                .semantics { selected = isSelected },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier.padding(
                    horizontal = CrossdriveTheme.spacing.chipHorizontal,
                    vertical = CrossdriveTheme.spacing.xs,
                ),
        ) {
            Text(
                text = label,
                style =
                    if (isSelected) {
                        CrossdriveTheme.typography.subheadline.copy(fontWeight = FontWeight.SemiBold)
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
private fun MinistrySectionBlock(
    section: MinistrySection,
    onOpenMinistry: ((String) -> Unit)?,
    onGive: ((Ministry) -> Unit)?,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
        modifier = Modifier.fillMaxWidth().padding(top = CrossdriveTheme.spacing.sm),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
            modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.screenMargin),
        ) {
            Text(
                text = ministryKindTitle(section.kind),
                style = CrossdriveTheme.typography.title2,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            ministrySectionSubtitle(section)?.let { subtitle ->
                Text(
                    text = subtitle,
                    style = CrossdriveTheme.typography.subheadline,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
        }
        when (section.kind) {
            MinistryKind.School ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                    modifier = Modifier.padding(horizontal = CrossdriveTheme.spacing.screenMargin),
                ) {
                    section.ministries.forEach { ministry ->
                        MinistryFundCard(
                            ministry = ministry,
                            onClick = onOpenMinistry?.let { open -> { open(ministry.id) } },
                            onGive = onGive?.let { give -> { give(ministry) } },
                        )
                    }
                }
            MinistryKind.Skill -> {
                val skillWidth =
                    if (LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE) {
                        CrossdriveTheme.sizes.ministrySkillCardWidthLarge
                    } else {
                        CrossdriveTheme.sizes.ministrySkillCardWidth
                    }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                    contentPadding = PaddingValues(horizontal = CrossdriveTheme.spacing.screenMargin),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(section.ministries, key = { it.id }) { ministry ->
                        MinistrySkillCard(
                            ministry = ministry,
                            onClick = onOpenMinistry?.let { open -> { open(ministry.id) } },
                            modifier = Modifier.width(skillWidth),
                        )
                    }
                }
            }
            MinistryKind.BibleStudy, MinistryKind.Other ->
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                    contentPadding = PaddingValues(horizontal = CrossdriveTheme.spacing.screenMargin),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(section.ministries, key = { it.id }) { ministry ->
                        MinistryCommunityCard(
                            ministry = ministry,
                            onClick = onOpenMinistry?.let { open -> { open(ministry.id) } },
                            modifier = Modifier.width(CrossdriveTheme.sizes.ministryCommunityCardWidth),
                        )
                    }
                }
        }
    }
}

@Composable
private fun ministryKindTitle(kind: MinistryKind): String =
    when (kind) {
        MinistryKind.BibleStudy -> stringResource(R.string.ministries_kind_bible_study)
        MinistryKind.School -> stringResource(R.string.ministries_kind_school)
        MinistryKind.Skill -> stringResource(R.string.ministries_kind_skill)
        MinistryKind.Other -> stringResource(R.string.ministries_kind_other)
    }

@Composable
private fun ministrySectionSubtitle(section: MinistrySection): String? =
    when (section.kind) {
        MinistryKind.BibleStudy ->
            if (section.ministries.size > 1) {
                section.sharedSchedule?.let { schedule ->
                    stringResource(
                        R.string.ministries_bible_study_subtitle_schedule,
                        schedule,
                        section.ministries.size,
                    )
                } ?: stringResource(
                    R.string.ministries_bible_study_subtitle_places,
                    section.ministries.size,
                )
            } else {
                null
            }
        MinistryKind.Skill -> stringResource(R.string.ministries_skill_subtitle)
        MinistryKind.School, MinistryKind.Other -> null
    }

@Preview(name = "Ministries Loaded Light")
@Composable
private fun MinistriesLoadedLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        MinistriesScreen(
            state = MinistriesUiState(loadState = LoadState.Loaded(MinistriesSampleData.guestMinistries)),
            onSelectKind = {},
            onRetry = {},
            onGive = {},
        )
    }
}

@Preview(name = "Ministries Loaded Dark")
@Composable
private fun MinistriesLoadedDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        MinistriesScreen(
            state = MinistriesUiState(loadState = LoadState.Loaded(MinistriesSampleData.guestMinistries)),
            onSelectKind = {},
            onRetry = {},
            onGive = {},
        )
    }
}
