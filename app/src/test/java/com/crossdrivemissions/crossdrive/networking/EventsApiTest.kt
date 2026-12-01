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

    private class FakeHttpClient(
        private val handler: (HttpRequest) -> HttpResponse,
    ) : HttpClient {
        override suspend fun send(request: HttpRequest): HttpResponse = handler(request)
    }
}
