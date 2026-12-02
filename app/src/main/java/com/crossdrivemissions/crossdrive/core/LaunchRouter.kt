package com.crossdrivemissions.crossdrive.core

import com.crossdrivemissions.crossdrive.app.AppFeatures
import com.crossdrivemissions.crossdrive.app.AppFlow
import com.crossdrivemissions.crossdrive.app.AuthMode
import com.crossdrivemissions.crossdrive.app.OnboardingPlacement
import com.crossdrivemissions.crossdrive.core.session.SessionState

/**
 * Pure launch router matching iOS LaunchRouter.swift (Constitution Principle I).
 */
object LaunchRouter {
    fun flow(
        features: AppFeatures,
        session: SessionState,
        onboardingDone: Boolean,
    ): AppFlow {
        val needsOnboarding = features.onboarding && !onboardingDone
        return when {
            features.authentication == AuthMode.None ||
                features.authentication == AuthMode.Optional ||
                session is SessionState.SignedIn -> {
                if (needsOnboarding) AppFlow.Onboarding else AppFlow.Main
            }

            else -> {
                if (needsOnboarding && features.onboardingPlacement == OnboardingPlacement.BeforeSignIn) {
                    AppFlow.Onboarding
                } else {
                    AppFlow.Auth
                }
            }
        }
    }
}
