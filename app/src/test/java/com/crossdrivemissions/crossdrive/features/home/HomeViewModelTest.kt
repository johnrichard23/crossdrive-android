package com.crossdrivemissions.crossdrive.features.home

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.networking.HomeApi
import com.crossdrivemissions.crossdrive.networking.HttpClient
import com.crossdrivemissions.crossdrive.networking.HttpRequest
import com.crossdrivemissions.crossdrive.networking.HttpResponse
import com.crossdrivemissions.crossdrive.networking.NetworkError
import com.crossdrivemissions.crossdrive.networking.RemoteHomeApi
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
class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = HomeMainDispatcherRule()

    @Test
    fun `load fetches home feed and transitions from loading to loaded`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeHomeApi { HomeSampleData.guestFeed }
            val vm = HomeViewModel(api, HomeTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()

            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals("behia", loaded.value.nextTrip?.eventId)
            assertFalse(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `load shows offline state when network is offline`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeHomeApi { throw NetworkError.Offline() }
            val vm = HomeViewModel(api, HomeTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()

            assertEquals(LoadState.Offline, vm.uiState.value.loadState)
        }

    @Test
    fun `load shows failed state on server error`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeHomeApi { throw NetworkError.Http(statusCode = 500) }
            val vm = HomeViewModel(api, HomeTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()

            assertTrue(vm.uiState.value.loadState is LoadState.Failed)
        }

    @Test
    fun `forceReload keeps existing content when refresh fails`() =
        runTest(mainDispatcherRule.dispatcher) {
            var shouldFail = false
            val api =
                FakeHomeApi {
                    if (shouldFail) throw NetworkError.Offline()
                    HomeSampleData.guestFeed
                }
            val vm = HomeViewModel(api, HomeTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            shouldFail = true

            vm.load(forceReload = true)
            advanceUntilIdle()

            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals("behia", loaded.value.nextTrip?.eventId)
            assertFalse(vm.uiState.value.isRefreshing)
        }

    @Test
    fun `onConnectionRestored retries from offline state only`() =
        runTest(mainDispatcherRule.dispatcher) {
            var fail = true
            val api =
                FakeHomeApi {
                    if (fail) throw NetworkError.Offline()
                    HomeSampleData.guestFeed
                }
            val vm = HomeViewModel(api, HomeTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            assertEquals(1, api.calls)

            fail = false
            vm.onConnectionRestored()
            advanceUntilIdle()
            assertEquals(2, api.calls)
            assertTrue(vm.uiState.value.loadState is LoadState.Loaded)

            vm.onConnectionRestored()
            advanceUntilIdle()
            assertEquals(2, api.calls)
        }

    @Test
    fun `load ignores stale response when a newer load finishes first`() =
        runTest(mainDispatcherRule.dispatcher) {
            val firstGate = CompletableDeferred<HomeFeedUi>()
            val secondGate = CompletableDeferred<HomeFeedUi>()
            var call = 0
            val api =
                FakeHomeApi {
                    call += 1
                    if (call == 1) withContext(NonCancellable) { firstGate.await() } else secondGate.await()
                }
            val vm = HomeViewModel(api, HomeTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            runCurrent()
            vm.load(forceReload = true)
            secondGate.complete(HomeSampleData.guestFeed.copy(nextTrip = null))
            advanceUntilIdle()
            firstGate.complete(HomeSampleData.guestFeed)
            advanceUntilIdle()

            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertNull(loaded.value.nextTrip)
        }

    @Test
    fun `remote home api decodes feed and strips unconsented or non-https urls`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = RemoteHomeApi(client = FakeHttpClient(SAMPLE_HOME_JSON))

            val feed = api.home()

            assertEquals("Magallanes to Bagatao Island", feed.nextTrip?.placeLine)
            assertEquals("Going", feed.nextTrip?.statusChip)
            assertNull(feed.nextTrip?.heroImageUrl)
            assertNull(feed.latestStory?.imageUrl)
            assertTrue(feed.latestStory?.hasFilm == true)
            assertEquals("Camp", feed.earlierStories.first().kindLabel)
            assertEquals("https://images.example/camp.jpg", feed.earlierStories.first().imageUrl)
        }
}

private val SAMPLE_HOME_JSON =
    """
    {
      "nextTrip": {
        "event": {
          "id": "behia",
          "kind": "trip",
          "title": "Behia Mission Trip",
          "place": "Bagatao Island",
          "startsAt": "2026-12-11T22:00:00Z",
          "endsAt": "2026-12-14T10:00:00Z",
          "fee": {"amountMinor": 150000, "currency": "PHP"},
          "capacity": 34,
          "registeredCount": 22,
          "status": "open",
          "heroImageURL": "http://insecure.example/hero.jpg"
        },
        "fromPlace": "Magallanes",
        "me": {"status": "going", "paid": false}
      },
      "latestStory": {
        "id": "s1",
        "title": "Kwento",
        "quote": "Salamat.",
        "imageURL": "https://images.example/story.jpg",
        "filmURL": "https://www.facebook.com/example",
        "hasConsent": false
      },
      "earlierStories": [
        {
          "id": "s2",
          "kind": "camp",
          "title": "Camp Story",
          "imageURL": "https://images.example/camp.jpg",
          "hasConsent": true
        }
      ]
    }
    """.trimIndent()

private class FakeHomeApi(
    private val responder: suspend () -> HomeFeedUi,
) : HomeApi {
    var calls: Int = 0
        private set

    override suspend fun home(): HomeFeedUi {
        calls += 1
        return responder()
    }
}

private class FakeHttpClient(
    private val body: String,
) : HttpClient {
    override suspend fun send(request: HttpRequest): HttpResponse = HttpResponse(statusCode = 200, body = body)
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeMainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class HomeTestDispatchers(
    dispatcher: CoroutineDispatcher,
) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}
