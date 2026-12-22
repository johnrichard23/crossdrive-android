package com.crossdrivemissions.crossdrive.features.stories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.networking.NetworkError
import com.crossdrivemissions.crossdrive.networking.StoriesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StoriesViewModel(
    private val storiesApi: StoriesApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(StoriesUiState())
    val uiState: StateFlow<StoriesUiState> = _uiState.asStateFlow()

    private var loadToken = 0
    private var loadJob: Job? = null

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
                val result = runCatching { storiesApi.stories() }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { page ->
                        _uiState.update {
                            it.copy(
                                loadState = LoadState.Loaded(page.items),
                                nextCursor = page.nextCursor,
                                isLoadingMore = false,
                                loadMoreFailed = false,
                            )
                        }
                    }.onFailure { throwable ->
                        val error = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
                        handleLoadFailure(error = error, hadContent = hadContent)
                    }
            }
    }

    fun loadMore() {
        val current = _uiState.value
        val cursor = current.nextCursor
        val existing = current.loadState.valueOrNull
        if (cursor == null || existing == null || current.isLoadingMore) return

        val token = loadToken
        _uiState.update { it.copy(isLoadingMore = true, loadMoreFailed = false) }
        viewModelScope.launch(dispatchers.main) {
            val result = runCatching { storiesApi.stories(cursor = cursor) }
            result.onFailure { if (it is CancellationException) throw it }
            if (token != loadToken) return@launch
            result
                .onSuccess { page ->
                    _uiState.update { state ->
                        val currentItems = state.loadState.valueOrNull.orEmpty()
                        val seenIds = currentItems.mapTo(mutableSetOf()) { it.id }
                        val merged = currentItems + page.items.filterNot { it.id in seenIds }
                        state.copy(
                            loadState = LoadState.Loaded(merged),
                            nextCursor = page.nextCursor,
                            isLoadingMore = false,
                            loadMoreFailed = false,
                        )
                    }
                }.onFailure {
                    _uiState.update { it.copy(isLoadingMore = false, loadMoreFailed = true) }
                }
        }
    }

    fun onConnectionRestored() {
        when (_uiState.value.loadState) {
            is LoadState.Offline, is LoadState.Failed -> load()
            is LoadState.Loading, is LoadState.Loaded -> Unit
        }
    }

    private fun handleLoadFailure(
        error: NetworkError,
        hadContent: Boolean,
    ) {
        when (error) {
            is NetworkError.Decoding -> AppLog.warn(domain = "stories", code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = "stories", code = "unexpected_error")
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
            storiesApi: StoriesApi,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    StoriesViewModel(storiesApi, dispatchers) as T
            }
    }
}

class StoryDetailViewModel(
    private val storyId: String,
    private val storiesApi: StoriesApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(StoryDetailUiState())
    val uiState: StateFlow<StoryDetailUiState> = _uiState.asStateFlow()

    private var loadToken = 0
    private var loadJob: Job? = null

    fun load(forceReload: Boolean = false) {
        val current = _uiState.value
        if (current.loadState is LoadState.Loaded && !forceReload) return

        loadJob?.cancel()
        loadToken += 1
        val token = loadToken
        val hadContent = current.loadState.valueOrNull != null
        _uiState.update { state ->
            state.copy(
                loadState = if (hadContent) state.loadState else LoadState.Loading,
                isUnavailable = false,
            )
        }

        loadJob =
            viewModelScope.launch(dispatchers.main) {
                val result = runCatching { storiesApi.story(storyId) }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { story ->
                        _uiState.update { it.copy(loadState = LoadState.Loaded(story), isUnavailable = false) }
                    }.onFailure { throwable ->
                        val error = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
                        handleFailure(error = error, hadContent = hadContent)
                    }
            }
    }

    fun onConnectionRestored() {
        when (_uiState.value.loadState) {
            is LoadState.Offline, is LoadState.Failed -> if (!_uiState.value.isUnavailable) load()
            is LoadState.Loading, is LoadState.Loaded -> Unit
        }
    }

    private fun handleFailure(
        error: NetworkError,
        hadContent: Boolean,
    ) {
        when (error) {
            is NetworkError.Decoding -> AppLog.warn(domain = "story_detail", code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = "story_detail", code = "unexpected_error")
            else -> Unit
        }
        if (!hadContent) {
            val isNotFound =
                error is NetworkError.NotFound ||
                    (error is NetworkError.Http && error.statusCode == HTTP_NOT_FOUND)
            val failureState =
                if (error is NetworkError.Offline) {
                    LoadState.Offline
                } else {
                    LoadState.Failed(error.message.orEmpty())
                }
            _uiState.update { it.copy(loadState = failureState, isUnavailable = isNotFound) }
        }
    }

    companion object {
        private const val HTTP_NOT_FOUND = 404

        fun factory(
            storyId: String,
            storiesApi: StoriesApi,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    StoryDetailViewModel(storyId, storiesApi, dispatchers) as T
            }
    }
}
