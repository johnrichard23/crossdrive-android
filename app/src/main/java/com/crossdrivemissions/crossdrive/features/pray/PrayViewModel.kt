package com.crossdrivemissions.crossdrive.features.pray

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.PrayFeed
import com.crossdrivemissions.crossdrive.networking.NetworkError
import com.crossdrivemissions.crossdrive.networking.PrayerApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PrayViewModel(
    private val prayerApi: PrayerApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PrayUiState())
    val uiState: StateFlow<PrayUiState> = _uiState.asStateFlow()

    private var loadToken = 0
    private var loadJob: Job? = null
    private val inFlightPrayIds = mutableSetOf<String>()

    fun load(forceReload: Boolean = false) {
        val current = _uiState.value
        if (current.loadState is LoadState.Loaded && !forceReload) return

        loadJob?.cancel()
        loadToken += 1
        val token = loadToken
        val hadContent = current.loadState.valueOrNull != null
        _uiState.update { state ->
            state.copy(loadState = if (hadContent) state.loadState else LoadState.Loading)
        }

        loadJob =
            viewModelScope.launch(dispatchers.main) {
                val result = runCatching { prayerApi.feed() }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { feed ->
                        _uiState.update { state ->
                            val existingPrayed = state.feed?.prayedToday.orEmpty()
                            val merged = existingPrayed.fold(feed) { acc, id -> acc.markPrayed(id) }
                            state.copy(loadState = LoadState.Loaded(merged))
                        }
                    }.onFailure { throwable ->
                        val error = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
                        handleLoadFailure(error = error, hadContent = hadContent)
                    }
            }
    }

    fun onConnectionRestored() {
        when (_uiState.value.loadState) {
            is LoadState.Offline, is LoadState.Failed -> load()
            is LoadState.Loading, is LoadState.Loaded -> Unit
        }
    }

    fun markPrayed(id: String) {
        val currentFeed = _uiState.value.feed ?: return
        if (currentFeed.hasPrayed(id) || id in inFlightPrayIds) return

        inFlightPrayIds.add(id)
        _uiState.update { state ->
            val feed = state.feed ?: return@update state
            state.copy(loadState = LoadState.Loaded(feed.markPrayed(id)))
        }

        viewModelScope.launch(dispatchers.main) {
            val result = runCatching { prayerApi.markPrayed(id) }
            result.onFailure { if (it is CancellationException) throw it }
            inFlightPrayIds.remove(id)
            result.onFailure {
                _uiState.update { state ->
                    val feed = state.feed ?: return@update state.copy(toast = PrayToast.PrayFailed)
                    state.copy(
                        loadState = LoadState.Loaded(revertPrayed(feed, id)),
                        toast = PrayToast.PrayFailed,
                    )
                }
            }
        }
    }

    private fun revertPrayed(
        feed: PrayFeed,
        id: String,
    ): PrayFeed {
        if (id !in feed.prayedToday) return feed
        return feed.copy(
            today =
                feed.today?.let { item ->
                    if (item.id == id) item.copy(prayedCount = (item.prayedCount - 1).coerceAtLeast(0)) else item
                },
            nation =
                feed.nation?.let { item ->
                    if (item.id == id) item.copy(prayedCount = (item.prayedCount - 1).coerceAtLeast(0)) else item
                },
            requests =
                feed.requests.map { item ->
                    if (item.id == id) item.copy(prayedCount = (item.prayedCount - 1).coerceAtLeast(0)) else item
                },
            prayedToday = feed.prayedToday - id,
        )
    }

    fun consumeToast() {
        _uiState.update { it.copy(toast = null) }
    }

    private fun handleLoadFailure(
        error: NetworkError,
        hadContent: Boolean,
    ) {
        when (error) {
            is NetworkError.Decoding -> AppLog.warn(domain = "pray", code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = "pray", code = "unexpected_error")
            else -> Unit
        }
        if (!hadContent) {
            val failureState =
                if (error is NetworkError.Offline) {
                    LoadState.Offline
                } else {
                    LoadState.Failed(error.message.orEmpty())
                }
            _uiState.update { it.copy(loadState = failureState) }
        }
    }

    companion object {
        fun factory(
            prayerApi: PrayerApi,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PrayViewModel(prayerApi, dispatchers) as T
            }
    }
}
