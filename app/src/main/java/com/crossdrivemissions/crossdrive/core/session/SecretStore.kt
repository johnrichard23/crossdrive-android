package com.crossdrivemissions.crossdrive.core.session

/**
 * Encrypted local store for session tokens and secrets (Constitution §7).
 */
interface SecretStore {
    suspend fun get(key: String): String?

    suspend fun put(
        key: String,
        value: String,
    )

    suspend fun remove(key: String)

    suspend fun clear()
}
