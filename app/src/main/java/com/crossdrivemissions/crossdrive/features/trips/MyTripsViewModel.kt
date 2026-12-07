package com.crossdrivemissions.crossdrive.features.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.core.trips.MyTripsRepository
import com.crossdrivemissions.crossdrive.features.events.EventsToast
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripStatus
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

data class MyTripsUiState(
    val loadState: LoadState<List<MyTrip>> = LoadState.Loading,
    val isRefreshing: Boolean = false,
    val isGuest: Boolean = true,
    val toast: EventsToast? = null,
)

class MyTripsViewModel(
    private val repository: MyTripsRepository,
    private val isSignedIn: () -> Boolean,
    private val dispatchers: DispatcherProvider,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MyTripsUiState(isGuest = !isSignedIn()))
    val uiState: StateFlow<MyTripsUiState> = _uiState.asStateFlow()

    private var loadToken = 0
    private var loadJob: Job? = null
    private var loadedFromCache = false

    fun status(eventId: String): MyTripStatus? =
        _uiState.value.loadState.valueOrNull?.firstOrNull { it.id == eventId }?.status

    fun load(forceReload: Boolean = false) {
        val current = _uiState.value
        val signedIn = isSignedIn()
        if (!signedIn) {
            loadJob?.cancel()
            loadToken += 1
            loadedFromCache = false
            _uiState.value =
                MyTripsUiState(
                    loadState = LoadState.Loaded(emptyList()),
                    isRefreshing = false,
                    isGuest = true,
                )
            return
        }
        val keepExisting =
            current.loadState.valueOrNull.orEmpty().isNotEmpty() && !current.isGuest && !loadedFromCache
        if (keepExisting && !forceReload) return

        loadJob?.cancel()
        loadToken += 1
        val token = loadToken
        val hadContent = current.loadState.valueOrNull != null
        _uiState.update { state ->
            state.copy(
                loadState = if (hadContent) state.loadState else LoadState.Loading,
                isRefreshing = hadContent && forceReload,
                isGuest = false,
            )
        }

        loadJob =
            viewModelScope.launch(dispatchers.main) {
                val result = runCatching { repository.refreshTrips() }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { trips ->
                        loadedFromCache = false
                        _uiState.update {
                            it.copy(
                                loadState = LoadState.Loaded(upcomingTrips(trips)),
                                isRefreshing = false,
                                isGuest = false,
                            )
                        }
                    }.onFailure { throwable ->
                        handleFailure(throwable = throwable, hadContent = hadContent)
                    }
            }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toast = null) }
    }

    fun onConnectionRestored() {
        val state = _uiState.value.loadState
        if (state is LoadState.Offline || state is LoadState.Failed || loadedFromCache) {
            load(forceReload = true)
        }
    }

    private suspend fun handleFailure(
        throwable: Throwable,
        hadContent: Boolean,
    ) {
        val networkError = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
        when (networkError) {
            is NetworkError.Decoding -> AppLog.warn(domain = "my_trips", code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = "my_trips", code = "unexpected_error")
            else -> Unit
        }
        val cached = if (hadContent) null else repository.cachedTrips()
        if (cached != null) {
            loadedFromCache = true
            _uiState.update {
                it.copy(
                    loadState = LoadState.Loaded(upcomingTrips(cached)),
                    isRefreshing = false,
                    isGuest = false,
                )
            }
            return
        }
        val toast = toastFor(networkError)
        _uiState.update { state ->
            if (hadContent) {
                state.copy(isRefreshing = false, toast = toast)
            } else {
                val failureState =
                    if (networkError is NetworkError.Offline) {
                        LoadState.Offline
                    } else {
                        LoadState.Failed(networkError.message.orEmpty())
                    }
                state.copy(loadState = failureState, isRefreshing = false)
            }
        }
    }

    private fun upcomingTrips(trips: List<MyTrip>): List<MyTrip> {
        val current = now()
        return trips
            .filter { trip ->
                if (trip.event.endsAt != null) {
                    !trip.hasEnded(current)
                } else {
                    trip.daysUntilStart(current) >= 0L
                }
            }.sortedBy { it.event.startsAt }
    }

    private fun toastFor(error: NetworkError): EventsToast =
        when (error) {
            is NetworkError.Offline -> EventsToast.Offline
            is NetworkError.Http -> EventsToast.ServerError
            else -> EventsToast.GenericError
        }

    companion object {
        fun factory(
            repository: MyTripsRepository,
            isSignedIn: () -> Boolean,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    requireNotNull(
                        modelClass.cast(
                            MyTripsViewModel(
                                repository = repository,
                                isSignedIn = isSignedIn,
                                dispatchers = dispatchers,
                            ),
                        ),
                    )
            }
    }
}
