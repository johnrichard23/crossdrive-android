package com.crossdrivemissions.crossdrive.core

import com.crossdrivemissions.crossdrive.app.AppFeatures
import com.crossdrivemissions.crossdrive.app.AppFlow
import com.crossdrivemissions.crossdrive.app.AuthMode
import com.crossdrivemissions.crossdrive.app.OnboardingPlacement
import com.crossdrivemissions.crossdrive.core.session.AuthUser
import com.crossdrivemissions.crossdrive.core.session.SessionState
import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchRouterTest {
    private data class Case(
        val name: String,
        val auth: AuthMode,
        val onboarding: Boolean,
        val placement: OnboardingPlacement,
        val session: SessionState,
        val onboardingDone: Boolean,
        val expected: AppFlow,
    )

    @Test
    fun `flow resolves every authentication onboarding and session combination`() {
        for (c in routerCases()) {
            val actual =
                LaunchRouter.flow(
                    features = AppFeatures(c.auth, c.onboarding, c.placement),
                    session = c.session,
                    onboardingDone = c.onboardingDone,
                )
            assertEquals(c.name, c.expected, actual)
        }
    }

    private fun routerCases(): List<Case> {
        val before = OnboardingPlacement.BeforeSignIn
        val after = OnboardingPlacement.AfterSignIn
        val out = SessionState.SignedOut
        val signedIn = SessionState.SignedIn(AuthUser("u1", "joy@example.com", "Joy"))
        val opt = AuthMode.Optional
        val req = AuthMode.Required
        val none = AuthMode.None
        return listOf(
            Case("guest optional first launch", opt, true, after, out, false, AppFlow.Onboarding),
            Case("guest optional onboarding done", opt, true, after, out, true, AppFlow.Main),
            Case("signed-in optional first launch", opt, true, after, signedIn, false, AppFlow.Onboarding),
            Case("optional onboarding off", opt, false, after, out, false, AppFlow.Main),
            Case("none first launch", none, true, before, out, false, AppFlow.Onboarding),
            Case("none onboarding done", none, true, before, out, true, AppFlow.Main),
            Case("required signed-out afterSignIn", req, true, after, out, false, AppFlow.Auth),
            Case("required signed-out beforeSignIn", req, true, before, out, false, AppFlow.Onboarding),
            Case("required signed-out onboarding done", req, true, before, out, true, AppFlow.Auth),
            Case("required signed-in onboarding pending", req, true, after, signedIn, false, AppFlow.Onboarding),
            Case("required signed-in onboarding done", req, true, after, signedIn, true, AppFlow.Main),
        )
    }
}
