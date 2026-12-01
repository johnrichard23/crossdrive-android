package com.crossdrivemissions.crossdrive.models

enum class EventKind(
    val apiValue: String,
) {
    Trip("trip"),
    Camp("camp"),
    ;

    companion object {
        fun fromApi(raw: String?): EventKind =
            entries.firstOrNull { it.apiValue == raw } ?: Trip
    }
}
