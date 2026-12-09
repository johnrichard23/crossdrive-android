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


@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelSocialTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun newViewModel(
        session: FakeAuthSession,
        onAuthenticated: () -> Unit = {},
    ): EntryViewModel = newViewModel(mainDispatcherRule, session, onAuthenticated)

    private val googleCredential = SocialCredential(provider = SocialProvider.Google, token = "id-1")

    @Test
    fun `social sign-in sends the credential and calls onAuthenticated`() =
        runTest(mainDispatcherRule.dispatcher) {
            val session = FakeAuthSession()
            var authenticated = 0
            val vm = newViewModel(session, onAuthenticated = { authenticated += 1 })

            vm.onSocialSignIn { googleCredential }
            advanceUntilIdle()

            assertEquals(listOf(googleCredential), session.socialCredentials)
            assertEquals(1, authenticated)
            assertFalse(vm.uiState.value.isSubmitting)
        }

    @Test
    fun `email Continue is ignored while social sign-in is in flight`() =
        runTest(mainDispatcherRule.dispatcher) {
            val gate = CompletableDeferred<SocialCredential>()
            val vm = newViewModel(FakeAuthSession())
            vm.onAction(EntryAction.EmailChanged("joy@example.com"))
            val emailStep = vm.uiState.value.step

            vm.onSocialSignIn { gate.await() }
            runCurrent()
            vm.onAction(EntryAction.SubmitEmail)

            assertEquals(emailStep, vm.uiState.value.step)
            gate.cancel()
        }

    @Test
    fun `social sign-in ignores a second tap while the first is in flight`() =
        runTest(mainDispatcherRule.dispatcher) {
            val gate = CompletableDeferred<SocialCredential>()
            var opened = 0
            val vm = newViewModel(FakeAuthSession())

            vm.onSocialSignIn {
                opened += 1
                gate.await()
            }
            vm.onSocialSignIn {
                opened += 1
                gate.await()
            }
            runCurrent()

            assertEquals(1, opened)
            assertTrue(vm.uiState.value.isSubmitting)
        }

    @Test
    fun `closing the provider screen ends social sign-in with no message`() =
        runTest(mainDispatcherRule.dispatcher) {
            val session = FakeAuthSession()
            val vm = newViewModel(session)

            vm.onSocialSignIn { throw SocialSignInError.Cancelled() }
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isSubmitting)
            assertNull(vm.uiState.value.toast)
            assertTrue(session.socialCredentials.isEmpty())
        }

    @Test
    fun `an unexpected provider error shows the social sign-in message instead of crashing`() =
        runTest(mainDispatcherRule.dispatcher) {
            val vm = newViewModel(FakeAuthSession())

            vm.onSocialSignIn { throw IllegalStateException("sdk not ready") }
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isSubmitting)
            assertEquals(EntryToast.SocialFailed, vm.uiState.value.toast)
        }

    @Test
    fun `a rate-limited social sign-in shows the social sign-in message`() =
        runTest(mainDispatcherRule.dispatcher) {
            val locked = FakeAuthSession(socialBlock = { Result.failure(AuthError.AccountLocked(minutes = 15)) })
            val vm = newViewModel(locked)

            vm.onSocialSignIn { googleCredential }
            advanceUntilIdle()

            assertEquals(EntryToast.SocialFailed, vm.uiState.value.toast)
            assertNull(vm.uiState.value.lockedMinutes)
        }

    @Test
    fun `a failed provider or a rejected token shows the social sign-in message`() =
        runTest(mainDispatcherRule.dispatcher) {
            val vm = newViewModel(FakeAuthSession(socialBlock = { Result.failure(AuthError.InvalidCredentials()) }))

            vm.onSocialSignIn { throw SocialSignInError.Failed() }
            advanceUntilIdle()
            val providerToast = vm.uiState.value.toast
            vm.onAction(EntryAction.ConsumeToast)
            vm.onSocialSignIn { googleCredential }
            advanceUntilIdle()

            assertEquals(EntryToast.SocialFailed, providerToast)
            assertEquals(EntryToast.SocialFailed, vm.uiState.value.toast)
            assertFalse(vm.uiState.value.showInvalidCredentials)
        }
}
