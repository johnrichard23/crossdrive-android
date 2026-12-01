package com.crossdrivemissions.crossdrive.core.session

import kotlinx.coroutines.flow.StateFlow

enum class SessionState {
    SignedOut,
    SignedIn,
}

interface AuthSession {
    val state: StateFlow<SessionState>

    suspend fun restore()

    suspend fun signOut()
}
