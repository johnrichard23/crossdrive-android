package com.crossdrivemissions.crossdrive.core.session

import com.crossdrivemissions.crossdrive.networking.AccountApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BetterAuthSessionTest {
    @Test
    fun `social signIn stores the session and signs the user in`() =
        runTest {
            val store = InMemorySecretStore()
            val api =
                FakeAccountApi(
                    socialBlock = { AuthResult(token = "tok-g", user = AuthUser("u1", "joy@example.com", "Joy")) },
                )
            val session = BetterAuthSession(accountApi = api, secretStore = store)

            val result = session.signIn(SocialCredential(provider = SocialProvider.Google, token = "id-1"))

            assertTrue(result.isSuccess)
            assertEquals("tok-g", session.accessToken())
            assertEquals(SessionState.SignedIn(AuthUser("u1", "joy@example.com", "Joy")), session.state.value)
        }

    @Test
    fun `a session write cut off after the token never restores the previous user`() =
        runTest {
            val store = InMemorySecretStore(failPutFor = "auth_session_user")
            store.seed("auth_session_token", "tok-old")
            store.seed("auth_session_user", """{"id":"u0","email":"old@example.com","name":"Old"}""")
            val api =
                FakeAccountApi(
                    socialBlock = { AuthResult(token = "tok-new", user = AuthUser("u1", "joy@example.com", "Joy")) },
                )

            runCatching {
                BetterAuthSession(accountApi = api, secretStore = store)
                    .signIn(SocialCredential(provider = SocialProvider.Google, token = "id-1"))
            }
            val coldStart = BetterAuthSession(accountApi = api, secretStore = store)
            coldStart.restore()

            assertEquals(SessionState.SignedOut, coldStart.state.value)
        }

    @Test
    fun `signIn stores token and user locally and restore keeps offline user signed in`() =
        runTest {
            val store = InMemorySecretStore()
            val api =
                FakeAccountApi(
                    signInBlock = { email, _ ->
                        AuthResult(token = "tok-1", user = AuthUser("u1", email, "Joy"))
                    },
                )
            val session = BetterAuthSession(accountApi = api, secretStore = store)

            val result = session.signIn("joy@example.com", "passphrase123")
            assertTrue(result.isSuccess)
            assertTrue(session.state.value is SessionState.SignedIn)

            val coldStartSession =
                BetterAuthSession(
                    accountApi = FakeAccountApi(getSessionBlock = { throw AuthError.Offline() }),
                    secretStore = store,
                )
            coldStartSession.restore()
            coldStartSession.refreshIfNeeded()

            val restored = coldStartSession.state.value as SessionState.SignedIn
            assertEquals("joy@example.com", restored.user.email)
        }

    @Test
    fun `refreshIfNeeded signs out and wipes secrets when server returns null session`() =
        runTest {
            val store = InMemorySecretStore()
            val session =
                BetterAuthSession(
                    accountApi =
                        FakeAccountApi(
                            signInBlock = { email, _ ->
                                AuthResult(token = "tok-1", user = AuthUser("u1", email, "Joy"))
                            },
                            getSessionBlock = { null },
                        ),
                    secretStore = store,
                )

            session.signIn("joy@example.com", "passphrase123")
            session.refreshIfNeeded()

            assertEquals(SessionState.SignedOut, session.state.value)
            assertTrue(store.isEmpty)
        }

    @Test
    fun `signOut wipes SecretStore even when server signOut fails`() =
        runTest {
            val store = InMemorySecretStore()
            val session =
                BetterAuthSession(
                    accountApi =
                        FakeAccountApi(
                            signInBlock = { email, _ ->
                                AuthResult(token = "tok-1", user = AuthUser("u1", email, "Joy"))
                            },
                            signOutBlock = { throw AuthError.Offline() },
                        ),
                    secretStore = store,
                )

            session.signIn("joy@example.com", "passphrase123")
            session.signOut()

            assertEquals(SessionState.SignedOut, session.state.value)
            assertNull(store.get("auth_session_token"))
            assertTrue(store.isEmpty)
        }

    private class InMemorySecretStore(
        private val failPutFor: String? = null,
    ) : SecretStore {
        private val map = linkedMapOf<String, String>()

        fun seed(
            key: String,
            value: String,
        ) {
            map[key] = value
        }
        val isEmpty: Boolean
            get() = map.isEmpty()

        override suspend fun get(key: String): String? = map[key]

        override suspend fun put(
            key: String,
            value: String,
        ) {
            check(key != failPutFor) { "write failed" }
            map[key] = value
        }

        override suspend fun remove(key: String) {
            map.remove(key)
        }

        override suspend fun clear() {
            map.clear()
        }
    }

    private class FakeAccountApi(
        private val signInBlock: suspend (String, String) -> AuthResult = { _, _ ->
            throw AuthError.ServerError()
        },
        private val getSessionBlock: suspend (String) -> AuthUser? = { null },
        private val signOutBlock: suspend (String) -> Unit = {},
        private val socialBlock: suspend (SocialCredential) -> AuthResult = { throw AuthError.ServerError() },
    ) : AccountApi {
        override suspend fun signInSocial(credential: SocialCredential): AuthResult = socialBlock(credential)

        override suspend fun signIn(
            email: String,
            password: String,
        ): AuthResult = signInBlock(email, password)

        override suspend fun signUp(
            name: String,
            email: String,
            password: String,
            hasAgreed: Boolean,
        ): SignUpResult = SignUpResult.VerificationRequired

        override suspend fun sendVerificationLink(email: String) = Unit

        override suspend fun sendResetLink(email: String) = Unit

        override suspend fun getSession(token: String): AuthUser? = getSessionBlock(token)

        override suspend fun signOut(token: String) = signOutBlock(token)
    }
}
