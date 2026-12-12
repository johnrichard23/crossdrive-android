package com.crossdrivemissions.crossdrive.features.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.components.CDLogoLockup
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

internal const val CROSSDRIVE_FACEBOOK_URL = "https://www.facebook.com/profile.php?id=61555548324105"

internal object AboutVersionFormatter {
    fun cleanVersion(version: String?): String? = version?.trim()?.takeIf { it.isNotEmpty() }
}

/**
 * About CrossDrive Missions (S30-About.dc.html / iOS AboutView.swift):
 * mission statement, local church partnership, Contact & legal, Facebook, and app version.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    versionName: String?,
    onBack: () -> Unit,
    onOpenContactLegal: () -> Unit,
    onOpenFacebook: () -> Unit,
    modifier: Modifier = Modifier,
    toastMessage: String? = null,
    onDismissToast: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val message = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissToast()
    }

    val cleanVersion = AboutVersionFormatter.cleanVersion(versionName)
    val versionLine =
        if (cleanVersion != null) {
            stringResource(R.string.about_version_format, cleanVersion)
        } else {
            stringResource(R.string.about_version_fallback)
        }

    Scaffold(
        topBar = {
            ProfileSubscreenTopBar(
                title = stringResource(R.string.about_title),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = CrossdriveTheme.colors.background,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sectionSpacing),
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(
                        start = CrossdriveTheme.spacing.screenMargin,
                        end = CrossdriveTheme.spacing.screenMargin,
                        top = CrossdriveTheme.spacing.xs,
                        bottom = CrossdriveTheme.spacing.groupGap,
                    ),
        ) {
            CDLogoLockup(
                contentDescription = stringResource(R.string.app_display_name),
                modifier =
                    Modifier.size(
                        width = CrossdriveTheme.sizes.aboutLogoWidth,
                        height = CrossdriveTheme.sizes.aboutLogoHeight,
                    ),
            )
            Text(
                text = stringResource(R.string.about_headline),
                style = CrossdriveTheme.typography.title1,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.about_mission_body),
                style = CrossdriveTheme.typography.subheadline,
                color = CrossdriveTheme.colors.labelSecondary,
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tight),
                modifier = Modifier.padding(top = CrossdriveTheme.spacing.tight),
            ) {
                Text(
                    text = stringResource(R.string.about_churches_title),
                    style = CrossdriveTheme.typography.headline,
                    color = CrossdriveTheme.colors.labelPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.about_churches_body),
                    style = CrossdriveTheme.typography.body,
                    color = CrossdriveTheme.colors.labelSecondary,
                )
            }
            AboutLinksCard(
                onOpenContactLegal = onOpenContactLegal,
                onOpenFacebook = onOpenFacebook,
                modifier = Modifier.padding(top = CrossdriveTheme.spacing.sectionSpacing),
            )
            Text(
                text = versionLine,
                style = CrossdriveTheme.typography.footnote,
                color = CrossdriveTheme.colors.labelSecondary,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = CrossdriveTheme.spacing.gridGap),
            )
        }
    }
}

@Composable
private fun AboutLinksCard(
    onOpenContactLegal: () -> Unit,
    onOpenFacebook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(CrossdriveTheme.radius.card),
        color = CrossdriveTheme.colors.surface,
        border = BorderStroke(CrossdriveTheme.spacing.hairline, CrossdriveTheme.colors.separator),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AboutLinkRow(
                title = stringResource(R.string.about_contact_and_legal),
                trailingIcon = CDIcon.ChevronRight,
                onClick = onOpenContactLegal,
            )
            HorizontalDivider(color = CrossdriveTheme.colors.surfacePressed)
            val fbHint = stringResource(R.string.about_facebook_a11y_hint)
            AboutLinkRow(
                title = stringResource(R.string.about_facebook_page),
                trailingIcon = CDIcon.ArrowRight,
                onClick = onOpenFacebook,
                modifier = Modifier.semantics { stateDescription = fbHint },
            )
        }
    }
}

@Composable
internal fun AboutLinkRow(
    title: String,
    trailingIcon: CDIcon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = CrossdriveTheme.colors.surface,
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = CrossdriveTheme.sizes.profileRowMinHeight)
                .semantics(mergeDescendants = true) {},
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
            modifier =
                Modifier.padding(
                    horizontal = CrossdriveTheme.spacing.cardTopPadding,
                    vertical = CrossdriveTheme.spacing.sm,
                ),
        ) {
            Text(
                text = title,
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelPrimary,
                modifier = Modifier.weight(1f),
            )
            CDIconView(
                icon = trailingIcon,
                contentDescription = null,
                tint = CrossdriveTheme.colors.labelTertiary,
                modifier = Modifier.size(CrossdriveTheme.sizes.iconMeta),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileSubscreenTopBar(
    title: String,
    onBack: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = CrossdriveTheme.typography.headline,
                color = CrossdriveTheme.colors.labelPrimary,
            )
        },
        navigationIcon = {
            Surface(
                onClick = onBack,
                color = CrossdriveTheme.colors.background,
                modifier =
                    Modifier.defaultMinSize(
                        minWidth = CrossdriveTheme.sizes.minTouchTarget,
                        minHeight = CrossdriveTheme.sizes.minTouchTarget,
                    ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CDIconView(
                        icon = CDIcon.ChevronLeft,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = CrossdriveTheme.colors.labelPrimary,
                        modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                    )
                }
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = CrossdriveTheme.colors.background,
            ),
    )
}

@Preview(name = "About Light")
@Composable
private fun AboutScreenLightPreview() {
    CrossdriveTheme(darkTheme = false) {
        AboutScreen(
            versionName = "0.1.0",
            onBack = {},
            onOpenContactLegal = {},
            onOpenFacebook = {},
        )
    }
}

@Preview(name = "About Dark")
@Composable
private fun AboutScreenDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        AboutScreen(
            versionName = "0.1.0",
            onBack = {},
            onOpenContactLegal = {},
            onOpenFacebook = {},
        )
    }
}
