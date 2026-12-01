package com.crossdrivemissions.crossdrive.features.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.networking.EventsApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

class EventDetailViewModel(
    private val eventId: String,
    private val eventsApi: EventsApi,
    private val dispatchers: DispatcherProvider,
    private val clock: Clock = Clock.systemUTC(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(EventDetailUiState())
    val uiState: StateFlow<EventDetailUiState> = _uiState.asStateFlow()

    private var loadToken = 0
    private var loadJob: Job? = null

    fun load(forceReload: Boolean = false) {
        val current = _uiState.value
        if (current.loadState is LoadState.Loaded && !forceReload) return

        loadJob?.cancel()
        loadToken += 1
        val token = loadToken
        _uiState.update { state ->
            if (state.loadState is LoadState.Loaded) {
                state
            } else {
                state.copy(loadState = LoadState.Loading, isUnavailable = false)
            }
        }

        loadJob =
            viewModelScope.launch(dispatchers.main) {
                val result = runCatching { eventsApi.event(eventId) }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { detail ->
                        _uiState.update { state ->
                            state.copy(
                                loadState = LoadState.Loaded(detail),
                                isUnavailable = false,
                                countdownLabel = detail.event.countdown(clock.instant()),
                            )
                        }
                    }.onFailure { throwable ->
                        val networkError = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
                        handleFailure(networkError)
                    }
            }
    }

    fun onConnectionRestored() {
        val current = _uiState.value
        val recoverableFailure = current.loadState is LoadState.Failed && !current.isUnavailable
        if (current.loadState is LoadState.Offline || recoverableFailure) {
            load()
        }
    }

    fun showToast(toast: EventDetailToast) {
        _uiState.update { it.copy(toast = toast) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toast = null) }
    }

    private fun handleFailure(error: NetworkError) {
        when (error) {
            is NetworkError.Decoding -> AppLog.warn(domain = "event_detail", code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = "event_detail", code = "unexpected_error")
            else -> Unit
        }
        val unavailable = error is NetworkError.NotFound
        val nextState =
            if (error is NetworkError.Offline) {
                LoadState.Offline
            } else {
                LoadState.Failed(error.message.orEmpty())
            }
        _uiState.update { state ->
            state.copy(
                loadState = nextState,
                isUnavailable = unavailable,
            )
        }
    }

    companion object {
        fun factory(
            eventId: String,
            eventsApi: EventsApi,
            dispatchers: DispatcherProvider,
            clock: Clock = Clock.systemUTC(),
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    requireNotNull(
                        modelClass.cast(
                            EventDetailViewModel(
                                eventId = eventId,
                                eventsApi = eventsApi,
                                dispatchers = dispatchers,
                                clock = clock,
                            ),
                        ),
                    )
            }
    }
}
