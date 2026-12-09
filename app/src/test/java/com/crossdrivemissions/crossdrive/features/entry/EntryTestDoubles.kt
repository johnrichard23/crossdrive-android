package com.crossdrivemissions.crossdrive.features.entry

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.session.AuthError
import com.crossdrivemissions.crossdrive.core.session.AuthSession
import com.crossdrivemissions.crossdrive.core.session.AuthUser
import com.crossdrivemissions.crossdrive.core.session.SessionState
import com.crossdrivemissions.crossdrive.core.session.SignUpOutcome
import com.crossdrivemissions.crossdrive.core.session.SocialCredential
import com.crossdrivemissions.crossdrive.core.session.SocialProvider
import com.crossdrivemissions.crossdrive.core.session.SocialSignInError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description


internal fun newViewModel(
    mainDispatcherRule: MainDispatcherRule,
    session: FakeAuthSession,
    onAuthenticated: () -> Unit = {},
): EntryViewModel =
    EntryViewModel(
        authSession = session,
        dispatchers = TestDispatchers(mainDispatcherRule.dispatcher),
        onAuthenticated = onAuthenticated,
    )

internal class FakeAuthSession(
    private val signInBlock: suspend (String, String) -> Result<AuthUser> = { email, _ ->
        Result.success(AuthUser("u1", email, "Joy"))
    },
    private val signUpBlock: suspend () -> Result<SignUpOutcome> = {
        Result.success(SignUpOutcome.VerificationRequired)
    },
    private val resendBlock: suspend () -> Result<Unit> = { Result.success(Unit) },
    private val resetBlock: suspend () -> Result<Unit> = { Result.success(Unit) },
    private val socialBlock: suspend () -> Result<AuthUser> = {
        Result.success(AuthUser("u1", "joy@example.com", "Joy"))
    },
) : AuthSession {
    val socialCredentials = mutableListOf<SocialCredential>()

    override suspend fun signIn(credential: SocialCredential): Result<AuthUser> {
        socialCredentials += credential
        return socialBlock()
    }

    var signInCalls = 0
    var signUpCalls = 0
    var resendCalls = 0
    var resetCalls = 0
    var lastHasAgreed: Boolean? = null
    override val state: StateFlow<SessionState> = MutableStateFlow(SessionState.SignedOut)

    override suspend fun restore() = Unit

    override suspend fun refreshIfNeeded() = Unit

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<AuthUser> {
        signInCalls += 1
        return signInBlock(email, password)
    }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
        hasAgreed: Boolean,
    ): Result<SignUpOutcome> {
        signUpCalls += 1
        lastHasAgreed = hasAgreed
        return signUpBlock()
    }

    override suspend fun sendVerificationLink(email: String): Result<Unit> {
        resendCalls += 1
        return resendBlock()
    }

    override suspend fun sendResetLink(email: String): Result<Unit> {
        resetCalls += 1
        return resetBlock()
    }

    override suspend fun signOut() = Unit
}

internal class TestDispatchers(
    private val dispatcher: TestDispatcher,
) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
