package com.crossdrivemissions.crossdrive.networking

import kotlinx.serialization.json.Json
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Debug-only stub HttpClient so the app runs cleanly without a live backend.
 */
internal class StubHttpClient(
    private val simulateOffline: Boolean = false,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : HttpClient {
    override suspend fun send(request: HttpRequest): HttpResponse {
        if (simulateOffline) {
            throw NetworkError.Offline()
        }
        val normalizedPath = request.path.trimStart('/')
        return when {
            request.method == HttpMethod.GET && normalizedPath == "home" ->
                HttpResponse(statusCode = 200, body = SampleStubData.homeJson)
            request.method == HttpMethod.GET &&
                (normalizedPath == "stories" || normalizedPath.startsWith("stories?")) -> {
                val cursor = normalizedPath.substringAfter("cursor=", missingDelimiterValue = "").ifEmpty { null }
                HttpResponse(statusCode = 200, body = SampleStubData.storiesPageJson(cursor))
            }
            request.method == HttpMethod.GET && normalizedPath.startsWith("stories/") -> {
                val encodedId = normalizedPath.removePrefix("stories/")
                val id =
                    runCatching { URLDecoder.decode(encodedId, StandardCharsets.UTF_8.name()) }
                        .getOrNull() ?: throw NetworkError.NotFound()
                val body = SampleStubData.storyDetailJson(id, json) ?: throw NetworkError.NotFound()
                HttpResponse(statusCode = 200, body = body)
            }
            request.method == HttpMethod.GET && normalizedPath == "ministries" ->
                HttpResponse(statusCode = 200, body = SampleStubData.ministriesJson)
            request.method == HttpMethod.GET && normalizedPath.startsWith("ministries/") -> {
                val encodedId = normalizedPath.removePrefix("ministries/")
                val id =
                    runCatching { URLDecoder.decode(encodedId, StandardCharsets.UTF_8.name()) }
                        .getOrNull() ?: throw NetworkError.NotFound()
                val body = SampleStubData.ministryDetailJson(id, json) ?: throw NetworkError.NotFound()
                HttpResponse(statusCode = 200, body = body)
            }
            request.method == HttpMethod.POST &&
                normalizedPath.startsWith("ministries/") &&
                normalizedPath.endsWith("/pledges") ->
                HttpResponse(statusCode = 201, body = SampleStubData.pledgeReplyJson(request.body, json))
            request.method == HttpMethod.POST &&
                normalizedPath.startsWith("pledges/") &&
                normalizedPath.endsWith("/sent") ->
                HttpResponse(statusCode = 200, body = "{}")
            request.method == HttpMethod.GET && normalizedPath == "prayer" ->
                HttpResponse(statusCode = 200, body = SampleStubData.prayerFeedJson)
            request.method == HttpMethod.POST &&
                normalizedPath.startsWith("prayer/") &&
                normalizedPath.endsWith("/prayed") ->
                HttpResponse(statusCode = 200, body = "{}")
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
            request.method == HttpMethod.POST &&
                normalizedPath.startsWith("events/") &&
                normalizedPath.endsWith("/registrations") ->
                handleStubRegister(request.body)
            request.method == HttpMethod.POST &&
                normalizedPath.startsWith("me/registrations/") &&
                normalizedPath.endsWith("/payment-sent") ->
                HttpResponse(statusCode = 200, body = "{}")
            request.method == HttpMethod.GET && normalizedPath == "me/trips" ->
                HttpResponse(statusCode = 200, body = MY_TRIPS_JSON)
            request.method == HttpMethod.PUT &&
                normalizedPath.startsWith("me/registrations/") &&
                (normalizedPath.contains("/packed/") || normalizedPath.endsWith("/reminder")) ->
                HttpResponse(statusCode = 204, body = "")
            request.method == HttpMethod.POST && normalizedPath == "api/auth/sign-in/email" ->
                handleStubSignIn(request.body)
            request.method == HttpMethod.POST && normalizedPath == "api/auth/sign-up/email" ->
                HttpResponse(statusCode = 200, body = """{"requiresVerification":true}""")
            request.method == HttpMethod.POST && normalizedPath == "api/auth/send-verification-email" ->
                HttpResponse(statusCode = 200, body = "{}")
            request.method == HttpMethod.POST && normalizedPath == "api/auth/forget-password" ->
                HttpResponse(statusCode = 200, body = "{}")
            request.method == HttpMethod.GET && normalizedPath == "api/auth/get-session" ->
                HttpResponse(statusCode = 200, body = SampleStubData.sessionJson())
            request.method == HttpMethod.POST && normalizedPath == "api/auth/sign-out" ->
                HttpResponse(statusCode = 200, body = "{}")
            else -> throw NetworkError.NotFound()
        }
    }

    private fun handleStubSignIn(body: String?): HttpResponse {
        val dto =
            runCatching { json.decodeFromString<SignInRequestDto>(body.orEmpty()) }.getOrNull()
                ?: throw NetworkError.Http(statusCode = 400)
        val email = dto.email.trim()
        if (email.equals(LOCKED_EMAIL, ignoreCase = true)) {
            throw NetworkError.Http(statusCode = 429, retryAfterSeconds = DEFAULT_LOCK_SECONDS)
        }
        if (dto.password == WRONG_PASSWORD) {
            throw NetworkError.Http(statusCode = 401)
        }
        return HttpResponse(statusCode = 200, body = SampleStubData.signInSuccessJson(email))
    }

    private fun handleStubRegister(body: String?): HttpResponse {
        val raw = body.orEmpty()
        if (raw.contains("trigger409", ignoreCase = true)) {
            throw NetworkError.Http(statusCode = 409)
        }
        val status = if (raw.contains("\"waitlist\":true")) "waitlisted" else "going"
        return HttpResponse(
            statusCode = 201,
            body = """{"id":"reg-stub-1","status":"$status","reference":"BEHIA-4821","permit":false}""",
        )
    }

    private companion object {
        const val LOCKED_EMAIL = "locked@example.com"
        const val WRONG_PASSWORD = "wrong"
        const val DEFAULT_LOCK_SECONDS = 900
        val MY_TRIPS_JSON =
            """
            [
              {
                "registration": {
                  "id": "reg-behia-1",
                  "status": "going",
                  "waiverSigned": true,
                  "paid": false
                },
                "event": {
                  "id": "behia",
                  "kind": "trip",
                  "name": "Behia Mission Trip",
                  "place": "Bagatao Island",
                  "startsAt": "2026-12-11T22:00:00Z",
                  "endsAt": "2026-12-14T10:00:00Z",
                  "fee": {"amountMinor": 150000, "currency": "PHP"},
                  "payBy": "2026-12-11T22:00:00Z"
                },
                "meetup": {
                  "point": "Magallanes port",
                  "startsAt": "2026-12-11T21:30:00Z",
                  "latitude": 12.828,
                  "longitude": 123.833
                },
                "lead": {"name": "Pastor Marco", "phone": "09171234567"},
                "team": {"id": "kids", "name": "Kids' camp"},
                "schedule": {
                  "published": true,
                  "updatedAt": "2026-12-11T22:10:00Z",
                  "items": [
                    {
                      "id": "s1",
                      "startsAt": "2026-12-11T21:30:00Z",
                      "title": "Meet at Magallanes port",
                      "place": "Magallanes port"
                    }
                  ]
                },
                "bring": [
                  {"id": "b1", "title": "Flashlight"},
                  {"id": "b2", "title": "Bible"}
                ],
                "packed": ["b1"],
                "remindNightBefore": false
              }
            ]
            """.trimIndent()
    }
}
