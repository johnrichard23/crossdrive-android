package com.crossdrivemissions.crossdrive.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.crossdrivemissions.crossdrive.R
import com.crossdrivemissions.crossdrive.components.CDLanes
import com.crossdrivemissions.crossdrive.components.CDStatePanel
import com.crossdrivemissions.crossdrive.components.DataStateUi
import com.crossdrivemissions.crossdrive.features.main.MainTabScreen
import com.crossdrivemissions.crossdrive.theme.CrossdriveTheme

@Composable
fun RootScreen(
    coordinator: AppCoordinator,
    modifier: Modifier = Modifier,
) {
    val state by coordinator.uiState.collectAsStateWithLifecycle()

    CrossdriveTheme {
        Surface(
            color = CrossdriveTheme.colors.background,
            modifier = modifier.fillMaxSize(),
        ) {
            when (state.flow) {
                AppFlow.Launching -> CDStatePanel(state = DataStateUi.Loading)
                AppFlow.Onboarding ->
                    OnboardingFoundationShell(
                        onContinue = coordinator::completeOnboarding,
                    )
                AppFlow.Auth ->
                    CDStatePanel(
                        state =
                            DataStateUi.Empty(
                                title = stringResource(R.string.auth_placeholder_title),
                                body = stringResource(R.string.auth_placeholder_body),
                            ),
                    )
                AppFlow.Main ->
                    MainTabScreen(
                        selectedTab = state.selectedTab,
                        onSelectTab = coordinator::selectTab,
                        isOffline = state.isOffline,
                        resetToken = state.mainResetToken,
                        tabPopRootCounter = state.tabPopRootCounter,
                    )
            }
        }
    }
}

@Composable
internal fun OnboardingFoundationShell(
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(CrossdriveTheme.spacing.screenMargin),
    ) {
        Spacer(modifier = Modifier.height(CrossdriveTheme.spacing.xl))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CrossdriveTheme.spacing.md),
        ) {
            CDLanes()
            Text(
                text = stringResource(R.string.onboarding_placeholder_title),
                style = CrossdriveTheme.typography.title1,
                color = CrossdriveTheme.colors.labelPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.onboarding_placeholder_body),
                style = CrossdriveTheme.typography.body,
                color = CrossdriveTheme.colors.labelSecondary,
                textAlign = TextAlign.Center,
            )
        }
        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(CrossdriveTheme.radius.button),
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = CrossdriveTheme.colors.accent,
                    contentColor = CrossdriveTheme.colors.onAccent,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = CrossdriveTheme.sizes.primaryButtonHeight),
        ) {
            Text(
                text = stringResource(R.string.onboarding_continue),
                style = CrossdriveTheme.typography.buttonLabel,
            )
        }
    }
}

@Preview(name = "Onboarding Shell Light")
@Composable
private fun OnboardingShellPreview() {
    CrossdriveTheme(darkTheme = false) {
        Surface(color = CrossdriveTheme.colors.background) {
            OnboardingFoundationShell(onContinue = {})
        }
    }
}
