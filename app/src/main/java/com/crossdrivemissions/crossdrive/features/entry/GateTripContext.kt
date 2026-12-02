package com.crossdrivemissions.crossdrive.features.entry

import androidx.compose.runtime.Immutable
import com.crossdrivemissions.crossdrive.models.EventDetail

@Immutable
data class GateTripContext(
    val eventId: String,
    val title: String,
    val subtitle: String,
    val heroImageUrl: String? = null,
)

@Immutable
data class AccountGateRequest(
    val id: Long,
    val trip: GateTripContext?,
)

fun EventDetail.toGateTripContext(): GateTripContext =
    GateTripContext(
        eventId = event.id,
        title = event.title,
        subtitle =
            listOfNotNull(
                event.dateRangeLabel,
                event.place?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" · "),
        heroImageUrl = event.heroImageUrl,
    )
