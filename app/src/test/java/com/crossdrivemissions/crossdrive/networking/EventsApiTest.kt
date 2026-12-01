package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.EventKind
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventsApiTest {
    @Test
    fun `events decodes json array skips unreadable rows and hits GET events`() =
        runTest {
            val client =
                FakeHttpClient { request ->
                    assertEquals(HttpMethod.GET, request.method)
                    assertEquals("events", request.path)
                    HttpResponse(
                        statusCode = 200,
                        body =
                            """
                            [
                              {
                                "id": "camp-feb",
                                "kind": "camp",
                                "title": "Young Missionaries Camp",
                                "startsAt": "2027-02-19T22:00:00Z"
                              },
                              {"id": "", "title": "Broken row"},
                              {
                                "id": "behia",
                                "kind": "trip",
                                "title": "Behia Mission Trip",
                                "startsAt": "2026-12-11T22:00:00Z"
                              }
                            ]
                            """.trimIndent(),
                    )
                }
            val api = RemoteEventsApi(client)

            val events = api.events()

            assertEquals(listOf("behia", "camp-feb"), events.map { it.id })
            assertEquals(EventKind.Trip, events[0].kind)
            assertEquals(EventKind.Camp, events[1].kind)
        }

    @Test
    fun `events throws NetworkError Decoding when payload is malformed json`() =
        runTest {
            val client = FakeHttpClient { HttpResponse(statusCode = 200, body = "{bad json") }
            val api = RemoteEventsApi(client)

            val error =
                runCatching { api.events() }.exceptionOrNull()

            assertTrue(error is NetworkError.Decoding)
        }

    @Test
    fun `events propagates NetworkError Offline from http client`() =
        runTest {
            val client = FakeHttpClient { throw NetworkError.Offline() }
            val api = RemoteEventsApi(client)

            val error =
                runCatching { api.events() }.exceptionOrNull()

            assertTrue(error is NetworkError.Offline)
        }

    @Test
    fun `event encodes path segment and decodes EventDetail from GET events id`() =
        runTest {
            var requestedPath: String? = null
            val client =
                FakeHttpClient { request ->
                    requestedPath = request.path
                    assertEquals(HttpMethod.GET, request.method)
                    HttpResponse(
                        statusCode = 200,
                        body =
                            """
                            {
                              "event": {
                                "id": "behia",
                                "kind": "trip",
                                "title": "Behia Mission Trip",
                                "startsAt": "2026-12-11T22:00:00Z"
                              },
                              "summary": "Why we go"
                            }
                            """.trimIndent(),
                    )
                }
            val api = RemoteEventsApi(client)

            val detail = api.event("a/b?x=1")

            assertEquals("events/a%2Fb%3Fx%3D1", requestedPath)
            assertEquals("behia", detail.event.id)
            assertEquals("Why we go", detail.summary)
        }

    @Test
    fun `event throws NetworkError NotFound when detail cannot be mapped`() =
        runTest {
            val client = FakeHttpClient { HttpResponse(statusCode = 200, body = "{}") }
            val api = RemoteEventsApi(client)

            val error = runCatching { api.event("missing") }.exceptionOrNull()

            assertTrue(error is NetworkError.NotFound)
        }

    @Test
    fun `event throws NetworkError Decoding when detail json is malformed`() =
        runTest {
            val client = FakeHttpClient { HttpResponse(statusCode = 200, body = "{bad") }
            val api = RemoteEventsApi(client)

            val error = runCatching { api.event("behia") }.exceptionOrNull()

            assertTrue(error is NetworkError.Decoding)
        }

    @Test
    fun `event propagates NetworkError NotFound on 404`() =
        runTest {
            val client = FakeHttpClient { throw NetworkError.NotFound() }
            val api = RemoteEventsApi(client)

            val error = runCatching { api.event("missing") }.exceptionOrNull()

            assertTrue(error is NetworkError.NotFound)
        }

    @Test
    fun `event rejects blank and dot path traversal ids without calling http client`() =
        runTest {
            var calls = 0
            val client =
                FakeHttpClient {
                    calls += 1
                    HttpResponse(statusCode = 200, body = "{}")
                }
            val api = RemoteEventsApi(client)

            for (badId in listOf("", "   ", ".", "..")) {
                val error = runCatching { api.event(badId) }.exceptionOrNull()
                assertTrue("id='$badId' should fail with NotFound", error is NetworkError.NotFound)
            }
            assertEquals(0, calls)
        }

    private class FakeHttpClient(
        private val handler: (HttpRequest) -> HttpResponse,
    ) : HttpClient {
        override suspend fun send(request: HttpRequest): HttpResponse = handler(request)
    }
}
