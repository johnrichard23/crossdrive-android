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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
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
                    HttpResponse(statusCode = 200, body = tripResponseJson(id = "behia"))
                }
            val repo =
                EncryptedMyTripsRepository(
                    api = RemoteMyTripsApi(client = client),
                    secretStore = store,
                    dispatchers = dispatchers,
                )

            val loaded = repo.refreshTrips()
            assertEquals(listOf("behia"), loaded.map { it.id })
            assertEquals("behia", repo.cachedTrip("behia")?.id)

            shouldFail = true
            val failed = runCatching { repo.refreshTrips() }
            assertTrue(failed.isFailure)
            assertEquals(listOf("behia"), repo.cachedTrips()?.map { it.id })

            repo.clear()
            assertNull(repo.cachedTrips())
        }

    @Test
    fun `refreshTrips retains existing cache when response has any unreadable trip`() =
        runTest(testDispatcher) {
            val store = FakeSecretStore()
            var body = tripResponseJson(id = "behia")
            val repo =
                EncryptedMyTripsRepository(
                    api = RemoteMyTripsApi(FakeHttpClient { HttpResponse(200, body) }),
                    secretStore = store,
                    dispatchers = dispatchers,
                )
            repo.refreshTrips()

            body =
                """
                [
                  {
                    "registration": {"id": "reg-ok", "status": "going"},
                    "event": {"id": "ok", "kind": "trip", "name": "Ok", "startsAt": "2026-12-12T00:00:00Z"}
                  },
                  {"registration": {"id": "reg-bad", "status": "unknown"}, "event": {"id": "x"}}
                ]
                """.trimIndent()
            val failed = runCatching { repo.refreshTrips() }

            assertTrue(failed.exceptionOrNull() is NetworkError.Decoding)
            assertEquals(listOf("behia"), repo.cachedTrips()?.map { it.id })
        }

    @Test
    fun `clear during in-flight refresh prevents stale trips from being saved`() =
        runTest(testDispatcher) {
            val store = FakeSecretStore()
            val gate = CompletableDeferred<Unit>()
            val repo =
                EncryptedMyTripsRepository(
                    api =
                        RemoteMyTripsApi(
                            FakeHttpClient {
                                gate.await()
                                HttpResponse(200, tripResponseJson(id = "behia"))
                            },
                        ),
                    secretStore = store,
                    dispatchers = dispatchers,
                )

            val refresh = async { repo.refreshTrips() }
            runCurrent()
            repo.clear()
            gate.complete(Unit)
            val returned = refresh.await()

            assertTrue(returned.isEmpty())
            assertNull(repo.cachedTrips())
        }

    @Test
    fun `updateCachedTrip with pre-clear epoch does not repopulate cache after clear`() =
        runTest(testDispatcher) {
            val store = FakeSecretStore()
            val repo =
                EncryptedMyTripsRepository(
                    api = RemoteMyTripsApi(FakeHttpClient { HttpResponse(200, "[]") }),
                    secretStore = store,
                    dispatchers = dispatchers,
                )
            val trip = sampleTrip(packed = setOf("b1"))
            repo.saveTrips(listOf(trip))
            val preSignOutEpoch = repo.currentClearEpoch()

            repo.clear()
            repo.updateCachedTrip(trip = trip.copy(remindNightBefore = true), expectedClearEpoch = preSignOutEpoch)

            assertNull(repo.cachedTrips())
        }

    @Test
    fun `older overlapping refresh does not overwrite newer refresh`() =
        runTest(testDispatcher) {
            val store = FakeSecretStore()
            val firstGate = CompletableDeferred<Unit>()
            val secondGate = CompletableDeferred<Unit>()
            var callCount = 0
            val repo =
                EncryptedMyTripsRepository(
                    api =
                        RemoteMyTripsApi(
                            FakeHttpClient {
                                callCount += 1
                                if (callCount == 1) {
                                    firstGate.await()
                                    HttpResponse(200, tripResponseJson(id = "older"))
                                } else {
                                    secondGate.await()
                                    HttpResponse(200, tripResponseJson(id = "newer"))
                                }
                            },
                        ),
                    secretStore = store,
                    dispatchers = dispatchers,
                )

            val first = async { repo.refreshTrips() }
            runCurrent()
            val second = async { repo.refreshTrips() }
            runCurrent()
            secondGate.complete(Unit)
            second.await()
            firstGate.complete(Unit)
            val firstResult = first.await()

            assertEquals(listOf("newer"), firstResult.map { it.id })
            assertEquals(listOf("newer"), repo.cachedTrips()?.map { it.id })
        }

    @Test
    fun `in-flight refresh does not overwrite local saveTrips update`() =
        runTest(testDispatcher) {
            val store = FakeSecretStore()
            val gate = CompletableDeferred<Unit>()
            val repo =
                EncryptedMyTripsRepository(
                    api =
                        RemoteMyTripsApi(
                            FakeHttpClient {
                                gate.await()
                                HttpResponse(200, tripResponseJson(id = "behia"))
                            },
                        ),
                    secretStore = store,
                    dispatchers = dispatchers,
                )

            val refresh = async { repo.refreshTrips() }
            runCurrent()
            repo.saveTrips(listOf(sampleTrip(packed = setOf("b1"))))
            gate.complete(Unit)
            val returned = refresh.await()

            assertEquals(setOf("b1"), returned.single().packed)
            assertEquals(setOf("b1"), repo.cachedTrips()?.single()?.packed)
        }

    @Test
    fun `cachedTrips returns null when stored json is corrupt`() =
        runTest(testDispatcher) {
            val store = FakeSecretStore()
            store.put("my_trips.cache.v1", "{not-valid-json")
            val repo =
                EncryptedMyTripsRepository(
                    api = RemoteMyTripsApi(FakeHttpClient { HttpResponse(200, "[]") }),
                    secretStore = store,
                    dispatchers = dispatchers,
                )

            assertNull(repo.cachedTrips())
        }

    @Test
    fun `refreshTrips returns fetched trips when cache write throws`() =
        runTest(testDispatcher) {
            val store = FakeSecretStore(failOnPut = true)
            val repo =
                EncryptedMyTripsRepository(
                    api =
                        RemoteMyTripsApi(
                            FakeHttpClient { HttpResponse(200, tripResponseJson(id = "behia")) },
                        ),
                    secretStore = store,
                    dispatchers = dispatchers,
                )

            val loaded = repo.refreshTrips()

            assertEquals(listOf("behia"), loaded.map { it.id })
            assertNull(repo.cachedTrips())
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

            repo.saveTrips(listOf(sampleTrip(packed = setOf("b1"), remind = true)))
            val restored = repo.cachedTrips()?.single()

            assertEquals(setOf("b1"), restored?.packed)
            assertEquals(true, restored?.remindNightBefore)
        }

    @Test
    fun `remote api attaches bearer token and encodes packed and reminder PUT requests`() =
        runTest(testDispatcher) {
            val requests = mutableListOf<HttpRequest>()
            val api =
                RemoteMyTripsApi(
                    client =
                        FakeHttpClient { request ->
                            requests += request
                            if (request.method == HttpMethod.GET) {
                                HttpResponse(statusCode = 200, body = "[]")
                            } else {
                                HttpResponse(statusCode = 204, body = "")
                            }
                        },
                    tokenProvider = { "session-token" },
                )

            api.trips()
            api.setPacked(packed = true, itemId = "item 1", registrationId = "reg-1")
            api.setReminder(isOn = true, registrationId = "reg-1")

            assertEquals("Bearer session-token", requests[0].headers["Authorization"])
            assertEquals(HttpMethod.PUT, requests[1].method)
            assertEquals("Bearer session-token", requests[1].headers["Authorization"])
            assertEquals("me/registrations/reg-1/packed/item%201", requests[1].path)
            assertEquals("""{"packed":true}""", requests[1].body)
            assertEquals(HttpMethod.PUT, requests[2].method)
            assertEquals("Bearer session-token", requests[2].headers["Authorization"])
            assertEquals("me/registrations/reg-1/reminder", requests[2].path)
            assertEquals("""{"on":true}""", requests[2].body)
        }

    private fun sampleTrip(
        packed: Set<String> = emptySet(),
        remind: Boolean = false,
    ): MyTrip =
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
            packed = packed,
            remindNightBefore = remind,
        )

    private fun tripResponseJson(id: String): String =
        """
        [
          {
            "registration": {"id": "reg-$id", "status": "going", "waiverSigned": true, "paid": false},
            "event": {
              "id": "$id",
              "kind": "trip",
              "name": "Trip $id",
              "startsAt": "2026-12-12T00:00:00Z",
              "endsAt": "2026-12-14T10:00:00Z"
            }
          }
        ]
        """.trimIndent()

    private class FakeSecretStore(
        private val failOnPut: Boolean = false,
    ) : SecretStore {
        private val map = mutableMapOf<String, String>()

        override suspend fun get(key: String): String? = map[key]

        override suspend fun put(
            key: String,
            value: String,
        ) {
            if (failOnPut) throw IOException("disk full")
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
}
