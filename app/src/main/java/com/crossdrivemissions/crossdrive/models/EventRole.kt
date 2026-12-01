package com.crossdrivemissions.crossdrive.models

data class EventRole(
    val id: String,
    val name: String,
    val summary: String,
    val iconKey: String?,
    val slotsLeft: Int?,
) {
    val slotsLabel: String?
        get() {
            val left = slotsLeft ?: return null
            return when {
                left <= 0 -> "Full"
                left == 1 -> "1 slot left"
                else -> "$left slots left"
            }
        }

    val isFull: Boolean
        get() = (slotsLeft ?: 1) <= 0
}
