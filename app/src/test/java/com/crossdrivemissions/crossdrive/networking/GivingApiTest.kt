package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.Gift
import com.crossdrivemissions.crossdrive.models.GiftFrequency
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GivingApiTest {
    @Test
    fun `createPledge posts centavos with idempotency key and decodes pledge`() =
        runTest {
            val client =
                RecordingGivingHttpClient(
                    responseBody =
                        """
                        {
                          "reference": "CD-0142",
                          "frequency": "monthly",
                          "amountMinor": 80000,
                          "gcashNumber": "0917 123 4567",
                          "accountName": "CrossDrive Missions",
                          "bankName": "BPI",
                          "bankAccount": "1234 5678 90"
                        }
                        """.trimIndent(),
                )
            val api = RemoteGivingApi(client = client)

            val pledge =
                api.createPledge(
                    ministryId = "school-fund",
                    gift = Gift(frequency = GiftFrequency.Monthly, pesos = 800),
                    idempotencyKey = "idem-123",
                )

            assertEquals(HttpMethod.POST, client.lastRequest?.method)
            assertEquals("ministries/school-fund/pledges", client.lastRequest?.path)
            assertEquals("idem-123", client.lastRequest?.headers?.get("Idempotency-Key"))
            assertTrue(client.lastRequest?.body?.contains("\"amountMinor\":80000") == true)
            assertEquals("CD-0142", pledge.reference)
            assertEquals(GiftFrequency.Monthly, pledge.gift.frequency)
            assertEquals(800, pledge.gift.pesos)
            assertEquals("BPI", pledge.bank?.name)
        }

    @Test
    fun `createPledge allows missing optional bank details`() =
        runTest {
            val client =
                RecordingGivingHttpClient(
                    responseBody =
                        """
                        {
                          "reference": "CD-0143",
                          "gcashNumber": "0917 123 4567",
                          "accountName": "CrossDrive Missions"
                        }
                        """.trimIndent(),
                )
            val api = RemoteGivingApi(client = client)

            val pledge =
                api.createPledge(
                    ministryId = "school-fund",
                    gift = Gift(frequency = GiftFrequency.Once, pesos = 500),
                    idempotencyKey = "idem-456",
                )

            assertEquals("CD-0143", pledge.reference)
            assertEquals(GiftFrequency.Once, pledge.gift.frequency)
            assertEquals(500, pledge.gift.pesos)
            assertNull(pledge.bank)
        }

    @Test(expected = NetworkError.Decoding::class)
    fun `createPledge rejects response missing reference`() =
        runTest {
            val client =
                RecordingGivingHttpClient(
                    responseBody = """{"gcashNumber":"0917 123 4567","accountName":"CrossDrive"}""",
                )
            val api = RemoteGivingApi(client = client)

            api.createPledge("school-fund", Gift(GiftFrequency.Monthly, 300), "idem-789")
        }

    @Test(expected = NetworkError.NotFound::class)
    fun `createPledge rejects traversal ministry id`() =
        runTest {
            val api = RemoteGivingApi(client = RecordingGivingHttpClient("{}"))
            api.createPledge("..", Gift(GiftFrequency.Monthly, 300), "idem-000")
        }

    @Test
    fun `markGiftSent posts remindMonthly flag to pledge sent endpoint`() =
        runTest {
            val client = RecordingGivingHttpClient("{}")
            val api = RemoteGivingApi(client = client)

            api.markGiftSent(reference = "CD-0142", remindMonthly = true)

            assertEquals(HttpMethod.POST, client.lastRequest?.method)
            assertEquals("pledges/CD-0142/sent", client.lastRequest?.path)
            assertTrue(client.lastRequest?.body?.contains("\"remindMonthly\":true") == true)
        }
}

private class RecordingGivingHttpClient(
    private val responseBody: String,
) : HttpClient {
    var lastRequest: HttpRequest? = null
        private set

    override suspend fun send(request: HttpRequest): HttpResponse {
        lastRequest = request
        return HttpResponse(statusCode = 201, body = responseBody)
    }
}
