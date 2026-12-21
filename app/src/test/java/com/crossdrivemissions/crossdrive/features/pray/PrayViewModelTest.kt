package com.crossdrivemissions.crossdrive.features.pray

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.PrayFeed
import com.crossdrivemissions.crossdrive.networking.HttpClient
import com.crossdrivemissions.crossdrive.networking.HttpMethod
import com.crossdrivemissions.crossdrive.networking.HttpRequest
import com.crossdrivemissions.crossdrive.networking.HttpResponse
import com.crossdrivemissions.crossdrive.networking.NetworkError
import com.crossdrivemissions.crossdrive.networking.PrayerApi
import com.crossdrivemissions.crossdrive.networking.RemotePrayerApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class PrayViewModelTest {
    @get:Rule
    val mainDispatcherRule = PrayMainDispatcherRule()

    @Test
    fun `load fetches prayer feed and transitions from loading to loaded`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakePrayerApi(feedResponder = { PraySampleData.guestFeed() })
            val vm = PrayViewModel(api, PrayTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()

            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals("pray-behia-seas", loaded.value.today?.id)
            assertEquals(3, loaded.value.requests.size)
        }

    @Test
    fun `load shows offline state when network is offline`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakePrayerApi(feedResponder = { throw NetworkError.Offline() })
            val vm = PrayViewModel(api, PrayTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()

            assertEquals(LoadState.Offline, vm.uiState.value.loadState)
        }

    @Test
    fun `load shows failed state on server error`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakePrayerApi(feedResponder = { throw NetworkError.Http(statusCode = 500) })
            val vm = PrayViewModel(api, PrayTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()

            assertTrue(vm.uiState.value.loadState is LoadState.Failed)
        }

    @Test
    fun `onConnectionRestored retries from offline state only`() =
        runTest(mainDispatcherRule.dispatcher) {
            var shouldFail = true
            val api =
                FakePrayerApi(
                    feedResponder = {
                        if (shouldFail) throw NetworkError.Offline()
                        PraySampleData.guestFeed()
                    },
                )
            val vm = PrayViewModel(api, PrayTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            assertEquals(1, api.feedCalls)

            shouldFail = false
            vm.onConnectionRestored()
            advanceUntilIdle()
            assertEquals(2, api.feedCalls)
            assertTrue(vm.uiState.value.loadState is LoadState.Loaded)

            vm.onConnectionRestored()
            advanceUntilIdle()
            assertEquals(2, api.feedCalls)
        }

    @Test
    fun `markPrayed updates optimistically and deduplicates duplicate taps`() =
        runTest(mainDispatcherRule.dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val api =
                FakePrayerApi(
                    feedResponder = { PraySampleData.guestFeed() },
                    prayResponder = { gate.await() },
                )
            val vm = PrayViewModel(api, PrayTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            val beforeCount = vm.uiState.value.feed?.today?.prayedCount ?: 0

            vm.markPrayed("pray-behia-seas")
            vm.markPrayed("pray-behia-seas")
            runCurrent()

            assertEquals(beforeCount + 1, vm.uiState.value.feed?.today?.prayedCount)
            assertTrue(vm.uiState.value.feed?.hasPrayed("pray-behia-seas") == true)
            assertEquals(listOf("pray-behia-seas"), api.prayedIds)

            gate.complete(Unit)
            advanceUntilIdle()
            assertNull(vm.uiState.value.toast)
        }

    @Test
    fun `markPrayed rolls back only the failed item and emits toast`() =
        runTest(mainDispatcherRule.dispatcher) {
            val failGate = CompletableDeferred<Unit>()
            val api =
                FakePrayerApi(
                    feedResponder = { PraySampleData.guestFeed() },
                    prayResponder = { id ->
                        if (id == "pray-behia-seas") {
                            failGate.await()
                            throw NetworkError.Offline()
                        }
                    },
                )
            val vm = PrayViewModel(api, PrayTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            val todayBefore = vm.uiState.value.feed?.today?.prayedCount ?: 0

            vm.markPrayed("pray-behia-seas")
            vm.markPrayed("pray-gatbo-families")
            runCurrent()

            failGate.complete(Unit)
            advanceUntilIdle()

            assertEquals(todayBefore, vm.uiState.value.feed?.today?.prayedCount)
            assertFalse(vm.uiState.value.feed?.hasPrayed("pray-behia-seas") == true)
            assertTrue(vm.uiState.value.feed?.hasPrayed("pray-gatbo-families") == true)
            assertEquals(PrayToast.PrayFailed, vm.uiState.value.toast)
        }

    @Test
    fun `load ignores stale response when a newer load finishes first`() =
        runTest(mainDispatcherRule.dispatcher) {
            val firstGate = CompletableDeferred<PrayFeed>()
            val secondGate = CompletableDeferred<PrayFeed>()
            var call = 0
            val api =
                FakePrayerApi(
                    feedResponder = {
                        call += 1
                        if (call == 1) withContext(NonCancellable) { firstGate.await() } else secondGate.await()
                    },
                )
            val vm = PrayViewModel(api, PrayTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            runCurrent()
            vm.load(forceReload = true)
            secondGate.complete(PraySampleData.guestFeed().copy(today = null))
            advanceUntilIdle()
            firstGate.complete(PraySampleData.guestFeed())
            advanceUntilIdle()

            assertNull(vm.uiState.value.feed?.today)
        }

    @Test
    fun `remote prayer api decodes feed enforces https and posts prayed`() =
        runTest(mainDispatcherRule.dispatcher) {
            val client = FakePrayerHttpClient(SAMPLE_PRAYER_JSON)
            val api = RemotePrayerApi(client = client)

            val feed = api.feed()
            api.markPrayed("pray-behia-seas")

            assertEquals("pray-behia-seas", feed.today?.id)
            assertNull(feed.nation?.photoUrl)
            assertNull(feed.nation?.displayPhotoUrl)
            assertEquals("https://joshuaproject.net/people_groups/15394/RP", feed.nation?.safeReadMoreUrl)
            assertEquals(HttpMethod.POST, client.lastRequest?.method)
            assertEquals("prayer/pray-behia-seas/prayed", client.lastRequest?.path)
        }
}

private val SAMPLE_PRAYER_JSON =
    """
    {
      "today": {
        "id": "pray-behia-seas",
        "tag": "For the Behia trip",
        "prayedCount": 48,
        "body": "Safe seas for the boat to Bagatao."
      },
      "nation": {
        "id": "jp-tausug-today",
        "name": "Tausug",
        "country": "Philippines",
        "population": 1300000,
        "percentEvangelical": 0.1,
        "photoURL": "http://insecure.example/photo.jpg",
        "photoLicensed": false,
        "readMoreURL": "https://joshuaproject.net/people_groups/15394/RP",
        "prayedCount": 12
      },
      "requests": [
        {
          "id": "pray-gatbo-families",
          "body": "Families we visit this week.",
          "prayedCount": 31,
          "postedAt": "2026-12-21T04:00:00Z"
        }
      ]
    }
    """.trimIndent()

private class FakePrayerApi(
    private val feedResponder: suspend () -> PrayFeed,
    private val prayResponder: suspend (String) -> Unit = {},
) : PrayerApi {
    var feedCalls: Int = 0
        private set
    val prayedIds = mutableListOf<String>()

    override suspend fun feed(): PrayFeed {
        feedCalls += 1
        return feedResponder()
    }

    override suspend fun markPrayed(id: String) {
        prayedIds.add(id)
        prayResponder(id)
    }
}

private class FakePrayerHttpClient(
    private val getBody: String,
) : HttpClient {
    var lastRequest: HttpRequest? = null
        private set

    override suspend fun send(request: HttpRequest): HttpResponse {
        lastRequest = request
        return if (request.method == HttpMethod.GET) {
            HttpResponse(statusCode = 200, body = getBody)
        } else {
            HttpResponse(statusCode = 200, body = "{}")
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PrayMainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class PrayTestDispatchers(
    dispatcher: CoroutineDispatcher,
) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}
