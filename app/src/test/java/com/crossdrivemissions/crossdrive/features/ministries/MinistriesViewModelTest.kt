package com.crossdrivemissions.crossdrive.features.ministries

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Ministry
import com.crossdrivemissions.crossdrive.models.MinistryDetail
import com.crossdrivemissions.crossdrive.models.MinistryKind
import com.crossdrivemissions.crossdrive.models.PrayFeed
import com.crossdrivemissions.crossdrive.networking.HttpClient
import com.crossdrivemissions.crossdrive.networking.HttpMethod
import com.crossdrivemissions.crossdrive.networking.HttpRequest
import com.crossdrivemissions.crossdrive.networking.HttpResponse
import com.crossdrivemissions.crossdrive.networking.MinistriesApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import com.crossdrivemissions.crossdrive.networking.PrayerApi
import com.crossdrivemissions.crossdrive.networking.RemoteMinistriesApi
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
class MinistriesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MinistriesMainDispatcherRule()

    @Test
    fun `ministries load fetches list and filters by selected kind`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeMinistriesApi(listResponder = { MinistriesSampleData.guestMinistries })
            val vm = MinistriesViewModel(api, MinistriesTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            vm.selectKind(MinistryKind.Skill)

            assertEquals(MinistryKind.Skill, vm.uiState.value.effectiveKind)
            assertEquals(1, vm.uiState.value.sections.size)
            assertEquals(3, vm.uiState.value.sections.first().ministries.size)
        }

    @Test
    fun `ministries load shows offline state and retries on reconnect`() =
        runTest(mainDispatcherRule.dispatcher) {
            var shouldFail = true
            val api =
                FakeMinistriesApi(
                    listResponder = {
                        if (shouldFail) throw NetworkError.Offline()
                        MinistriesSampleData.guestMinistries
                    },
                )
            val vm = MinistriesViewModel(api, MinistriesTestDispatchers(mainDispatcherRule.dispatcher))

            vm.load()
            advanceUntilIdle()
            assertEquals(LoadState.Offline, vm.uiState.value.loadState)

            shouldFail = false
            vm.onConnectionRestored()
            advanceUntilIdle()
            assertTrue(vm.uiState.value.loadState is LoadState.Loaded)
        }

    @Test
    fun `ministry detail marks not found as unavailable and skips reconnect retry`() =
        runTest(mainDispatcherRule.dispatcher) {
            val api = FakeMinistriesApi(detailResponder = { throw NetworkError.NotFound() })
            val vm =
                MinistryDetailViewModel(
                    ministryId = "missing",
                    ministriesApi = api,
                    prayerApi = FakeMinistriesPrayerApi(),
                    dispatchers = MinistriesTestDispatchers(mainDispatcherRule.dispatcher),
                )

            vm.load()
            advanceUntilIdle()
            assertTrue(vm.uiState.value.isUnavailable)
            assertEquals(1, api.detailCalls)

            vm.onConnectionRestored()
            advanceUntilIdle()
            assertEquals(1, api.detailCalls)
        }

    @Test
    fun `ministry detail markPrayed updates optimistically and rolls back on failure`() =
        runTest(mainDispatcherRule.dispatcher) {
            val detail = checkNotNull(MinistryDetailSampleData.detailFor("bible-studies"))
            val api = FakeMinistriesApi(detailResponder = { detail })
            val prayerApi = FakeMinistriesPrayerApi(prayResponder = { throw NetworkError.Offline() })
            val vm =
                MinistryDetailViewModel(
                    ministryId = "bible-studies",
                    ministriesApi = api,
                    prayerApi = prayerApi,
                    dispatchers = MinistriesTestDispatchers(mainDispatcherRule.dispatcher),
                )

            vm.load()
            advanceUntilIdle()
            val initialCount = detail.prayer?.prayedCount ?: 0

            vm.markPrayed()
            advanceUntilIdle()

            assertFalse(vm.uiState.value.hasPrayed)
            assertTrue(vm.uiState.value.prayFailed)
            assertEquals(initialCount, vm.uiState.value.loadState.valueOrNull?.prayer?.prayedCount)
            assertEquals(listOf("p1"), prayerApi.prayedIds)

            vm.consumePrayError()
            assertFalse(vm.uiState.value.prayFailed)
        }

    @Test
    fun `remote ministries api decodes list and detail and filters non-https urls`() =
        runTest(mainDispatcherRule.dispatcher) {
            val client = FakeMinistriesHttpClient(listBody = SAMPLE_MINISTRIES_JSON, detailBody = SAMPLE_DETAIL_JSON)
            val api = RemoteMinistriesApi(client = client)

            val list = api.ministries()
            val detail = api.ministry("bible-studies")

            assertEquals(1, list.size)
            assertEquals(MinistryKind.BibleStudy, list.first().kind)
            assertNull(list.first().imageUrl)
            assertEquals(1, detail.photos.size)
            assertEquals("u1", detail.updates.first().id)
            assertEquals("p1", detail.prayer?.id)
            assertEquals(1_200_000L, detail.need?.raised?.amountMinor)
        }
}

private val SAMPLE_MINISTRIES_JSON =
    """
    [
      {
        "id": "bible-studies",
        "kind": "bibleStudy",
        "name": "Gatbo",
        "schedule": "Every week",
        "place": "Bacon, Sorsogon City",
        "imageURL": "http://insecure.example/hero.jpg",
        "photos": ["https://images.example/1.jpg"]
      }
    ]
    """.trimIndent()

private val SAMPLE_DETAIL_JSON =
    """
    {
      "ministry": {
        "id": "bible-studies",
        "kind": "bibleStudy",
        "name": "Gatbo"
      },
      "photos": [
        {"url": "https://images.example/1.jpg", "caption": "Reading together"},
        {"url": "http://insecure.example/2.jpg", "caption": "Filtered"}
      ],
      "updates": [
        {"id": "u1", "postedAt": "2026-11-09T02:00:00Z", "text": "Psalm 23 study."}
      ],
      "prayer": {"id": "p1", "body": "For families.", "prayedCount": 31},
      "need": {
        "title": "Bibles",
        "raised": {"amountMinor": 1200000, "currency": "PHP"},
        "goal": {"amountMinor": 3000000, "currency": "PHP"}
      }
    }
    """.trimIndent()

private class FakeMinistriesApi(
    private val listResponder: suspend () -> List<Ministry> = { emptyList() },
    private val detailResponder: suspend (String) -> MinistryDetail = { throw NetworkError.NotFound() },
) : MinistriesApi {
    var detailCalls: Int = 0
        private set

    override suspend fun ministries(): List<Ministry> = listResponder()

    override suspend fun ministry(id: String): MinistryDetail {
        detailCalls += 1
        return detailResponder(id)
    }
}

private class FakeMinistriesPrayerApi(
    private val prayResponder: suspend (String) -> Unit = {},
) : PrayerApi {
    val prayedIds = mutableListOf<String>()

    override suspend fun feed(): PrayFeed = PrayFeed()

    override suspend fun markPrayed(id: String) {
        prayedIds.add(id)
        prayResponder(id)
    }
}

private class FakeMinistriesHttpClient(
    private val listBody: String,
    private val detailBody: String,
) : HttpClient {
    override suspend fun send(request: HttpRequest): HttpResponse =
        if (request.method == HttpMethod.GET && request.path == "ministries") {
            HttpResponse(statusCode = 200, body = listBody)
        } else {
            HttpResponse(statusCode = 200, body = detailBody)
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MinistriesMainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class MinistriesTestDispatchers(
    dispatcher: CoroutineDispatcher,
) : DispatcherProvider {
    override val main: CoroutineDispatcher = dispatcher
    override val io: CoroutineDispatcher = dispatcher
    override val default: CoroutineDispatcher = dispatcher
}
