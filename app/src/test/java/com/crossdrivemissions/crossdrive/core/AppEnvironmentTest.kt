package com.crossdrivemissions.crossdrive.core

import com.crossdrivemissions.crossdrive.app.AuthMode
import com.crossdrivemissions.crossdrive.app.OnboardingPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppEnvironmentTest {
    @Test
    fun `resolve in release ignores all launch overrides and disables stub api`() {
        val overrides =
            LaunchOverrides(
                authMode = AuthMode.None,
                onboarding = false,
                onboardingPlacement = OnboardingPlacement.BeforeSignIn,
                stubApi = true,
                simulateOffline = true,
            )

        val resolved =
            AppEnvironment.resolve(
                flavor = BuildFlavor.Release,
                defaultBaseUrl = "https://api.example.com",
                defaultScheme = "crossdrive",
                overrides = overrides,
            )

        assertFalse(resolved.useStubApi)
        assertFalse(resolved.simulateOffline)
        assertEquals(AuthMode.Optional, resolved.features.authentication)
        assertTrue(resolved.features.onboarding)
        assertEquals(OnboardingPlacement.AfterSignIn, resolved.features.onboardingPlacement)
    }

    @Test
    fun `resolve in debug defaults to stub api and applies launch overrides`() {
        val overrides =
            LaunchOverrides(
                authMode = AuthMode.Required,
                onboarding = false,
                onboardingPlacement = OnboardingPlacement.BeforeSignIn,
                stubApi = false,
                simulateOffline = true,
            )

        val resolved =
            AppEnvironment.resolve(
                flavor = BuildFlavor.Debug,
                defaultBaseUrl = "https://api.dev.example.com",
                defaultScheme = "crossdrive-debug",
                overrides = overrides,
            )

        assertFalse(resolved.useStubApi)
        assertTrue(resolved.simulateOffline)
        assertEquals(AuthMode.Required, resolved.features.authentication)
        assertFalse(resolved.features.onboarding)
        assertEquals(OnboardingPlacement.BeforeSignIn, resolved.features.onboardingPlacement)
    }

    @Test
    fun `summary formats domain code and status without leaking message text`() {
        val summary = AppLog.summary(domain = "auth", code = "invalid_credentials", statusCode = 401)

        assertEquals("domain=auth code=invalid_credentials status=401", summary)
    }

    @Test
    fun `launch overrides isEmpty reflects whether any override field is set`() {
        assertTrue(LaunchOverrides().isEmpty)
        assertFalse(LaunchOverrides(stubApi = false).isEmpty)
        assertFalse(LaunchOverrides(simulateOffline = true).isEmpty)
    }
}
