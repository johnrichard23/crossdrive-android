package com.crossdrivemissions.crossdrive.app

sealed interface AppFlow {
    data object Launching : AppFlow

    data object Onboarding : AppFlow

    data object Auth : AppFlow

    data object Main : AppFlow
}
