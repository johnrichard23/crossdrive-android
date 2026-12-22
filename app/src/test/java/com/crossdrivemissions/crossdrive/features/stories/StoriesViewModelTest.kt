package com.crossdrivemissions.crossdrive.features.stories

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Story
import com.crossdrivemissions.crossdrive.models.StoryKind
import com.crossdrivemissions.crossdrive.networking.HttpClient
import com.crossdrivemissions.crossdrive.networking.HttpMethod
import com.crossdrivemissions.crossdrive.networking.HttpRequest
import com.crossdrivemissions.crossdrive.networking.HttpResponse
import com.crossdrivemissions.crossdrive.networking.NetworkError
import com.crossdrivemissions.crossdrive.networking.RemoteStoriesApi
import com.crossdrivemissions.crossdrive.networking.StoriesApi
import com.crossdrivemissions.crossdrive.networking.StoriesPage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class StoriesViewModelTest {
    @get:Rule
    val mainDispatcherRule = StoriesMainDispatcherRule()

    @Test
    fun `stories load fetches stories and transitions to loaded`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeStoriesApi(listResponder = { StoriesPage(items = StoriesSampleData.guestStories) })
            val vm = StoriesViewModel(api, StoriesTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()

            val loaded = vm.uiState.value.loadState as LoadState.Loaded
            assertEquals(StoriesSampleData.guestStories.size, loaded.value.size)
        }

    @Test
    fun `stories loadMore appends next page and deduplicates existing ids`() =
        runTest(mainDispatcherRule.dispatcher) {
            val first = StoriesSampleData.guestStories.take(2)
            val second = listOf(StoriesSampleData.guestStories[1], StoriesSampleData.guestStories[2])
            val api =
                FakeStoriesApi(
                    listResponder = { cursor ->
                        if (cursor == null) {
                            StoriesPage(items = first, nextCursor = "page-2")
                        } else {
                            StoriesPage(items = second, nextCursor = null)
                        }
                    },
                )
            val vm = StoriesViewModel(api, StoriesTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            assertEquals("page-2", vm.uiState.value.nextCursor)

            vm.loadMore()
            advanceUntilIdle()

            assertEquals(3, vm.uiState.value.loadState.valueOrNull?.size)
            assertNull(vm.uiState.value.nextCursor)
            assertFalse(vm.uiState.value.isLoadingMore)
            assertFalse(vm.uiState.value.loadMoreFailed)
        }

    @Test
    fun `stories load shows offline state and retries on reconnect`() =
        runTest(mainDispatcherRule.dispatcher) {
            var shouldFail = true
            val api =
                FakeStoriesApi(
                    listResponder = {
                        if (shouldFail) throw NetworkError.Offline()
                        StoriesPage(items = StoriesSampleData.guestStories)
                    },
                )
            val vm = StoriesViewModel(api, StoriesTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            assertEquals(LoadState.Offline, vm.uiState.value.loadState)

            shouldFail = false
            vm.onConnectionRestored()
            advanceUntilIdle()
            assertTrue(vm.uiState.value.loadState is LoadState.Loaded)
        }

    @Test
    fun `story detail marks not found as unavailable and skips reconnect retry`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeStoriesApi(detailResponder = { throw NetworkError.NotFound() })
            val vm = StoryDetailViewModel("missing", api, StoriesTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            assertTrue(vm.uiState.value.isUnavailable)
            assertEquals(1, api.detailCalls)

            vm.onConnectionRestored()
            advanceUntilIdle()
            assertEquals(1, api.detailCalls)
        }

    @Test
    fun `remote stories api passes cursor decodes story and enforces https and consent`() =
        runTest(mainDispatcherRule.dispatcher) {
            val client = FakeStoriesHttpClient(pageBody = SAMPLE_STORIES_PAGE_JSON, detailBody = SAMPLE_STORY_JSON)
            val api = RemoteStoriesApi(client = client)

            val page = api.stories(cursor = "page-2")
            val pagePath = client.lastRequest?.path
            val story = api.story("behia-story")

            assertEquals("stories?cursor=page-2", pagePath)
            assertEquals(1, page.items.size)
            assertNull(page.nextCursor)
            assertEquals(StoryKind.Trip, story.kind)
            assertEquals(1, story.media.size)
            assertFalse(story.media.first().hasConsent)
            assertTrue(story.consentedMedia.isEmpty())
            assertEquals("behia", story.nextTrip?.eventId)
        }
}

private val SAMPLE_STORIES_PAGE_JSON =
    """
    {
      "items": [$SAMPLE_STORY_JSON],
      "nextCursor": null
    }
    """.trimIndent()

private const val SAMPLE_STORY_JSON =
    """
    {
      "id": "behia-story",
      "kind": "trip",
      "title": "Kwento ng Behia",
      "summary": "A weekend on Bagatao.",
      "publishedAt": "2026-11-20T08:00:00Z",
      "media": [
        {"id": "p1", "kind": "photo", "hasConsent": false, "url": "https://images.example/1.jpg"},
        {"id": "p2", "kind": "photo", "hasConsent": true, "url": "http://insecure.example/2.jpg"}
      ],
      "nextTrip": {
        "id": "behia",
        "kind": "trip",
        "title": "Behia Mission Trip",
        "startsAt": "2026-12-11T22:00:00Z",
        "endsAt": "2026-12-14T10:00:00Z"
      }
    }
    """

private class FakeStoriesApi(
    private val listResponder: suspend (String?) -> StoriesPage = { StoriesPage(emptyList()) },
    private val detailResponder: suspend (String) -> Story = { throw NetworkError.NotFound() },
) : StoriesApi {
    var detailCalls: Int = 0
        private set

    override suspend fun stories(cursor: String?): StoriesPage = listResponder(cursor)

    override suspend fun story(id: String): Story {
        detailCalls += 1
        return detailResponder(id)
    }
}

private class FakeStoriesHttpClient(
    private val pageBody: String,
    private val detailBody: String,
) : HttpClient {
    var lastRequest: HttpRequest? = null
        private set

    override suspend fun send(request: HttpRequest): HttpResponse {
        lastRequest = request
        return if (request.method == HttpMethod.GET && request.path.startsWith("stories/")) {
            HttpResponse(statusCode = 200, body = detailBody)
        } else {
            HttpResponse(statusCode = 200, body = pageBody)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StoriesMainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class StoriesTestDispatchers(
    dispatcher: CoroutineDispatcher,
) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}
