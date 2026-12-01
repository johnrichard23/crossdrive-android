package com.crossdrivemissions.crossdrive.app

enum class AuthMode {
    None,
    Optional,
    Required,
}

enum class OnboardingPlacement {
    BeforeSignIn,
    AfterSignIn,
}

data class AppFeatures(
    val authentication: AuthMode = AuthMode.Optional,
    val onboarding: Boolean = true,
    val onboardingPlacement: OnboardingPlacement = OnboardingPlacement.AfterSignIn,
)
