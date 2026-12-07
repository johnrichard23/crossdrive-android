package com.crossdrivemissions.crossdrive.core.trips

import com.crossdrivemissions.crossdrive.core.AppLog
import com.crossdrivemissions.crossdrive.core.DispatcherProvider
import com.crossdrivemissions.crossdrive.core.session.SecretStore
import com.crossdrivemissions.crossdrive.models.MyTrip
import com.crossdrivemissions.crossdrive.networking.MyTripDto
import com.crossdrivemissions.crossdrive.networking.MyTripMapper
import com.crossdrivemissions.crossdrive.networking.MyTripsApi
import com.crossdrivemissions.crossdrive.networking.toDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicLong

/**
 * Encrypted offline store for joined trips (docs/spec-my-trips.md).
 * Saved copy is only replaced on a successful load or explicit local update, and cleared on sign-out.
 * `cachedTrips()` returns null when no usable offline copy is available (never synced, cleared, or unreadable).
 */
interface MyTripsRepository {
    fun currentClearEpoch(): Long = 0L

    suspend fun cachedTrips(): List<MyTrip>?

    suspend fun cachedTrip(eventId: String): MyTrip?

    suspend fun refreshTrips(): List<MyTrip>

    suspend fun saveTrips(trips: List<MyTrip>)

    suspend fun updateCachedTrip(
        trip: MyTrip,
        expectedClearEpoch: Long,
    ) {
        if (currentClearEpoch() != expectedClearEpoch) return
        val current = cachedTrips().orEmpty()
        val replaced =
            if (current.any { it.id == trip.id }) {
                current.map { if (it.id == trip.id) trip else it }
            } else {
                current + trip
            }
        saveTrips(replaced)
    }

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
    private val clearEpoch = AtomicLong(0L)
    private var mutationVersion = 0L
    private var refreshSequence = 0L
    private var lastAppliedRefreshSeq = 0L

    override fun currentClearEpoch(): Long = clearEpoch.get()

    override suspend fun cachedTrips(): List<MyTrip>? =
        withContext(dispatchers.io) {
            mutex.withLock {
                readLocked()
            }
        }

    override suspend fun cachedTrip(eventId: String): MyTrip? =
        cachedTrips()?.firstOrNull { it.id == eventId }

    override suspend fun refreshTrips(): List<MyTrip> {
        val (startedVersion, requestSeq) =
            mutex.withLock {
                refreshSequence += 1L
                mutationVersion to refreshSequence
            }
        val fresh = api.trips()
        return withContext(dispatchers.io) {
            mutex.withLock {
                val isStale =
                    startedVersion != mutationVersion || requestSeq < lastAppliedRefreshSeq
                if (isStale) {
                    readLocked().orEmpty()
                } else {
                    lastAppliedRefreshSeq = requestSeq
                    writeLockedSafely(fresh)
                    fresh
                }
            }
        }
    }

    override suspend fun saveTrips(trips: List<MyTrip>) {
        withContext(dispatchers.io) {
            mutex.withLock {
                mutationVersion += 1L
                val encoded = json.encodeToString(trips.map { it.toDto() })
                secretStore.put(CACHE_KEY, encoded)
            }
        }
    }

    override suspend fun updateCachedTrip(
        trip: MyTrip,
        expectedClearEpoch: Long,
    ) {
        withContext(dispatchers.io) {
            mutex.withLock {
                if (clearEpoch.get() != expectedClearEpoch) return@withLock
                mutationVersion += 1L
                val current = readLocked().orEmpty()
                val replaced =
                    if (current.any { it.id == trip.id }) {
                        current.map { if (it.id == trip.id) trip else it }
                    } else {
                        current + trip
                    }
                val encoded = json.encodeToString(replaced.map { it.toDto() })
                secretStore.put(CACHE_KEY, encoded)
            }
        }
    }

    override suspend fun clear() {
        withContext(dispatchers.io) {
            mutex.withLock {
                clearEpoch.incrementAndGet()
                mutationVersion += 1L
                secretStore.remove(CACHE_KEY)
            }
        }
    }

    private suspend fun writeLockedSafely(trips: List<MyTrip>) {
        try {
            val encoded = json.encodeToString(trips.map { it.toDto() })
            secretStore.put(CACHE_KEY, encoded)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            AppLog.warn(domain = "my_trips", code = "cache_write_failed")
        }
    }

    private suspend fun readLocked(): List<MyTrip>? {
        val raw = secretStore.get(CACHE_KEY) ?: return null
        return try {
            val dtos = json.decodeFromString<List<MyTripDto>>(raw)
            val mapped = mapper.trips(dtos)
            if (dtos.isNotEmpty() && mapped.isEmpty()) {
                AppLog.warn(domain = "my_trips", code = "cache_decode_failed")
                null
            } else {
                mapped
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            AppLog.warn(domain = "my_trips", code = "cache_decode_failed")
            null
        }
    }

    private companion object {
        const val CACHE_KEY = "my_trips.cache.v1"
    }
}
