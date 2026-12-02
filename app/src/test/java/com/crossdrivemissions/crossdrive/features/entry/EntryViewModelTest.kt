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

            vm.onAction(EntryAction.EmailChanged("bad-email"))
            vm.onAction(EntryAction.SubmitEmail)
            assertEquals(EntryStep.Email, vm.uiState.value.step)
            assertEquals(EmailValidationError.InvalidFormat, vm.uiState.value.emailError)

            vm.onAction(EntryAction.EmailChanged(" joy@example.com "))
            vm.onAction(EntryAction.SubmitEmail)
            assertEquals(EntryStep.Password, vm.uiState.value.step)
            assertEquals("joy@example.com", vm.uiState.value.email)
            assertNull(vm.uiState.value.emailError)
            assertEquals(0, session.signInCalls)
        }

    @Test
    fun `openCreateAccount rejects invalid email and accepts valid email`() =
        runTest(mainDispatcherRule.dispatcher) {
            val vm = newViewModel(FakeAuthSession())

            vm.onAction(EntryAction.OpenCreateAccount)
            assertEquals(EntryStep.Email, vm.uiState.value.step)
            assertEquals(EmailValidationError.Empty, vm.uiState.value.emailError)

            vm.onAction(EntryAction.EmailChanged("not-an-email"))
            vm.onAction(EntryAction.OpenCreateAccount)
            assertEquals(EntryStep.Email, vm.uiState.value.step)
            assertEquals(EmailValidationError.InvalidFormat, vm.uiState.value.emailError)

            vm.onAction(EntryAction.EmailChanged(" joy@example.com "))
            vm.onAction(EntryAction.OpenCreateAccount)
            assertEquals(EntryStep.CreateAccount, vm.uiState.value.step)
            assertEquals("joy@example.com", vm.uiState.value.email)
        }

    @Test
    fun `submitPassword sets in-flight guard ignores duplicate taps and invokes onAuthenticated`() =
        runTest(mainDispatcherRule.dispatcher) {
            val gate = CompletableDeferred<Result<AuthUser>>()
            val session = FakeAuthSession(signInBlock = { _, _ -> gate.await() })
            var authenticated = 0
            val vm = newViewModel(session, onAuthenticated = { authenticated += 1 })

            vm.onAction(EntryAction.EmailChanged("joy@example.com"))
            vm.onAction(EntryAction.SubmitEmail)
            vm.onAction(EntryAction.PasswordChanged("passphrase123"))
            vm.onAction(EntryAction.SubmitPassword)
            vm.onAction(EntryAction.SubmitPassword)
            runCurrent()

            assertTrue(vm.uiState.value.isSubmitting)
            assertEquals(1, session.signInCalls)

            gate.complete(Result.success(AuthUser("u1", "joy@example.com", "Joy")))
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isSubmitting)
            assertEquals(1, authenticated)
        }

    @Test
    fun `submitPassword surfaces InvalidCredentials AccountLocked and opens reset when locked`() =
        runTest(mainDispatcherRule.dispatcher) {
            var nextResult: Result<AuthUser> = Result.failure(AuthError.InvalidCredentials())
            val session = FakeAuthSession(signInBlock = { _, _ -> nextResult })
            val vm = newViewModel(session)

            vm.onAction(EntryAction.EmailChanged("joy@example.com"))
            vm.onAction(EntryAction.SubmitEmail)
            vm.onAction(EntryAction.PasswordChanged("wrong"))
            vm.onAction(EntryAction.SubmitPassword)
            advanceUntilIdle()
            assertTrue(vm.uiState.value.showInvalidCredentials)

            vm.onAction(EntryAction.PasswordChanged("another"))
            assertFalse(vm.uiState.value.showInvalidCredentials)

            nextResult = Result.failure(AuthError.AccountLocked(15))
            vm.onAction(EntryAction.SubmitPassword)
            advanceUntilIdle()
            assertEquals(15, vm.uiState.value.lockedMinutes)

            vm.onAction(EntryAction.SubmitPassword)
            assertEquals(EntryStep.ResetPassword, vm.uiState.value.step)
            assertEquals("joy@example.com", vm.uiState.value.resetEmail)

            vm.onAction(EntryAction.BackToEmail)
            assertEquals(EntryStep.Email, vm.uiState.value.step)
            assertEquals("", vm.uiState.value.password)
            assertNull(vm.uiState.value.lockedMinutes)
        }

    @Test
    fun `create account updates password length counter live and enforces all fields`() =
        runTest(mainDispatcherRule.dispatcher) {
            val vm = newViewModel(FakeAuthSession())

            vm.onAction(EntryAction.EmailChanged("joy@example.com"))
            vm.onAction(EntryAction.OpenCreateAccount)
            vm.onAction(EntryAction.PasswordChanged("short"))
            vm.onAction(EntryAction.SubmitCreateAccount)

            assertEquals(NameValidationError.Empty, vm.uiState.value.nameError)
            assertEquals(PasswordValidationError.TooShort(5), vm.uiState.value.passwordError)
            assertTrue(vm.uiState.value.privacyError)

            vm.onAction(EntryAction.PasswordChanged("short6"))
            assertEquals(PasswordValidationError.TooShort(6), vm.uiState.value.passwordError)

            vm.onAction(EntryAction.PasswordChanged("longenough"))
            assertNull(vm.uiState.value.passwordError)
        }

    @Test
    fun `create account guards double tap sends hasAgreed clears password and uses sendVerificationLink`() =
        runTest(mainDispatcherRule.dispatcher) {
            val gate = CompletableDeferred<Result<SignUpOutcome>>()
            val session = FakeAuthSession(signUpBlock = { gate.await() })
            val vm = newViewModel(session)

            vm.onAction(EntryAction.EmailChanged("joy@example.com"))
            vm.onAction(EntryAction.OpenCreateAccount)
            vm.onAction(EntryAction.NameChanged("Joy Bañares"))
            vm.onAction(EntryAction.PasswordChanged("correct horse"))
            vm.onAction(EntryAction.TogglePrivacyAgreement)
            vm.onAction(EntryAction.SubmitCreateAccount)
            vm.onAction(EntryAction.SubmitCreateAccount)
            runCurrent()

            assertTrue(vm.uiState.value.isSubmitting)
            assertEquals(1, session.signUpCalls)
            assertEquals(true, session.lastHasAgreed)

            gate.complete(Result.success(SignUpOutcome.VerificationRequired))
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isSubmitting)
            assertEquals(EntryStep.CheckEmail, vm.uiState.value.step)
            assertEquals("", vm.uiState.value.password)

            vm.onAction(EntryAction.ResendVerification)
            advanceUntilIdle()
            assertEquals(1, session.signUpCalls)
            assertEquals(1, session.resendCalls)
            assertEquals(EntryToast.VerificationResent, vm.uiState.value.toast)
        }

    @Test
    fun `create account handles Offline and ServerError cleanly`() =
        runTest(mainDispatcherRule.dispatcher) {
            var nextSignUp: Result<SignUpOutcome> = Result.failure(AuthError.Offline())
            val vm = newViewModel(FakeAuthSession(signUpBlock = { nextSignUp }))

            vm.onAction(EntryAction.EmailChanged("joy@example.com"))
            vm.onAction(EntryAction.OpenCreateAccount)
            vm.onAction(EntryAction.NameChanged("Joy"))
            vm.onAction(EntryAction.PasswordChanged("correct horse"))
            vm.onAction(EntryAction.TogglePrivacyAgreement)
            vm.onAction(EntryAction.SubmitCreateAccount)
            advanceUntilIdle()
            assertTrue(vm.uiState.value.isOffline)

            vm.setOffline(false)
            nextSignUp = Result.failure(AuthError.ServerError())
            vm.onAction(EntryAction.SubmitCreateAccount)
            advanceUntilIdle()
            assertEquals(EntryToast.ServerError, vm.uiState.value.toast)
        }

    @Test
    fun `resumeAfterVerification stays quiet while unverified and signs in when verified`() =
        runTest(mainDispatcherRule.dispatcher) {
            var signInOutcome: Result<AuthUser> = Result.failure(AuthError.InvalidCredentials())
            val session =
                FakeAuthSession(
                    signInBlock = { _, _ -> signInOutcome },
                    signUpBlock = { Result.success(SignUpOutcome.VerificationRequired) },
                )
            var authenticated = 0
            val vm = newViewModel(session, onAuthenticated = { authenticated += 1 })

            vm.onAction(EntryAction.EmailChanged("joy@example.com"))
            vm.onAction(EntryAction.OpenCreateAccount)
            vm.onAction(EntryAction.NameChanged("Joy"))
            vm.onAction(EntryAction.PasswordChanged("correct horse"))
            vm.onAction(EntryAction.TogglePrivacyAgreement)
            vm.onAction(EntryAction.SubmitCreateAccount)
            advanceUntilIdle()

            vm.onAction(EntryAction.ResumeAfterVerification)
            advanceUntilIdle()
            assertEquals(EntryStep.CheckEmail, vm.uiState.value.step)
            assertFalse(vm.uiState.value.showInvalidCredentials)
            assertNull(vm.uiState.value.toast)
            assertEquals(0, authenticated)

            signInOutcome = Result.success(AuthUser("u1", "joy@example.com", "Joy"))
            vm.onAction(EntryAction.ResumeAfterVerification)
            advanceUntilIdle()
            assertEquals(1, authenticated)
        }

    @Test
    fun `forgot password guards double tap sets inline notice handles errors and routes BackToSignIn`() =
        runTest(mainDispatcherRule.dispatcher) {
            val gate = CompletableDeferred<Result<Unit>>()
            val session = FakeAuthSession(resetBlock = { gate.await() })
            val vm = newViewModel(session)

            vm.onAction(EntryAction.EmailChanged("joy@example.com"))
            vm.onAction(EntryAction.SubmitEmail)
            vm.onAction(EntryAction.OpenForgotPassword)
            assertEquals(EntryStep.ResetPassword, vm.uiState.value.step)
            assertEquals("joy@example.com", vm.uiState.value.resetEmail)

            vm.onAction(EntryAction.ResetEmailChanged("bad"))
            vm.onAction(EntryAction.SubmitResetPassword)
            assertEquals(EmailValidationError.InvalidFormat, vm.uiState.value.resetEmailError)
            assertEquals(0, session.resetCalls)

            vm.onAction(EntryAction.ResetEmailChanged("joy@example.com"))
            vm.onAction(EntryAction.SubmitResetPassword)
            vm.onAction(EntryAction.SubmitResetPassword)
            runCurrent()
            assertTrue(vm.uiState.value.isSubmitting)
            assertEquals(1, session.resetCalls)

            gate.complete(Result.success(Unit))
            advanceUntilIdle()
            assertEquals(EntryStep.ResetPassword, vm.uiState.value.step)
            assertEquals("joy@example.com", vm.uiState.value.resetNoticeEmail)

            vm.onAction(EntryAction.ResetEmailChanged("other@example.com"))
            assertNull(vm.uiState.value.resetNoticeEmail)

            vm.onAction(EntryAction.BackToSignIn)
            assertEquals(EntryStep.Password, vm.uiState.value.step)

            vm.onAction(EntryAction.EmailChanged(""))
            vm.onAction(EntryAction.OpenForgotPassword)
            vm.onAction(EntryAction.BackToSignIn)
            assertEquals(EntryStep.Email, vm.uiState.value.step)
        }

    @Test
    fun `forgot password maps Offline and ServerError`() =
        runTest(mainDispatcherRule.dispatcher) {
            var nextReset: Result<Unit> = Result.failure(AuthError.Offline())
            val vm = newViewModel(FakeAuthSession(resetBlock = { nextReset }))

            vm.onAction(EntryAction.EmailChanged("joy@example.com"))
            vm.onAction(EntryAction.SubmitEmail)
            vm.onAction(EntryAction.OpenForgotPassword)
            vm.onAction(EntryAction.SubmitResetPassword)
            advanceUntilIdle()
            assertTrue(vm.uiState.value.isOffline)

            vm.setOffline(false)
            nextReset = Result.failure(AuthError.ServerError())
            vm.onAction(EntryAction.SubmitResetPassword)
            advanceUntilIdle()
            assertEquals(EntryToast.ServerError, vm.uiState.value.toast)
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
        private val signInBlock: suspend (String, String) -> Result<AuthUser> = { email, _ ->
            Result.success(AuthUser("u1", email, "Joy"))
        },
        private val signUpBlock: suspend () -> Result<SignUpOutcome> = {
            Result.success(SignUpOutcome.VerificationRequired)
        },
        private val resendBlock: suspend () -> Result<Unit> = { Result.success(Unit) },
        private val resetBlock: suspend () -> Result<Unit> = { Result.success(Unit) },
    ) : AuthSession {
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
