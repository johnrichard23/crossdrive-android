package com.crossdrivemissions.crossdrive.models

import androidx.compose.runtime.Immutable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class MinistryPhoto(
    val url: String,
    val caption: String,
)

@Immutable
data class MinistryUpdate(
    val id: String,
    val text: String,
    val postedAt: Instant? = null,
    val imageUrl: String? = null,
) {
    val dateLabel: String?
        get() = postedAt?.let { DATE_FORMATTER.format(it) }

    private companion object {
        val DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter
                .ofPattern("MMM d", Locale.US)
                .withZone(ZoneId.of("Asia/Manila"))
    }
}

@Immutable
data class MinistryPrayer(
    val id: String,
    val body: String,
    val prayedCount: Int,
)

@Immutable
data class MinistryNeed(
    val title: String,
    val raised: Money,
    val goal: Money,
) {
    val fraction: Float
        get() {
            if (!raised.currency.equals(goal.currency, ignoreCase = true)) return 0f
            if (goal.amountMinor <= 0L) return 0f
            return (raised.amountMinor.toDouble() / goal.amountMinor.toDouble())
                .toFloat()
                .coerceIn(0f, 1f)
        }
}

@Immutable
data class MinistryDetail(
    val ministry: Ministry,
    val photos: List<MinistryPhoto> = emptyList(),
    val updates: List<MinistryUpdate> = emptyList(),
    val prayer: MinistryPrayer? = null,
    val need: MinistryNeed? = null,
)
