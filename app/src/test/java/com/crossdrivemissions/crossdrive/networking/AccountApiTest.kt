package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.core.session.AuthError
import com.crossdrivemissions.crossdrive.core.session.AuthUser
import com.crossdrivemissions.crossdrive.core.session.SocialCredential
import com.crossdrivemissions.crossdrive.core.session.SocialProvider
import com.crossdrivemissions.crossdrive.core.session.SignUpResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountApiTest {
    @Test
    fun `signInSocial posts the provider and id token and decodes token and user`() =
        runTest {
            var capturedRequest: HttpRequest? = null
            val api =
                RemoteAccountApi(
                    client =
                        FakeHttpClient { request ->
                            capturedRequest = request
                            HttpResponse(
                                statusCode = 200,
                                body =
                                    """{"token":"tok-g","user":""" +
                                        """{"id":"u1","email":"joy@example.com","name":"Joy"}}""",
                            )
                        },
                    origin = "https://api.example.com",
                )

            val result =
                api.signInSocial(SocialCredential(provider = SocialProvider.Google, token = "id-1", nonce = "n-1"))

            assertEquals(HttpMethod.POST, capturedRequest?.method)
            assertEquals("api/auth/sign-in/social", capturedRequest?.path)
            assertEquals(
                """{"provider":"google","idToken":{"token":"id-1","nonce":"n-1"}}""",
                capturedRequest?.body,
            )
            assertEquals("tok-g", result.token)
            assertEquals(AuthUser("u1", "joy@example.com", "Joy"), result.user)
        }

    @Test
    fun `signInSocial sends a Facebook access token in the accessToken field`() =
        runTest {
            var capturedRequest: HttpRequest? = null
            val api =
                RemoteAccountApi(
                    client =
                        FakeHttpClient { request ->
                            capturedRequest = request
                            HttpResponse(
                                statusCode = 200,
                                body =
                                    """{"token":"tok-f","user":""" +
                                        """{"id":"u1","email":"joy@example.com","name":"Joy"}}""",
                            )
                        },
                    origin = "https://api.example.com",
                )

            api.signInSocial(
                SocialCredential(provider = SocialProvider.Facebook, token = "at-1", accessToken = "at-1"),
            )

            assertEquals(
                """{"provider":"facebook","idToken":{"token":"at-1","accessToken":"at-1"}}""",
                capturedRequest?.body,
            )
        }

    @Test
    fun `signIn posts credentials with Origin header and decodes token and user`() =
        runTest {
            var capturedRequest: HttpRequest? = null
            val client =
                FakeHttpClient { request ->
                    capturedRequest = request
                    HttpResponse(
                        statusCode = 200,
                        body = """{"token":"tok-1","user":{"id":"u1","email":"joy@example.com","name":"Joy"}}""",
                    )
                }
            val api = RemoteAccountApi(client = client, origin = "https://api.example.com")

            val result = api.signIn(" joy@example.com ", "passphrase123")

            assertEquals(HttpMethod.POST, capturedRequest?.method)
            assertEquals("api/auth/sign-in/email", capturedRequest?.path)
            assertEquals("https://api.example.com", capturedRequest?.headers?.get("Origin"))
            assertEquals("tok-1", result.token)
            assertEquals("joy@example.com", result.user.email)
        }

    @Test
    fun `signIn maps 401 to InvalidCredentials 429 to AccountLocked and offline to Offline`() =
        runTest {
            val badCredsApi =
                RemoteAccountApi(
                    client = FakeHttpClient { throw NetworkError.Http(statusCode = 401) },
                    origin = "https://api.example.com",
                )
            val lockedApi =
                RemoteAccountApi(
                    client = FakeHttpClient { throw NetworkError.Http(statusCode = 429, retryAfterSeconds = 900) },
                    origin = "https://api.example.com",
                )
            val offlineApi =
                RemoteAccountApi(
                    client = FakeHttpClient { throw NetworkError.Offline() },
                    origin = "https://api.example.com",
                )

            val badCreds = runCatching { badCredsApi.signIn("joy@example.com", "wrong") }.exceptionOrNull()
            val locked = runCatching { lockedApi.signIn("locked@example.com", "passphrase") }.exceptionOrNull()
            val offline = runCatching { offlineApi.signIn("joy@example.com", "passphrase") }.exceptionOrNull()

            assertTrue(badCreds is AuthError.InvalidCredentials)
            assertTrue(locked is AuthError.AccountLocked)
            assertEquals(15, (locked as AuthError.AccountLocked).minutes)
            assertTrue(offline is AuthError.Offline)
        }

    @Test
    fun `signUp posts hasAgreed and treats 409 conflict identically to VerificationRequired`() =
        runTest {
            var capturedRequest: HttpRequest? = null
            val api =
                RemoteAccountApi(
                    client =
                        FakeHttpClient { request ->
                            capturedRequest = request
                            throw NetworkError.Http(statusCode = 409)
                        },
                    origin = "https://api.example.com",
                )

            val result = api.signUp("Joy", "joy@example.com", "passphrase123", hasAgreed = true)

            assertEquals(SignUpResult.VerificationRequired, result)
            assertTrue(capturedRequest?.body?.contains("\"hasAgreed\":true") == true)
        }

    @Test
    fun `sendVerificationLink posts trimmed email with Origin header`() =
        runTest {
            var capturedRequest: HttpRequest? = null
            val api =
                RemoteAccountApi(
                    client =
                        FakeHttpClient { request ->
                            capturedRequest = request
                            HttpResponse(statusCode = 200, body = "{}")
                        },
                    origin = "https://api.example.com",
                )

            api.sendVerificationLink(" joy@example.com ")

            assertEquals(HttpMethod.POST, capturedRequest?.method)
            assertEquals("api/auth/send-verification-email", capturedRequest?.path)
            assertEquals("https://api.example.com", capturedRequest?.headers?.get("Origin"))
            assertTrue(capturedRequest?.body?.contains("\"email\":\"joy@example.com\"") == true)
        }

    @Test
    fun `getSession sends bearer token and treats null or 401 as signed out`() =
        runTest {
            var capturedAuth: String? = null
            val nullApi =
                RemoteAccountApi(
                    client =
                        FakeHttpClient { req ->
                            capturedAuth = req.headers["Authorization"]
                            HttpResponse(statusCode = 200, body = "null")
                        },
                    origin = "https://api.example.com",
                )
            val unauthorizedApi =
                RemoteAccountApi(
                    client = FakeHttpClient { throw NetworkError.Http(statusCode = 401) },
                    origin = "https://api.example.com",
                )

            assertNull(nullApi.getSession("tok-1"))
            assertEquals("Bearer tok-1", capturedAuth)
            assertNull(unauthorizedApi.getSession("tok-1"))
        }

    private class FakeHttpClient(
        private val block: (HttpRequest) -> HttpResponse,
    ) : HttpClient {
        override suspend fun send(request: HttpRequest): HttpResponse = block(request)
    }
}
