package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.RegistrationStatus
import com.crossdrivemissions.crossdrive.models.RegistrationSubmission
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventsApiRegistrationTest {
    @Test
    fun `register posts submission with Idempotency-Key header and decodes result`() =
        runTest {
            var captured: HttpRequest? = null
            val client =
                FakeHttpClient { req ->
                    captured = req
                    HttpResponse(
                        statusCode = 201,
                        body = """{"id":"reg-1","status":"going","reference":"BEHIA-4821","permit":true}""",
                    )
                }
            val api = RemoteEventsApi(client)

            val result =
                api.register(
                    eventId = "behia-2026",
                    submission = sampleSubmission(),
                    idempotencyKey = "key-123",
                )

            assertEquals(HttpMethod.POST, captured?.method)
            assertEquals("events/behia-2026/registrations", captured?.path)
            assertEquals("key-123", captured?.headers?.get("Idempotency-Key"))
            assertEquals("reg-1", result.id)
            assertEquals(RegistrationStatus.Going, result.status)
            assertEquals("BEHIA-4821", result.reference)
            assertTrue(result.permitRequired)
        }

    @Test
    fun `markPaymentSent posts to payment-sent endpoint`() =
        runTest {
            var captured: HttpRequest? = null
            val client =
                FakeHttpClient { req ->
                    captured = req
                    HttpResponse(statusCode = 200, body = "{}")
                }
            val api = RemoteEventsApi(client)

            api.markPaymentSent("reg-1")

            assertEquals(HttpMethod.POST, captured?.method)
            assertEquals("me/registrations/reg-1/payment-sent", captured?.path)
        }

    private fun sampleSubmission(): RegistrationSubmission =
        RegistrationSubmission(
            role = "anywhere",
            phone = "09171234567",
            messenger = "Joy",
            isMinor = false,
            emergencyName = "Maria",
            emergencyPhone = "09181234567",
            notes = null,
            signature = "Joy Bañares",
            guardianName = null,
            guardianPhone = null,
            waitlist = false,
        )

    private class FakeHttpClient(
        private val block: (HttpRequest) -> HttpResponse,
    ) : HttpClient {
        override suspend fun send(request: HttpRequest): HttpResponse = block(request)
    }
}
