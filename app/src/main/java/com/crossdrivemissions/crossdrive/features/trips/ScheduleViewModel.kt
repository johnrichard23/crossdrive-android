package com.crossdrivemissions.crossdrive.features.trips

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.trips.MyTripsRepository
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.models.MyTripStatus
import com.crossdrivemissions.crossdrive.models.MyTripTeam
import com.crossdrivemissions.crossdrive.models.ScheduleItem
import com.crossdrivemissions.crossdrive.models.ScheduleTimeline
import com.crossdrivemissions.crossdrive.networking.NetworkError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

@Immutable
sealed interface ScheduleContent {
    data object Loading : ScheduleContent

    data object Ready : ScheduleContent

    data object NotConfirmed : ScheduleContent

    data object NotPublished : ScheduleContent

    data class Failed(
        val message: String,
    ) : ScheduleContent

    data object Offline : ScheduleContent
}

@Immutable
data class ScheduleTeamTag(
    val teamName: String?,
    val isMine: Boolean,
)

@Immutable
data class ScheduleUiState(
    val content: ScheduleContent = ScheduleContent.Loading,
    val timeline: ScheduleTimeline? = null,
    val selectedDay: LocalDate? = null,
    val myTeam: MyTripTeam? = null,
    val updatedAt: Instant? = null,
    val isWaitlisted: Boolean = false,
    val isRefreshing: Boolean = false,
    val toastMessage: String? = null,
) {
    fun effectiveDay(now: Instant): LocalDate? {
        val currentTimeline = timeline ?: return null
        return if (currentTimeline.days.any { it.date == selectedDay }) {
            selectedDay
        } else {
            currentTimeline.dayToOpen(now)
        }
    }

    fun teamTag(item: ScheduleItem): ScheduleTeamTag {
        val team = item.team ?: return ScheduleTeamTag(teamName = null, isMine = false)
        return ScheduleTeamTag(teamName = team.name, isMine = team.id == myTeam?.id)
    }
}

/**
 * ViewModel for a joined trip's day-by-day schedule (matches iOS ScheduleViewModel.swift).
 */
class ScheduleViewModel(
    private val tripId: String,
    private val repository: MyTripsRepository,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    private var loadToken = 0

    fun load() {
        loadToken += 1
        val token = loadToken
        val alreadyReady = _uiState.value.content == ScheduleContent.Ready
        _uiState.update {
            it.copy(
                content = if (alreadyReady) it.content else ScheduleContent.Loading,
                isRefreshing = alreadyReady,
            )
        }
        viewModelScope.launch(dispatchers.main) {
            try {
                val trips = repository.refreshTrips()
                if (token != loadToken) return@launch
                val trip = trips.firstOrNull { it.id == tripId } ?: repository.cachedTrip(tripId)
                if (trip != null) {
                    applyTrip(trip)
                } else {
                    _uiState.update {
                        it.copy(content = ScheduleContent.Failed("not_found"), isRefreshing = false)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: NetworkError.Offline) {
                if (token != loadToken) return@launch
                handleError(error, isOffline = true)
            } catch (
                @Suppress("TooGenericExceptionCaught")
                error: Throwable,
            ) {
                if (token != loadToken) return@launch
                handleError(error, isOffline = false)
            }
        }
    }

    fun selectDay(date: LocalDate) {
        _uiState.update { it.copy(selectedDay = date) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private suspend fun handleError(
        error: Throwable,
        isOffline: Boolean,
    ) {
        val cached = repository.cachedTrip(tripId)
        if (cached != null) {
            applyTrip(cached)
            return
        }
        _uiState.update { current ->
            if (current.content == ScheduleContent.Ready) {
                current.copy(isRefreshing = false, toastMessage = error.message)
            } else {
                val nextContent =
                    if (isOffline) {
                        ScheduleContent.Offline
                    } else {
                        ScheduleContent.Failed(error.message ?: "load_failed")
                    }
                current.copy(content = nextContent, isRefreshing = false)
            }
        }
    }

    private fun applyTrip(trip: MyTrip) {
        val waitlisted = trip.status == MyTripStatus.Waitlisted
        if (trip.status != MyTripStatus.Going) {
            _uiState.update {
                it.copy(
                    content = ScheduleContent.NotConfirmed,
                    timeline = null,
                    myTeam = trip.team,
                    isWaitlisted = waitlisted,
                    isRefreshing = false,
                )
            }
            return
        }
        val schedule = trip.schedule
        if (schedule == null || !schedule.published || schedule.items.isEmpty()) {
            _uiState.update {
                it.copy(
                    content = ScheduleContent.NotPublished,
                    timeline = null,
                    myTeam = trip.team,
                    isWaitlisted = false,
                    isRefreshing = false,
                )
            }
            return
        }
        val timeline = ScheduleTimeline.from(schedule)
        _uiState.update {
            it.copy(
                content = ScheduleContent.Ready,
                timeline = timeline,
                myTeam = trip.team,
                updatedAt = schedule.updatedAt,
                isWaitlisted = false,
                isRefreshing = false,
            )
        }
    }

    companion object {
        fun factory(
            tripId: String,
            repository: MyTripsRepository,
            dispatchers: DispatcherProvider,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ScheduleViewModel(
                        tripId = tripId,
                        repository = repository,
                        dispatchers = dispatchers,
                    ) as T
            }
    }
}
