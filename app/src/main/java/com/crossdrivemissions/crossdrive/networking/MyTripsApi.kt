package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.MyTrip
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

interface MyTripsApi {
    /**
     * `GET /me/trips` (signed in): joined trips, soonest first.
     */
    suspend fun trips(): List<MyTrip>

    /**
     * `PUT /me/registrations/{id}/packed/{itemId}`: sets or clears one packing item.
     */
    suspend fun setPacked(
        packed: Boolean,
        itemId: String,
        registrationId: String,
    )

    /**
     * `PUT /me/registrations/{id}/reminder`: toggles the night-before push reminder.
     */
    suspend fun setReminder(
        isOn: Boolean,
        registrationId: String,
    )
}

class RemoteMyTripsApi(
    private val client: HttpClient,
    private val tokenProvider: suspend () -> String? = { null },
    private val mapper: MyTripMapper = MyTripMapper(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : MyTripsApi {
    override suspend fun trips(): List<MyTrip> {
        val response =
            client.send(
                HttpRequest(
                    method = HttpMethod.GET,
                    path = "me/trips",
                    headers = authHeaders(),
                ),
            )
        val dtos = decode<List<MyTripDto>>(response.body)
        val mapped = mapper.trips(dtos)
        if (dtos.isNotEmpty() && mapped.isEmpty()) {
            throw NetworkError.Decoding()
        }
        return mapped
    }

    override suspend fun setPacked(
        packed: Boolean,
        itemId: String,
        registrationId: String,
    ) {
        val safeRegistration = requireValidSegment(registrationId)
        val safeItem = requireValidSegment(itemId)
        val payload = json.encodeToString(SetPackedRequestDto(packed = packed))
        client.send(
            HttpRequest(
                method = HttpMethod.PUT,
                path = "me/registrations/$safeRegistration/packed/$safeItem",
                body = payload,
                headers = authHeaders(),
            ),
        )
    }

    override suspend fun setReminder(
        isOn: Boolean,
        registrationId: String,
    ) {
        val safeRegistration = requireValidSegment(registrationId)
        val payload = json.encodeToString(SetReminderRequestDto(on = isOn))
        client.send(
            HttpRequest(
                method = HttpMethod.PUT,
                path = "me/registrations/$safeRegistration/reminder",
                body = payload,
                headers = authHeaders(),
            ),
        )
    }

    private suspend fun authHeaders(): Map<String, String> {
        val token = tokenProvider()?.trim()?.takeIf { it.isNotEmpty() }
        return if (token != null) mapOf("Authorization" to "Bearer $token") else emptyMap()
    }

    private fun requireValidSegment(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") {
            throw NetworkError.NotFound()
        }
        return URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name()).replace("+", "%20")
    }

    private inline fun <reified T> decode(body: String): T =
        try {
            json.decodeFromString<T>(body)
        } catch (_: SerializationException) {
            throw NetworkError.Decoding()
        } catch (_: IllegalArgumentException) {
            throw NetworkError.Decoding()
        }
}
