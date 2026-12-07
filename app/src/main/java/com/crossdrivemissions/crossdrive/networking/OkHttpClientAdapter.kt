package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.core.AppLog
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Single OkHttp-backed HttpClient wrapper (Constitution §6).
 * Uses cancellable async calls and system TLS verification only;
 * never logs headers, tokens, or bodies (Constitution §7).
 */
class OkHttpClientAdapter(
    private val baseUrl: String,
    private val callFactory: Call.Factory,
) : HttpClient {
    override suspend fun send(request: HttpRequest): HttpResponse {
        val okRequest =
            try {
                buildOkHttpRequest(request)
            } catch (error: IllegalArgumentException) {
                AppLog.warn(domain = "http", code = "invalid_request")
                throw NetworkError.Unknown(cause = error)
            }
        return suspendCancellableCoroutine { continuation ->
            val call = callFactory.newCall(okRequest)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(
                        call: Call,
                        e: IOException,
                    ) {
                        if (continuation.isActive) {
                            AppLog.warn(domain = "http", code = "io_offline")
                            continuation.resumeWithException(NetworkError.Offline(cause = e))
                        }
                    }

                    override fun onResponse(
                        call: Call,
                        response: Response,
                    ) {
                        handleResponse(response = response, continuation = continuation)
                    }
                },
            )
        }
    }

    private fun buildOkHttpRequest(request: HttpRequest): Request {
        val cleanBase = baseUrl.trimEnd('/')
        val cleanPath = request.path.trimStart('/')
        val url = "$cleanBase/$cleanPath"
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val builder = Request.Builder().url(url)
        request.headers.forEach { (key, value) -> builder.addHeader(key, value) }
        val body = request.body?.toRequestBody(mediaType)
        when (request.method) {
            HttpMethod.GET -> builder.get()
            HttpMethod.POST -> builder.post(body ?: "".toRequestBody(mediaType))
            HttpMethod.PUT -> builder.put(body ?: "".toRequestBody(mediaType))
            HttpMethod.PATCH -> builder.patch(body ?: "".toRequestBody(mediaType))
            HttpMethod.DELETE -> if (body != null) builder.delete(body) else builder.delete()
        }
        return builder.build()
    }

    private fun handleResponse(
        response: Response,
        continuation: CancellableContinuation<HttpResponse>,
    ) {
        val outcome = runCatching { response.use(::parseResponse) }
        if (!continuation.isActive) return
        outcome.fold(
            onSuccess = { httpResponse -> continuation.resume(httpResponse) },
            onFailure = { error ->
                val mapped =
                    when (error) {
                        is NetworkError -> error
                        is IOException -> {
                            AppLog.warn(domain = "http", code = "io_offline")
                            NetworkError.Offline(cause = error)
                        }
                        else -> {
                            AppLog.warn(domain = "http", code = "unexpected_response")
                            NetworkError.Unknown(cause = error)
                        }
                    }
                continuation.resumeWithException(mapped)
            },
        )
    }

    private fun parseResponse(response: Response): HttpResponse {
        val code = response.code
        val retryAfterSeconds =
            response
                .header(HEADER_RETRY_AFTER)
                ?.trim()
                ?.toIntOrNull()
                ?.takeIf { it >= 0 }
        val payload = response.body?.string().orEmpty()
        return when {
            code in HTTP_OK_START..HTTP_OK_END -> HttpResponse(statusCode = code, body = payload)
            code == HTTP_NOT_FOUND -> {
                AppLog.warn(domain = "http", code = "not_found", statusCode = code)
                throw NetworkError.NotFound()
            }
            else -> {
                AppLog.warn(domain = "http", code = "http_error", statusCode = code)
                throw NetworkError.Http(statusCode = code, retryAfterSeconds = retryAfterSeconds)
            }
        }
    }

    private companion object {
        const val HEADER_RETRY_AFTER = "Retry-After"
        const val HTTP_OK_START = 200
        const val HTTP_OK_END = 299
        const val HTTP_NOT_FOUND = 404
    }
}
