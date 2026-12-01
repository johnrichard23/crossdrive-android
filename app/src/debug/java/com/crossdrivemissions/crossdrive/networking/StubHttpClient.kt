package com.crossdrivemissions.crossdrive.networking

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
        return when (request.method to request.path.trimStart('/')) {
            HttpMethod.GET to "events" -> HttpResponse(statusCode = 200, body = SampleStubData.eventsJson)
            else -> throw NetworkError.NotFound()
        }
    }
}
