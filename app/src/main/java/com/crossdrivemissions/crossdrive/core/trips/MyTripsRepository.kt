package com.crossdrivemissions.crossdrive.core.trips

import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.session.SecretStore
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.networking.MyTripDto
import com.crossdrivemissions.crossdrive.networking.MyTripMapper
import com.crossdrivemissions.crossdrive.networking.MyTripsApi
import com.crossdrivemissions.crossdrive.networking.toDto
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Encrypted offline store for joined trips (docs/spec-my-trips.md).
 * Saved copy is only replaced on a successful load or explicit local update, and cleared on sign-out.
 */
interface MyTripsRepository {
    suspend fun cachedTrips(): List<MyTrip>

    suspend fun cachedTrip(eventId: String): MyTrip?

    suspend fun refreshTrips(): List<MyTrip>

    suspend fun saveTrips(trips: List<MyTrip>)

    suspend fun clear()
}

class EncryptedMyTripsRepository(
    private val api: MyTripsApi,
    private val secretStore: SecretStore,
    private val dispatchers: DispatcherProvider,
    private val mapper: MyTripMapper = MyTripMapper(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : MyTripsRepository {
    private val mutex = Mutex()

    override suspend fun cachedTrips(): List<MyTrip> =
        withContext(dispatchers.io) {
            mutex.withLock {
                readLocked()
            }
        }

    override suspend fun cachedTrip(eventId: String): MyTrip? =
        cachedTrips().firstOrNull { it.id == eventId }

    override suspend fun refreshTrips(): List<MyTrip> {
        val fresh = api.trips()
        saveTrips(fresh)
        return fresh
    }

    override suspend fun saveTrips(trips: List<MyTrip>) {
        withContext(dispatchers.io) {
            mutex.withLock {
                val encoded = json.encodeToString(trips.map { it.toDto() })
                secretStore.put(CACHE_KEY, encoded)
            }
        }
    }

    override suspend fun clear() {
        withContext(dispatchers.io) {
            mutex.withLock {
                secretStore.remove(CACHE_KEY)
            }
        }
    }

    private suspend fun readLocked(): List<MyTrip> {
        val raw = secretStore.get(CACHE_KEY) ?: return emptyList()
        return runCatching {
            val dtos = json.decodeFromString<List<MyTripDto>>(raw)
            mapper.trips(dtos)
        }.getOrElse { emptyList() }
    }

    private companion object {
        const val CACHE_KEY = "my_trips.cache.v1"
    }
}
