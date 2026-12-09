package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.core.session.AuthError
import com.crossdrivemissions.crossdrive.core.session.AuthResult
import com.crossdrivemissions.crossdrive.core.session.AuthUser
import com.crossdrivemissions.crossdrive.core.session.SignUpResult
import com.crossdrivemissions.crossdrive.core.session.SocialCredential
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URI

interface AccountApi {
    /**
     * `POST api/auth/sign-in/email`: authenticates with email and password.
     */
    suspend fun signIn(
        email: String,
        password: String,
    ): AuthResult

    /**
     * `POST api/auth/sign-in/social`: signs in with a provider's identity token,
     * which the server checks with the provider.
     */
    suspend fun signInSocial(credential: SocialCredential): AuthResult

    /**
     * `POST api/auth/sign-up/email`: creates an account or requests verification.
     */
    suspend fun signUp(
        name: String,
        email: String,
        password: String,
        hasAgreed: Boolean,
    ): SignUpResult

    /**
     * `POST api/auth/send-verification-email`: sends the verification link again.
     */
    suspend fun sendVerificationLink(email: String)

    /**
     * `POST api/auth/forget-password`: triggers a password reset email.
     */
    suspend fun sendResetLink(email: String)

    /**
     * `GET api/auth/get-session`: validates the stored session token.
     */
    suspend fun getSession(token: String): AuthUser?

    /**
     * `POST api/auth/sign-out`: invalidates the current session on the server.
     */
    suspend fun signOut(token: String)
}

class RemoteAccountApi(
    private val client: HttpClient,
    private val origin: String,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : AccountApi {
    override suspend fun signIn(
        email: String,
        password: String,
    ): AuthResult {
        val payload = json.encodeToString(SignInRequestDto(email = email.trim(), password = password))
        val response =
            sendAuth {
                client.send(
                    HttpRequest(
                        method = HttpMethod.POST,
                        path = PATH_SIGN_IN,
                        body = payload,
                        headers = originHeaders(origin),
                    ),
                )
            }
        val dto = decode<AuthResponseDto>(response.body)
        return mapAuthResult(dto) ?: throw AuthError.ServerError()
    }

    override suspend fun signInSocial(credential: SocialCredential): AuthResult {
        val payload =
            json.encodeToString(
                SocialSignInRequestDto(
                    provider = credential.provider.id,
                    idToken =
                        SocialSignInRequestDto.IdTokenDto(
                            token = credential.token,
                            nonce = credential.nonce,
                            accessToken = credential.accessToken,
                        ),
                ),
            )
        val response =
            sendAuth {
                client.send(
                    HttpRequest(
                        method = HttpMethod.POST,
                        path = PATH_SIGN_IN_SOCIAL,
                        body = payload,
                        headers = originHeaders(origin),
                    ),
                )
            }
        return mapAuthResult(decode<AuthResponseDto>(response.body)) ?: throw AuthError.ServerError()
    }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
        hasAgreed: Boolean,
    ): SignUpResult {
        val payload =
            json.encodeToString(
                SignUpRequestDto(
                    name = name.trim(),
                    email = email.trim(),
                    password = password,
                    hasAgreed = hasAgreed,
                ),
            )
        var conflict = false
        val response =
            try {
                client.send(
                    HttpRequest(
                        method = HttpMethod.POST,
                        path = PATH_SIGN_UP,
                        body = payload,
                        headers = originHeaders(origin),
                    ),
                )
            } catch (error: NetworkError.Http) {
                if (error.statusCode == HTTP_CONFLICT) {
                    conflict = true
                    null
                } else {
                    throw mapError(error)
                }
            } catch (error: NetworkError) {
                throw mapError(error)
            }
        return if (conflict || response == null) {
            SignUpResult.VerificationRequired
        } else {
            val dto = decode<AuthResponseDto>(response.body)
            val result = if (dto.requiresVerification == true) null else mapAuthResult(dto)
            if (result != null) SignUpResult.SignedIn(result) else SignUpResult.VerificationRequired
        }
    }

    override suspend fun sendVerificationLink(email: String) {
        val payload = json.encodeToString(SendVerificationRequestDto(email = email.trim()))
        sendAuth {
            client.send(
                HttpRequest(
                    method = HttpMethod.POST,
                    path = PATH_SEND_VERIFICATION,
                    body = payload,
                    headers = originHeaders(origin),
                ),
            )
        }
    }

    override suspend fun sendResetLink(email: String) {
        val payload = json.encodeToString(ForgetPasswordRequestDto(email = email.trim()))
        sendAuth {
            client.send(
                HttpRequest(
                    method = HttpMethod.POST,
                    path = PATH_FORGET_PASSWORD,
                    body = payload,
                    headers = originHeaders(origin),
                ),
            )
        }
    }

    override suspend fun getSession(token: String): AuthUser? {
        val response =
            try {
                client.send(
                    HttpRequest(
                        method = HttpMethod.GET,
                        path = PATH_GET_SESSION,
                        headers = bearerHeaders(origin, token),
                    ),
                )
            } catch (error: NetworkError.Http) {
                if (error.statusCode == HTTP_UNAUTHORIZED || error.statusCode == HTTP_FORBIDDEN) {
                    null
                } else {
                    throw mapError(error)
                }
            } catch (error: NetworkError) {
                throw mapError(error)
            }
        val trimmed = response?.body?.trim().orEmpty()
        return if (trimmed.isEmpty() || trimmed == "null") {
            null
        } else {
            decode<GetSessionResponseDto>(trimmed).user?.let(::mapUser)
        }
    }

    override suspend fun signOut(token: String) {
        sendAuth {
            client.send(
                HttpRequest(
                    method = HttpMethod.POST,
                    path = PATH_SIGN_OUT,
                    headers = bearerHeaders(origin, token),
                ),
            )
        }
    }

    private suspend fun sendAuth(block: suspend () -> HttpResponse): HttpResponse =
        try {
            block()
        } catch (error: NetworkError) {
            throw mapError(error)
        }

    private inline fun <reified T> decode(body: String): T =
        try {
            json.decodeFromString<T>(body)
        } catch (error: SerializationException) {
            throw AuthError.ServerError(cause = error)
        } catch (error: IllegalArgumentException) {
            throw AuthError.ServerError(cause = error)
        }

    companion object {
        private const val PATH_SIGN_IN = "api/auth/sign-in/email"
        private const val PATH_SIGN_IN_SOCIAL = "api/auth/sign-in/social"
        private const val PATH_SIGN_UP = "api/auth/sign-up/email"
        private const val PATH_SEND_VERIFICATION = "api/auth/send-verification-email"
        private const val PATH_FORGET_PASSWORD = "api/auth/forget-password"
        private const val PATH_GET_SESSION = "api/auth/get-session"
        private const val PATH_SIGN_OUT = "api/auth/sign-out"

        fun originFromBaseUrl(baseUrl: String): String =
            runCatching {
                val uri = URI.create(baseUrl)
                val scheme = uri.scheme
                val authority = uri.rawAuthority
                if (!scheme.isNullOrBlank() && !authority.isNullOrBlank()) "$scheme://$authority" else baseUrl
            }.getOrDefault(baseUrl)
    }
}

private const val HTTP_BAD_REQUEST = 400
private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_FORBIDDEN = 403
private const val HTTP_CONFLICT = 409
private const val HTTP_LOCKED = 423
private const val HTTP_TOO_MANY_REQUESTS = 429

private const val SECONDS_PER_MINUTE = 60
private const val DEFAULT_LOCK_MINUTES = 15

private fun originHeaders(origin: String): Map<String, String> =
    if (origin.isNotBlank()) mapOf("Origin" to origin) else emptyMap()

private fun bearerHeaders(
    origin: String,
    token: String,
): Map<String, String> = originHeaders(origin) + ("Authorization" to "Bearer $token")

private fun mapError(error: NetworkError): AuthError =
    when (error) {
        is NetworkError.Offline -> AuthError.Offline(cause = error)
        is NetworkError.Http ->
            when (error.statusCode) {
                HTTP_BAD_REQUEST, HTTP_UNAUTHORIZED, HTTP_FORBIDDEN -> AuthError.InvalidCredentials()
                HTTP_LOCKED, HTTP_TOO_MANY_REQUESTS ->
                    AuthError.AccountLocked(minutes = lockMinutes(error.retryAfterSeconds))
                else -> AuthError.ServerError(cause = error)
            }
        else -> AuthError.ServerError(cause = error)
    }

private fun lockMinutes(retryAfterSeconds: Int?): Int =
    if (retryAfterSeconds == null || retryAfterSeconds <= 0) {
        DEFAULT_LOCK_MINUTES
    } else {
        ((retryAfterSeconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).coerceAtLeast(1)
    }

private fun mapAuthResult(dto: AuthResponseDto): AuthResult? {
    val token = dto.token?.trim()?.takeIf { it.isNotEmpty() }
    val user = dto.user?.let(::mapUser)
    return if (token != null && user != null) AuthResult(token = token, user = user) else null
}

private fun mapUser(dto: AuthUserDto): AuthUser? {
    val id = dto.id?.trim()?.takeIf { it.isNotEmpty() }
    val email = dto.email?.trim()?.takeIf { it.isNotEmpty() }
    return if (id != null && email != null) {
        AuthUser(id = id, email = email, name = dto.name?.trim().orEmpty())
    } else {
        null
    }
}
