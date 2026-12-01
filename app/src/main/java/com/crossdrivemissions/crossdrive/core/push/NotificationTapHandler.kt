package com.crossdrivemissions.crossdrive.core.push

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Holds validated notification targets tapped by the user so RootScreen presents them over the active screen.
 */
class NotificationTapHandler {
    private val _pendingTargetUri = MutableStateFlow<String?>(null)
    val pendingTargetUri: StateFlow<String?> = _pendingTargetUri.asStateFlow()

    fun onNotificationTapped(validatedUri: String) {
        if (validatedUri.isNotBlank()) {
            _pendingTargetUri.value = validatedUri
        }
    }

    fun consumePendingTarget() {
        _pendingTargetUri.value = null
    }
}
