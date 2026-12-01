package com.crossdrivemissions.crossdrive.components

sealed interface DataStateUi {
    data object Loading : DataStateUi

    data class Empty(
        val title: String,
        val body: String,
        val actionLabel: String? = null,
        val onAction: (() -> Unit)? = null,
    ) : DataStateUi

    data class Error(
        val title: String,
        val body: String,
        val retryLabel: String,
        val onRetry: () -> Unit,
    ) : DataStateUi

    data class Offline(
        val title: String,
        val body: String,
        val retryLabel: String? = null,
        val onRetry: (() -> Unit)? = null,
    ) : DataStateUi
}
