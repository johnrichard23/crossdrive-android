package com.crossdrivemissions.crossdrive.core.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stage 0 session stub until BetterAuthSession is wired in Stage 1 (TRD §5).
 */
class StubAuthSession(
    initial: SessionState = SessionState.SignedOut,
) : AuthSession {
    private val _state = MutableStateFlow(initial)
    override val state: StateFlow<SessionState> = _state.asStateFlow()

    override suspend fun restore() = Unit

    override suspend fun signOut() {
        _state.value = SessionState.SignedOut
    }
}
