package com.crossdrivemissions.crossdrive.models

sealed interface EventBar {
    data object Register : EventBar

    data object Full : EventBar

    data object Waitlisted : EventBar

    data object Closed : EventBar

    data class Going(
        val paid: Boolean,
        val waiverSigned: Boolean,
    ) : EventBar
}
