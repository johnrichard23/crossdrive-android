package com.crossdrivemissions.crossdrive.core.trips

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.session.SecretStore
import com.crossdrivemissions.crossdrive.models.BringItem
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.models.Money
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripStatus
import com.crossdrivemissions.crossdrive.models.TripSummary
import com.crossdrivemissions.crossdrive.networking.HttpClient
import com.crossdrivemissions.crossdrive.networking.HttpMethod
import com.crossdrivemissions.crossdrive.networking.HttpRequest
import com.crossdrivemissions.crossdrive.networking.HttpResponse
import com.crossdrivemissions.crossdrive.networking.NetworkError
import com.crossdrivemissions.crossdrive.networking.RemoteMyTripsApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MyTripsRepositoryTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers =
        object : DispatcherProvider {
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val main: CoroutineDispatcher = testDispatcher
        }

    @Test
    fun `refreshTrips saves encrypted copy and keeps cache when refresh fails`() =
        runTest(testDispatcher) {
            val store = FakeSecretStore()
            var shouldFail = false
            val client =
                FakeHttpClient { request ->
                    if (shouldFail) throw NetworkError.Offline()
                    assertEquals(HttpMethod.GET, request.method)
                    assertEquals("me/trips", request.path)
                    HttpResponse(statusCode = 200, body = SAMPLE_RESPONSE)
                }
            val repo =
                EncryptedMyTripsRepository(
                    api = RemoteMyTripsApi(client = client),
                    secretStore = store,
                    dispatchers = dispatchers,
                )

            val loaded = repo.refreshTrips()
            assertEquals(1, loaded.size)
            assertEquals("behia", repo.cachedTrip("behia")?.id)

            shouldFail = true
            val failed = runCatching { repo.refreshTrips() }
            assertTrue(failed.isFailure)
            assertEquals(1, repo.cachedTrips().size)

            repo.clear()
            assertTrue(repo.cachedTrips().isEmpty())
        }

    @Test
    fun `saveTrips round-trips local packing and reminder mutations`() =
        runTest(testDispatcher) {
            val store = FakeSecretStore()
            val repo =
                EncryptedMyTripsRepository(
                    api = RemoteMyTripsApi(FakeHttpClient { HttpResponse(200, "[]") }),
                    secretStore = store,
                    dispatchers = dispatchers,
                )
            val trip =
                MyTrip(
                    id = "behia",
                    registrationId = "reg-1",
                    status = MyTripStatus.Going,
                    waiverSigned = true,
                    paid = true,
                    permit = null,
                    event =
                        TripSummary(
                            kind = EventKind.Trip,
                            name = "Behia Mission Trip",
                            place = "Bagatao Island",
                            heroImageUrl = null,
                            startsAt = Instant.parse("2026-12-12T00:00:00Z"),
                            endsAt = Instant.parse("2026-12-14T10:00:00Z"),
                            fee = Money(150_000, "PHP"),
                            payBy = null,
                        ),
                    meetup = null,
                    lead = null,
                    team = null,
                    schedule = null,
                    bring = listOf(BringItem("b1", "Bible")),
                    packed = setOf("b1"),
                    remindNightBefore = true,
                )

            repo.saveTrips(listOf(trip))
            val restored = repo.cachedTrips().single()

            assertEquals(setOf("b1"), restored.packed)
            assertTrue(restored.remindNightBefore)
        }

    @Test
    fun `remote api encodes packed and reminder PUT requests`() =
        runTest(testDispatcher) {
            val requests = mutableListOf<HttpRequest>()
            val api =
                RemoteMyTripsApi(
                    FakeHttpClient { request ->
                        requests += request
                        HttpResponse(statusCode = 204, body = "")
                    },
                )

            api.setPacked(packed = true, itemId = "item 1", registrationId = "reg-1")
            api.setReminder(isOn = true, registrationId = "reg-1")

            assertEquals(HttpMethod.PUT, requests[0].method)
            assertEquals("me/registrations/reg-1/packed/item%201", requests[0].path)
            assertEquals("""{"packed":true}""", requests[0].body)
            assertEquals(HttpMethod.PUT, requests[1].method)
            assertEquals("me/registrations/reg-1/reminder", requests[1].path)
            assertEquals("""{"on":true}""", requests[1].body)
        }

    private class FakeSecretStore : SecretStore {
        private val map = mutableMapOf<String, String>()

        override suspend fun get(key: String): String? = map[key]

        override suspend fun put(
            key: String,
            value: String,
        ) {
            map[key] = value
        }

        override suspend fun remove(key: String) {
            map.remove(key)
        }

        override suspend fun clear() {
            map.clear()
        }
    }

    private class FakeHttpClient(
        private val handler: suspend (HttpRequest) -> HttpResponse,
    ) : HttpClient {
        override suspend fun send(request: HttpRequest): HttpResponse = handler(request)
    }

    private companion object {
        val SAMPLE_RESPONSE =
            """
            [
              {
                "registration": {"id": "reg-1", "status": "going", "waiverSigned": true, "paid": false},
                "event": {
                  "id": "behia",
                  "kind": "trip",
                  "name": "Behia Mission Trip",
                  "startsAt": "2026-12-12T00:00:00Z",
                  "endsAt": "2026-12-14T10:00:00Z"
                }
              }
            ]
            """.trimIndent()
    }
}
