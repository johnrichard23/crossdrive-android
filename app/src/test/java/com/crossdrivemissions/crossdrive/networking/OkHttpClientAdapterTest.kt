package com.crossdrivemissions.crossdrive.networking

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class OkHttpClientAdapterTest {
    @Test
    fun `send returns HttpResponse and normalizes base url and path slashes`() =
        runTest {
            var capturedUrl: String? = null
            var capturedHeader: String? = null
            val adapter =
                adapterWithInterceptor("https://api.example.com/") { chain ->
                    capturedUrl = chain.request().url.toString()
                    capturedHeader = chain.request().header("X-Test")
                    jsonResponse(chain, code = 200, body = """{"ok":true}""")
                }

            val response =
                adapter.send(
                    HttpRequest(
                        method = HttpMethod.GET,
                        path = "/events",
                        headers = mapOf("X-Test" to "1"),
                    ),
                )

            assertEquals("https://api.example.com/events", capturedUrl)
            assertEquals("1", capturedHeader)
            assertEquals(200, response.statusCode)
            assertEquals("""{"ok":true}""", response.body)
        }

    @Test
    fun `send throws NetworkError NotFound on 404`() =
        runTest {
            val adapter =
                adapterWithInterceptor("https://api.example.com") { chain ->
                    jsonResponse(chain, code = 404, body = "")
                }

            val error = runCatching { adapter.send(HttpRequest(HttpMethod.GET, "events")) }.exceptionOrNull()

            assertTrue(error is NetworkError.NotFound)
        }

    @Test
    fun `send throws NetworkError Http on non-2xx server status`() =
        runTest {
            val adapter =
                adapterWithInterceptor("https://api.example.com") { chain ->
                    jsonResponse(chain, code = 500, body = "")
                }

            val error = runCatching { adapter.send(HttpRequest(HttpMethod.GET, "events")) }.exceptionOrNull()

            assertTrue(error is NetworkError.Http)
            assertEquals(500, (error as NetworkError.Http).statusCode)
        }

    @Test
    fun `send populates retryAfterSeconds from numeric Retry-After header`() =
        runTest {
            val adapter =
                adapterWithInterceptor("https://api.example.com") { chain ->
                    Response
                        .Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(429)
                        .message("Too Many Requests")
                        .header("Retry-After", "900")
                        .body("{}".toResponseBody("application/json".toMediaType()))
                        .build()
                }

            val error =
                runCatching {
                    adapter.send(HttpRequest(HttpMethod.POST, "api/auth/sign-in/email"))
                }.exceptionOrNull()

            assertTrue(error is NetworkError.Http)
            assertEquals(429, (error as NetworkError.Http).statusCode)
            assertEquals(900, error.retryAfterSeconds)
        }

    @Test
    fun `send throws NetworkError Offline when interceptor throws IOException`() =
        runTest {
            val adapter =
                adapterWithInterceptor("https://api.example.com") {
                    throw IOException("network unreachable")
                }

            val error = runCatching { adapter.send(HttpRequest(HttpMethod.GET, "events")) }.exceptionOrNull()

            assertTrue(error is NetworkError.Offline)
        }

    @Test
    fun `send throws NetworkError Unknown on invalid base url`() =
        runTest {
            val adapter =
                adapterWithInterceptor("not-a-valid-url") { chain ->
                    jsonResponse(chain, code = 200, body = "[]")
                }

            val error = runCatching { adapter.send(HttpRequest(HttpMethod.GET, "events")) }.exceptionOrNull()

            assertTrue(error is NetworkError.Unknown)
        }

    @Test
    fun `cancelling coroutine cancels underlying okhttp call`() =
        runTest {
            val enqueued = CompletableDeferred<Unit>()
            var cancelled = false
            val factory =
                Call.Factory { request ->
                    FakeCancellableCall(
                        request = request,
                        onEnqueue = { enqueued.complete(Unit) },
                        onCancel = { cancelled = true },
                    )
                }
            val adapter = OkHttpClientAdapter("https://api.example.com", factory)

            val job =
                launch {
                    adapter.send(HttpRequest(method = HttpMethod.GET, path = "events"))
                }
            enqueued.await()
            job.cancelAndJoin()

            assertTrue(cancelled)
        }

    private fun adapterWithInterceptor(
        baseUrl: String,
        interceptor: Interceptor,
    ): OkHttpClientAdapter {
        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()
        return OkHttpClientAdapter(baseUrl = baseUrl, callFactory = client)
    }

    private fun jsonResponse(
        chain: Interceptor.Chain,
        code: Int,
        body: String,
    ): Response =
        Response
            .Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("HTTP $code")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
}
