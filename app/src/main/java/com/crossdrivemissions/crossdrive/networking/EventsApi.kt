package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.Event
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

interface EventsApi {
    /**
     * `GET /events` (public): upcoming trips and camps.
     */
    suspend fun events(): List<Event>
}

class RemoteEventsApi(
    private val client: HttpClient,
    private val mapper: EventMapper = EventMapper(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : EventsApi {
    /**
     * `GET /events` (public): decodes upcoming events and drops unreadable entries.
     */
    override suspend fun events(): List<Event> {
        val response = client.send(HttpRequest(method = HttpMethod.GET, path = "events"))
        val dtos =
            try {
                json.decodeFromString<List<EventDto>>(response.body)
            } catch (error: SerializationException) {
                throw NetworkError.Decoding(cause = error)
            } catch (error: IllegalArgumentException) {
                throw NetworkError.Decoding(cause = error)
            }
        return mapper.models(dtos)
    }
}
