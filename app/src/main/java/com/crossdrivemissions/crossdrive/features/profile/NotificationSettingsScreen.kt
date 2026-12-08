package com.crossdrivemissions.crossdrive.features.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDIcon
import com.crossdrivemissions.crossdrive.components.CDIconView
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

/**
 * Profile > Notifications screen (matches iOS NotificationSettingsView.swift).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    notificationsEnabled: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.profile_notifications),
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
        },
        containerColor = CrossdriveTheme.colors.background,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(
                        horizontal = CrossdriveTheme.spacing.screenMargin,
                        vertical = CrossdriveTheme.spacing.md,
                    ),
        ) {
            Surface(
                shape = RoundedCornerShape(CrossdriveTheme.radius.card),
                color = CrossdriveTheme.colors.surface,
                border =
                    BorderStroke(
                        CrossdriveTheme.spacing.hairline,
                        CrossdriveTheme.colors.separator,
                    ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.sm),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget)
                                .padding(
                                    horizontal = CrossdriveTheme.spacing.cardTopPadding,
                                    vertical = CrossdriveTheme.spacing.sm,
                                ).semantics(mergeDescendants = true) {},
                    ) {
                        CDIconView(
                            icon = CDIcon.Bell,
                            contentDescription = null,
                            tint = CrossdriveTheme.colors.labelSecondary,
                            modifier = Modifier.size(CrossdriveTheme.sizes.iconRow),
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.tiny),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text =
                                    stringResource(
                                        if (notificationsEnabled) {
                                            R.string.profile_notifications_on
                                        } else {
                                            R.string.profile_notifications_off
                                        },
                                    ),
                                style = CrossdriveTheme.typography.body,
                                color = CrossdriveTheme.colors.labelPrimary,
                            )
                            if (!notificationsEnabled) {
                                Text(
                                    text = stringResource(R.string.profile_notifications_off_body),
                                    style = CrossdriveTheme.typography.subheadline,
                                    color = CrossdriveTheme.colors.labelSecondary,
                                )
                            }
                        }
                    }
                    if (!notificationsEnabled) {
                        HorizontalDivider(color = CrossdriveTheme.colors.surfacePressed)
                        TextButton(
                            onClick = onOpenSettings,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.minTouchTarget),
                        ) {
                            Text(
                                text = stringResource(R.string.profile_open_settings),
                                style = CrossdriveTheme.typography.buttonLabel,
                                color = CrossdriveTheme.colors.accent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Notifications On")
@Composable
private fun NotificationsOnPreview() {
    CrossdriveTheme(darkTheme = false) {
        NotificationSettingsScreen(
            notificationsEnabled = true,
            onBack = {},
            onOpenSettings = {},
        )
    }
}

@Preview(name = "Notifications Off Dark")
@Composable
private fun NotificationsOffDarkPreview() {
    CrossdriveTheme(darkTheme = true) {
        NotificationSettingsScreen(
            notificationsEnabled = false,
            onBack = {},
            onOpenSettings = {},
        )
    }
}
