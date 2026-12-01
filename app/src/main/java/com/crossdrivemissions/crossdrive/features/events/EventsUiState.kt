package com.crossdrivemissions.crossdrive.features.events

import com.crossdrivemissions.crossdrive.core.LoadState
import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventKind

data class EventsUiState(
    val loadState: LoadState<List<Event>> = LoadState.Loading,
    val scope: EventsScope = EventsScope.Upcoming,
    val selectedKind: EventKind? = null,
    val isRefreshing: Boolean = false,
    val toast: EventsToast? = null,
) {
    val visibleEvents: List<Event>
        get() {
            val all = loadState.valueOrNull.orEmpty()
            val kind = selectedKind
            return if (kind == null) all else all.filter { it.kind == kind }
        }
}
