package com.crossdrivemissions.crossdrive.core

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>

    data class Loaded<T>(
        val value: T,
    ) : LoadState<T>

    data class Failed(
        val message: String,
    ) : LoadState<Nothing>

    data object Offline : LoadState<Nothing>

    val valueOrNull: T?
        get() = (this as? Loaded<T>)?.value
}
