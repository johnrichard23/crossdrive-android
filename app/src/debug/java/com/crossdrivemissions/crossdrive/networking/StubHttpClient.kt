package com.crossdrivemissions.crossdrive.networking

import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Debug-only stub HttpClient so the app runs cleanly without a live backend.
 */
internal class StubHttpClient(
    private val simulateOffline: Boolean = false,
) : HttpClient {
    override suspend fun send(request: HttpRequest): HttpResponse {
        if (simulateOffline) {
            throw NetworkError.Offline()
        }
        val normalizedPath = request.path.trimStart('/')
        return when {
            request.method == HttpMethod.GET && normalizedPath == "events" ->
                HttpResponse(statusCode = 200, body = SampleStubData.eventsJson)
            request.method == HttpMethod.GET && normalizedPath.startsWith("events/") -> {
                val encodedId = normalizedPath.removePrefix("events/")
                val id =
                    runCatching { URLDecoder.decode(encodedId, StandardCharsets.UTF_8.name()) }
                        .getOrNull() ?: throw NetworkError.NotFound()
                val body = SampleStubData.eventDetailJson(id) ?: throw NetworkError.NotFound()
                HttpResponse(statusCode = 200, body = body)
            }
            else -> throw NetworkError.NotFound()
        }
    }
}
