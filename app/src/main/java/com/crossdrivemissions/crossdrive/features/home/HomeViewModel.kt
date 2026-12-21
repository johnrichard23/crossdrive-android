package com.crossdrivemissions.crossdrive.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.networking.HomeApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val homeApi: HomeApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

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
                isRefreshing = hadContent && forceReload,
            )
        }

        loadJob =
            viewModelScope.launch(dispatchers.main) {
                val result = runCatching { homeApi.home() }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { feed ->
                        _uiState.update { it.copy(loadState = LoadState.Loaded(feed), isRefreshing = false) }
                    }.onFailure { throwable ->
                        val networkError = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
                        handleFailure(error = networkError, hadContent = hadContent)
                    }
            }
    }

    fun onConnectionRestored() {
        when (_uiState.value.loadState) {
            is LoadState.Offline, is LoadState.Failed -> load()
            is LoadState.Loading, is LoadState.Loaded -> Unit
        }
    }

    private fun handleFailure(
        error: NetworkError,
        hadContent: Boolean,
    ) {
        when (error) {
            is NetworkError.Decoding -> AppLog.warn(domain = "home", code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = "home", code = "unexpected_error")
            else -> Unit
        }
        _uiState.update { state ->
            if (hadContent) {
                state.copy(isRefreshing = false)
            } else {
                val failureState =
                    if (error is NetworkError.Offline) {
                        LoadState.Offline
                    } else {
                        LoadState.Failed(error.message.orEmpty())
                    }
                state.copy(loadState = failureState, isRefreshing = false)
            }
        }
    }

    companion object {
        fun factory(
            homeApi: HomeApi,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = HomeViewModel(homeApi, dispatchers) as T
            }
    }
}
