package com.crossdrivemissions.crossdrive.features.ministries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.MinistryKind
import com.crossdrivemissions.crossdrive.networking.MinistriesApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import com.crossdrivemissions.crossdrive.networking.PrayerApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MinistriesViewModel(
    private val ministriesApi: MinistriesApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MinistriesUiState())
    val uiState: StateFlow<MinistriesUiState> = _uiState.asStateFlow()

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
                val result = runCatching { ministriesApi.ministries() }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { list ->
                        _uiState.update { it.copy(loadState = LoadState.Loaded(list)) }
                    }.onFailure { throwable ->
                        val error = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
                        handleLoadFailure(domain = "ministries", error = error, hadContent = hadContent)
                    }
            }
    }

    fun selectKind(kind: MinistryKind?) {
        _uiState.update { it.copy(selectedKind = kind) }
    }

    fun onConnectionRestored() {
        when (_uiState.value.loadState) {
            is LoadState.Offline, is LoadState.Failed -> load()
            is LoadState.Loading, is LoadState.Loaded -> Unit
        }
    }

    private fun handleLoadFailure(
        domain: String,
        error: NetworkError,
        hadContent: Boolean,
    ) {
        when (error) {
            is NetworkError.Decoding -> AppLog.warn(domain = domain, code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = domain, code = "unexpected_error")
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
            ministriesApi: MinistriesApi,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    MinistriesViewModel(ministriesApi, dispatchers) as T
            }
    }
}

class MinistryDetailViewModel(
    private val ministryId: String,
    private val ministriesApi: MinistriesApi,
    private val prayerApi: PrayerApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MinistryDetailUiState())
    val uiState: StateFlow<MinistryDetailUiState> = _uiState.asStateFlow()

    private var loadToken = 0
    private var loadJob: Job? = null
    private var isPrayInFlight = false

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
                val result = runCatching { ministriesApi.ministry(ministryId) }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { detail ->
                        _uiState.update { state ->
                            val updated =
                                if (state.hasPrayed && detail.prayer != null) {
                                    val nextCount = detail.prayer.prayedCount + 1
                                    detail.copy(prayer = detail.prayer.copy(prayedCount = nextCount))
                                } else {
                                    detail
                                }
                            state.copy(loadState = LoadState.Loaded(updated), isUnavailable = false)
                        }
                    }.onFailure { throwable ->
                        val error = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
                        handleFailure(error = error, hadContent = hadContent)
                    }
            }
    }

    fun markPrayed() {
        val prayer = _uiState.value.loadState.valueOrNull?.prayer
        if (prayer != null && !_uiState.value.hasPrayed && !isPrayInFlight) {
            sendPrayed(prayer.id)
        }
    }

    private fun sendPrayed(prayerId: String) {
        isPrayInFlight = true
        updatePrayerCount(delta = 1, hasPrayed = true, prayFailed = false)
        viewModelScope.launch(dispatchers.main) {
            val result = runCatching { prayerApi.markPrayed(prayerId) }
            result.onFailure { if (it is CancellationException) throw it }
            isPrayInFlight = false
            result.onFailure { updatePrayerCount(delta = -1, hasPrayed = false, prayFailed = true) }
        }
    }

    fun consumePrayError() {
        _uiState.update { it.copy(prayFailed = false) }
    }

    private fun updatePrayerCount(
        delta: Int,
        hasPrayed: Boolean,
        prayFailed: Boolean,
    ) {
        _uiState.update { state ->
            val current = state.loadState.valueOrNull
            val currentPrayer = current?.prayer
            if (current == null || currentPrayer == null) {
                state.copy(hasPrayed = hasPrayed, prayFailed = prayFailed)
            } else {
                val nextCount = (currentPrayer.prayedCount + delta).coerceAtLeast(0)
                state.copy(
                    loadState = LoadState.Loaded(current.copy(prayer = currentPrayer.copy(prayedCount = nextCount))),
                    hasPrayed = hasPrayed,
                    prayFailed = prayFailed,
                )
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
            is NetworkError.Decoding -> AppLog.warn(domain = "ministry_detail", code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = "ministry_detail", code = "unexpected_error")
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
            ministryId: String,
            ministriesApi: MinistriesApi,
            prayerApi: PrayerApi,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    MinistryDetailViewModel(ministryId, ministriesApi, prayerApi, dispatchers) as T
            }
    }
}
