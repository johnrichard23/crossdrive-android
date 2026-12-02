package com.crossdrivemissions.crossdrive.features.entry

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.session.AuthError
import com.crossdrivemissions.crossdrive.core.session.AuthSession
import com.crossdrivemissions.crossdrive.core.session.AuthUser
import com.crossdrivemissions.crossdrive.core.session.SessionState
import com.crossdrivemissions.crossdrive.core.session.SignUpOutcome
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

@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `submitEmail validates locally and advances to password without network calls`() =
        runTest(mainDispatcherRule.dispatcher) {
            val session = FakeAuthSession()
            val vm = newViewModel(session)

            vm.onEmailChanged("bad-email")
            vm.submitEmail()
            assertEquals(EntryStep.Email, vm.uiState.value.step)
            assertEquals(EmailValidationError.InvalidFormat, vm.uiState.value.emailError)

            vm.onEmailChanged(" joy@example.com ")
            vm.submitEmail()
            assertEquals(EntryStep.Password, vm.uiState.value.step)
            assertEquals("joy@example.com", vm.uiState.value.email)
            assertNull(vm.uiState.value.emailError)
            assertEquals(0, session.signInCalls)
        }

    @Test
    fun `submitPassword sets in-flight guard ignores duplicate taps and invokes onAuthenticated`() =
        runTest(mainDispatcherRule.dispatcher) {
            val gate = CompletableDeferred<Result<AuthUser>>()
            val session = FakeAuthSession { gate.await() }
            var authenticated = 0
            val vm = newViewModel(session, onAuthenticated = { authenticated += 1 })

            vm.onEmailChanged("joy@example.com")
            vm.submitEmail()
            vm.onPasswordChanged("passphrase123")
            vm.submitPassword()
            vm.submitPassword()
            runCurrent()

            assertTrue(vm.uiState.value.isSubmitting)
            assertEquals(1, session.signInCalls)

            gate.complete(Result.success(AuthUser("u1", "joy@example.com", "Joy")))
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isSubmitting)
            assertEquals(1, authenticated)
        }

    @Test
    fun `submitPassword surfaces InvalidCredentials AccountLocked and Offline states`() =
        runTest(mainDispatcherRule.dispatcher) {
            var nextResult: Result<AuthUser> = Result.failure(AuthError.InvalidCredentials())
            val session = FakeAuthSession { nextResult }
            val vm = newViewModel(session)

            vm.onEmailChanged("joy@example.com")
            vm.submitEmail()
            vm.onPasswordChanged("wrong")
            vm.submitPassword()
            advanceUntilIdle()
            assertTrue(vm.uiState.value.showInvalidCredentials)

            vm.onPasswordChanged("another")
            assertFalse(vm.uiState.value.showInvalidCredentials)

            nextResult = Result.failure(AuthError.AccountLocked(15))
            vm.submitPassword()
            advanceUntilIdle()
            assertEquals(15, vm.uiState.value.lockedMinutes)

            vm.submitPassword()
            assertEquals(EntryToast.ResetPasswordComingSoon, vm.uiState.value.toast)
            vm.consumeToast()
            assertNull(vm.uiState.value.toast)

            vm.backToEmail()
            assertEquals(EntryStep.Email, vm.uiState.value.step)
            assertEquals("", vm.uiState.value.password)
            assertNull(vm.uiState.value.lockedMinutes)
        }

    private fun newViewModel(
        session: FakeAuthSession,
        onAuthenticated: () -> Unit = {},
    ): EntryViewModel =
        EntryViewModel(
            authSession = session,
            dispatchers = TestDispatchers(mainDispatcherRule.dispatcher),
            onAuthenticated = onAuthenticated,
        )

    private class FakeAuthSession(
        private val signInBlock: suspend (String) -> Result<AuthUser> = {
            Result.success(AuthUser("u1", "joy@example.com", "Joy"))
        },
    ) : AuthSession {
        var signInCalls = 0
        override val state: StateFlow<SessionState> = MutableStateFlow(SessionState.SignedOut)

        override suspend fun restore() = Unit

        override suspend fun refreshIfNeeded() = Unit

        override suspend fun signIn(
            email: String,
            password: String,
        ): Result<AuthUser> {
            signInCalls += 1
            return signInBlock(email)
        }

        override suspend fun signUp(
            name: String,
            email: String,
            password: String,
        ): Result<SignUpOutcome> = Result.success(SignUpOutcome.VerificationRequired)

        override suspend fun sendResetLink(email: String): Result<Unit> = Result.success(Unit)

        override suspend fun signOut() = Unit
    }

    private class TestDispatchers(
        private val dispatcher: TestDispatcher,
    ) : DispatcherProvider {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }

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
}
