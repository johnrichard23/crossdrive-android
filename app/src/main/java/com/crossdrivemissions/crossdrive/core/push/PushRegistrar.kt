package com.crossdrivemissions.crossdrive.core.push

interface PushRegistrar {
    suspend fun registerIfPermitted()

    suspend fun unregister()
}
