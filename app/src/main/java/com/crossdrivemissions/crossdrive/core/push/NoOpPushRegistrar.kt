package com.crossdrivemissions.crossdrive.core.push

/**
 * No-op PushRegistrar until Firebase Cloud Messaging is approved in v1.1 (TRD §8).
 */
class NoOpPushRegistrar : PushRegistrar {
    override suspend fun registerIfPermitted() = Unit

    override suspend fun unregister() = Unit
}
