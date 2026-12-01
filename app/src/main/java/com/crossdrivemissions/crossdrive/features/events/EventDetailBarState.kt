package com.crossdrivemissions.crossdrive.features.events

import com.crossdrivemissions.crossdrive.models.EventBar
import com.crossdrivemissions.crossdrive.models.EventDetail

internal sealed interface BarTitle {
    data class Amount(
        val formatted: String,
    ) : BarTitle

    data object Free : BarTitle

    data object Full : BarTitle

    data object Waitlisted : BarTitle

    data object Closed : BarTitle
}

internal sealed interface BarNote {
    data class Text(
        val text: String,
    ) : BarNote

    data object WaitlistNotice : BarNote

    data object Paid : BarNote

    data object NotPaid : BarNote
}

internal enum class BarAction {
    Register,
    JoinWaitlist,
    OpenMyTrip,
}

internal data class EventDetailBarState(
    val title: BarTitle,
    val note: BarNote?,
    val action: BarAction?,
)

internal fun eventDetailBarState(detail: EventDetail): EventDetailBarState {
    val event = detail.event
    val priceTitle = event.fee?.let { BarTitle.Amount(it.formatted) } ?: BarTitle.Free
    return when (val bar = detail.bar) {
        EventBar.Register ->
            EventDetailBarState(
                title = priceTitle,
                note = BarNote.Text(event.payBeforeLabel),
                action = BarAction.Register,
            )
        EventBar.Full ->
            EventDetailBarState(
                title = BarTitle.Full,
                note = BarNote.WaitlistNotice,
                action = BarAction.JoinWaitlist,
            )
        EventBar.Waitlisted ->
            EventDetailBarState(
                title = BarTitle.Waitlisted,
                note = BarNote.WaitlistNotice,
                action = null,
            )
        EventBar.Closed ->
            EventDetailBarState(
                title = BarTitle.Closed,
                note = null,
                action = null,
            )
        is EventBar.Going ->
            EventDetailBarState(
                title = priceTitle,
                note = if (bar.paid) BarNote.Paid else BarNote.NotPaid,
                action = BarAction.OpenMyTrip,
            )
    }
}
