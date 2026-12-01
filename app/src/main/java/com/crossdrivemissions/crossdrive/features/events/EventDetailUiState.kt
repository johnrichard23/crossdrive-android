package com.crossdrivemissions.crossdrive.features.events

import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.EventDetail

data class EventDetailUiState(
    val loadState: LoadState<EventDetail> = LoadState.Loading,
    val isUnavailable: Boolean = false,
    val countdownLabel: String? = null,
    val toast: EventDetailToast? = null,
)
