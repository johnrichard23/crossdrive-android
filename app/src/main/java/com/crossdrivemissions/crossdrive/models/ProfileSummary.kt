package com.crossdrivemissions.crossdrive.models

import androidx.compose.runtime.Immutable
import java.time.Instant
import java.util.Locale

/**
 * Derived data for the signed-in Profile card and "Your trips" row,
 * matching iOS Models/ProfileSummary.swift.
 */
@Immutable
data class ProfileSummary(
    val initials: String,
    val displayName: String?,
    val totalTrips: Int,
    val trips: List<MyTrip>,
    val hasMoreTrips: Boolean,
) {
    companion object {
        const val TRIPS_SHOWN = 3

        fun from(
            userName: String?,
            trips: List<MyTrip>,
            now: Instant = Instant.now(),
        ): ProfileSummary {
            val cleanName = userName?.trim()?.takeIf { it.isNotEmpty() }
            val coming =
                trips
                    .filter { !it.hasEnded(now) }
                    .sortedBy { it.event.startsAt }
            val ended =
                trips
                    .filter { it.hasEnded(now) }
                    .sortedByDescending { it.event.startsAt }
            val ordered = coming + ended
            return ProfileSummary(
                initials = initialsOf(cleanName.orEmpty()),
                displayName = cleanName,
                totalTrips = trips.size,
                trips = ordered.take(TRIPS_SHOWN),
                hasMoreTrips = trips.size > TRIPS_SHOWN,
            )
        }

        /**
         * "JB" from "Joy Bañares", "J" from "Joy", "" from "".
         */
        fun initialsOf(name: String): String {
            val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return ""
            val first = words.first().first()
            val last = if (words.size > 1) words.last().first() else null
            return buildString {
                append(first)
                if (last != null) append(last)
            }.uppercase(Locale.ROOT)
        }
    }
}
