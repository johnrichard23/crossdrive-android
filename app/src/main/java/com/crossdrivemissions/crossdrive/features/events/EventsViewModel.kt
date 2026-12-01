package com.crossdrivemissions.crossdrive.features.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.EventKind
import com.crossdrivemissions.crossdrive.networking.EventsApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EventsViewModel(
    private val eventsApi: EventsApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EventsUiState())
    val uiState: StateFlow<EventsUiState> = _uiState.asStateFlow()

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
                val result = runCatching { eventsApi.events() }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { events ->
                        _uiState.update { it.copy(loadState = LoadState.Loaded(events), isRefreshing = false) }
                    }.onFailure { throwable ->
                        val networkError = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
                        handleFailure(error = networkError, hadContent = hadContent)
                    }
            }
    }

    fun selectScope(scope: EventsScope) {
        _uiState.update { it.copy(scope = scope) }
    }

    fun selectKind(kind: EventKind?) {
        _uiState.update { it.copy(selectedKind = kind) }
    }

    fun showToast(toast: EventsToast) {
        _uiState.update { it.copy(toast = toast) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toast = null) }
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
            is NetworkError.Decoding -> AppLog.warn(domain = "events", code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = "events", code = "unexpected_error")
            else -> Unit
        }
        val toast = toastFor(error)
        _uiState.update { state ->
            if (hadContent) {
                state.copy(isRefreshing = false, toast = toast)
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

    private fun toastFor(error: NetworkError): EventsToast =
        when (error) {
            is NetworkError.Offline -> EventsToast.Offline
            is NetworkError.Http -> EventsToast.ServerError
            else -> EventsToast.GenericError
        }

    companion object {
        fun factory(
            eventsApi: EventsApi,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    requireNotNull(
                        modelClass.cast(
                            EventsViewModel(eventsApi = eventsApi, dispatchers = dispatchers),
                        ),
                    )
            }
    }
}
