package com.crossdrivemissions.crossdrive.features.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.core.trips.MyTripsRepository
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripStatus
import com.crossdrivemissions.crossdrive.models.ScheduleItem
import com.crossdrivemissions.crossdrive.networking.MyTripsApi
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

enum class MyTripTab {
    Trip,
    Packing,
}

enum class MyTripToast {
    SaveFailed,
    Offline,
    ServerError,
    GenericError,
    NoMapsApp,
    NoDialerApp,
}

data class MyTripUiState(
    val loadState: LoadState<MyTrip> = LoadState.Loading,
    val isRefreshing: Boolean = false,
    val selectedTab: MyTripTab = MyTripTab.Trip,
    val isShowingToDos: Boolean = false,
    val isOnline: Boolean = true,
    val reminderNeedsSettings: Boolean = false,
    val toast: MyTripToast? = null,
) {
    fun upNext(now: Instant): ScheduleItem? {
        val trip = loadState.valueOrNull
        val schedule = trip?.schedule
        return if (trip != null && trip.status == MyTripStatus.Going && schedule?.published == true) {
            schedule.items.firstOrNull { item -> (item.endsAt ?: item.startsAt).isAfter(now) }
        } else {
            null
        }
    }
}

class MyTripViewModel(
    private val tripId: String,
    private val repository: MyTripsRepository,
    private val api: MyTripsApi,
    private val dispatchers: DispatcherProvider,
    private val currentUserId: () -> String? = { null },
    private val hasNotificationPermission: () -> Boolean = { true },
    private val now: () -> Instant = Instant::now,
    initialOnline: Boolean = true,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MyTripUiState(isOnline = initialOnline))
    val uiState: StateFlow<MyTripUiState> = _uiState.asStateFlow()

    private var loadToken = 0
    private var loadJob: Job? = null
    private var loadedFromCache = false
    private val packingInFlight = mutableSetOf<String>()
    private var isSavingReminder = false
    private var pendingReminderState: Boolean? = null

    fun setOnline(online: Boolean) {
        val wasOffline = !_uiState.value.isOnline
        _uiState.update { it.copy(isOnline = online) }
        if (wasOffline && online) {
            val loadState = _uiState.value.loadState
            if (loadState is LoadState.Offline || loadState is LoadState.Failed || loadedFromCache) {
                load(forceReload = true)
            }
        }
    }

    fun load(forceReload: Boolean = false) {
        val current = _uiState.value
        if (current.loadState is LoadState.Loaded && !forceReload) {
            reloadSavedCopy()
            return
        }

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
                val result =
                    runCatching {
                        val trips = repository.refreshTrips()
                        trips.firstOrNull { it.id == tripId } ?: throw NetworkError.NotFound()
                    }
                result.onFailure { if (it is CancellationException) throw it }
                if (token != loadToken) return@launch
                result
                    .onSuccess { fresh ->
                        loadedFromCache = false
                        _uiState.update { state ->
                            state.copy(
                                loadState =
                                    LoadState.Loaded(
                                        mergeInFlightSaves(
                                            shown = state.loadState.valueOrNull,
                                            fresh = fresh,
                                            packingInFlight = packingInFlight,
                                            pendingReminderState = pendingReminderState,
                                        ),
                                    ),
                                isRefreshing = false,
                            )
                        }
                    }.onFailure { throwable ->
                        handleFailure(throwable = throwable, hadContent = hadContent)
                    }
            }
    }

    fun selectTab(tab: MyTripTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setToDosVisible(visible: Boolean) {
        _uiState.update { it.copy(isShowingToDos = visible) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toast = null) }
    }

    fun togglePacking(itemId: String) {
        val state = _uiState.value
        val trip = state.loadState.valueOrNull ?: return
        if (!state.isOnline || itemId in packingInFlight) return

        val ownerId = currentUserId()
        packingInFlight += itemId
        val nextPacked = itemId !in trip.packed
        mutateTrip { current ->
            current.copy(packed = if (nextPacked) current.packed + itemId else current.packed - itemId)
        }

        viewModelScope.launch(dispatchers.main) {
            try {
                api.setPacked(
                    packed = nextPacked,
                    itemId = itemId,
                    registrationId = trip.registrationId,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                mutateTrip { current ->
                    current.copy(
                        packed = if (nextPacked) current.packed - itemId else current.packed + itemId,
                    )
                }
                _uiState.update { it.copy(toast = MyTripToast.SaveFailed) }
            } finally {
                packingInFlight -= itemId
            }
            if (ownerId != null && currentUserId() == ownerId) {
                persistTrip(repository, _uiState.value.loadState.valueOrNull, ownerId, currentUserId)
            }
        }
    }

    fun setReminder(isOn: Boolean) {
        val state = _uiState.value
        val trip = state.loadState.valueOrNull
        val canToggle = trip != null && state.isOnline && !isSavingReminder && trip.remindNightBefore != isOn
        if (!canToggle) return

        if (isOn && !hasNotificationPermission()) {
            _uiState.update { it.copy(reminderNeedsSettings = true) }
        } else {
            val ownerId = currentUserId()
            isSavingReminder = true
            pendingReminderState = isOn
            _uiState.update { it.copy(reminderNeedsSettings = false) }
            mutateTrip { current -> current.copy(remindNightBefore = isOn) }

            viewModelScope.launch(dispatchers.main) {
                try {
                    api.setReminder(isOn = isOn, registrationId = trip.registrationId)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Throwable) {
                    mutateTrip { current -> current.copy(remindNightBefore = !isOn) }
                    _uiState.update { it.copy(toast = MyTripToast.SaveFailed) }
                } finally {
                    isSavingReminder = false
                    pendingReminderState = null
                }
                if (ownerId != null && currentUserId() == ownerId) {
                    persistTrip(repository, _uiState.value.loadState.valueOrNull, ownerId, currentUserId)
                }
            }
        }
    }

    private fun reloadSavedCopy() {
        viewModelScope.launch(dispatchers.main) {
            val saved = repository.cachedTrip(tripId) ?: return@launch
            _uiState.update { state ->
                state.copy(
                    loadState =
                        LoadState.Loaded(
                            mergeInFlightSaves(
                                shown = state.loadState.valueOrNull,
                                fresh = saved,
                                packingInFlight = packingInFlight,
                                pendingReminderState = pendingReminderState,
                            ),
                        ),
                )
            }
        }
    }

    private suspend fun handleFailure(
        throwable: Throwable,
        hadContent: Boolean,
    ) {
        val error = throwable as? NetworkError ?: NetworkError.Unknown(cause = throwable)
        when (error) {
            is NetworkError.Decoding -> AppLog.warn(domain = "my_trip", code = "decode_failed")
            is NetworkError.Unknown -> AppLog.warn(domain = "my_trip", code = "unexpected_error")
            else -> Unit
        }
        if (error is NetworkError.NotFound) {
            loadedFromCache = false
            _uiState.update { it.copy(loadState = LoadState.Failed(error.message.orEmpty()), isRefreshing = false) }
            return
        }
        val cached = if (hadContent) null else repository.cachedTrip(tripId)
        if (cached != null) {
            loadedFromCache = true
            _uiState.update { state ->
                val merged =
                    mergeInFlightSaves(
                        state.loadState.valueOrNull,
                        cached,
                        packingInFlight,
                        pendingReminderState,
                    )
                state.copy(loadState = LoadState.Loaded(merged), isRefreshing = false)
            }
            return
        }
        val toast =
            when (error) {
                is NetworkError.Offline -> MyTripToast.Offline
                is NetworkError.Http -> MyTripToast.ServerError
                else -> MyTripToast.GenericError
            }
        _uiState.update { state ->
            if (hadContent) {
                state.copy(isRefreshing = false, toast = toast)
            } else {
                val failure =
                    if (error is NetworkError.Offline) {
                        LoadState.Offline
                    } else {
                        LoadState.Failed(error.message.orEmpty())
                    }
                state.copy(loadState = failure, isRefreshing = false)
            }
        }
    }

    private fun mutateTrip(transform: (MyTrip) -> MyTrip) {
        _uiState.update { state ->
            val current = state.loadState.valueOrNull ?: return@update state
            state.copy(loadState = LoadState.Loaded(transform(current)))
        }
    }

    companion object {
        fun factory(
            tripId: String,
            repository: MyTripsRepository,
            api: MyTripsApi,
            dispatchers: DispatcherProvider,
            currentUserId: () -> String?,
            hasNotificationPermission: () -> Boolean,
            initialOnline: Boolean,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    requireNotNull(
                        modelClass.cast(
                            MyTripViewModel(
                                tripId = tripId,
                                repository = repository,
                                api = api,
                                dispatchers = dispatchers,
                                currentUserId = currentUserId,
                                hasNotificationPermission = hasNotificationPermission,
                                initialOnline = initialOnline,
                            ),
                        ),
                    )
            }
    }
}

private fun mergeInFlightSaves(
    shown: MyTrip?,
    fresh: MyTrip,
    packingInFlight: Set<String>,
    pendingReminderState: Boolean?,
): MyTrip {
    if (shown == null) return fresh
    var merged = fresh
    for (itemId in packingInFlight) {
        val packed = itemId in shown.packed
        merged = merged.copy(packed = if (packed) merged.packed + itemId else merged.packed - itemId)
    }
    if (pendingReminderState != null) {
        merged = merged.copy(remindNightBefore = pendingReminderState)
    }
    return merged
}

private suspend fun persistTrip(
    repository: MyTripsRepository,
    updated: MyTrip?,
    ownerId: String,
    currentUserId: () -> String?,
) {
    if (updated == null || currentUserId() != ownerId) return
    val currentCached = repository.cachedTrips().orEmpty()
    val replaced =
        if (currentCached.any { it.id == updated.id }) {
            currentCached.map { if (it.id == updated.id) updated else it }
        } else {
            currentCached + updated
        }
    if (currentUserId() == ownerId) {
        repository.saveTrips(replaced)
    }
}
