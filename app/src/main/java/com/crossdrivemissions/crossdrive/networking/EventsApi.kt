package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

interface EventsApi {
    /**
     * `GET /events` (public): upcoming trips and camps.
     */
    suspend fun events(): List<Event>

    /**
     * `GET /events/{id}` (public): full details for one trip or camp.
     */
    suspend fun event(id: String): EventDetail
}

class RemoteEventsApi(
    private val client: HttpClient,
    private val mapper: EventMapper = EventMapper(),
    private val detailMapper: EventDetailMapper = EventDetailMapper(mapper),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : EventsApi {
    /**
     * `GET /events` (public): decodes upcoming events and drops unreadable entries.
     */
    override suspend fun events(): List<Event> {
        val response = client.send(HttpRequest(method = HttpMethod.GET, path = "events"))
        val dtos = decode<List<EventDto>>(response.body)
        return mapper.models(dtos)
    }

    /**
     * `GET /events/{id}` (public): decodes event detail; throws NotFound when unreadable.
     */
    override suspend fun event(id: String): EventDetail {
        val trimmed = id.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") {
            throw NetworkError.NotFound()
        }
        val response = client.send(HttpRequest(method = HttpMethod.GET, path = "events/${pathSegment(trimmed)}"))
        val dto = decode<EventDetailDto>(response.body)
        return detailMapper.detail(dto) ?: throw NetworkError.NotFound()
    }

    private inline fun <reified T> decode(body: String): T =
        try {
            json.decodeFromString<T>(body)
        } catch (error: SerializationException) {
            throw NetworkError.Decoding(cause = error)
        } catch (error: IllegalArgumentException) {
            throw NetworkError.Decoding(cause = error)
        }

    companion object {
        fun pathSegment(id: String): String =
            URLEncoder.encode(id, StandardCharsets.UTF_8.name()).replace("+", "%20")
    }
}
