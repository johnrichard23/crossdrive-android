package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.models.Event
import com.crossdrivemissions.crossdrive.models.EventDetail
import com.crossdrivemissions.crossdrive.models.RegistrationResult
import com.crossdrivemissions.crossdrive.models.RegistrationStatus
import com.crossdrivemissions.crossdrive.models.RegistrationSubmission
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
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

    /**
     * `POST /events/{id}/registrations` (signed in): submits a registration or waitlist request.
     */
    suspend fun register(
        eventId: String,
        submission: RegistrationSubmission,
        idempotencyKey: String,
    ): RegistrationResult

    /**
     * `POST /me/registrations/{id}/payment-sent` (signed in): marks trip fee payment as sent.
     */
    suspend fun markPaymentSent(registrationId: String)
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

    override suspend fun register(
        eventId: String,
        submission: RegistrationSubmission,
        idempotencyKey: String,
    ): RegistrationResult {
        val trimmedId = eventId.trim()
        if (trimmedId.isEmpty() || trimmedId == "." || trimmedId == "..") {
            throw NetworkError.NotFound()
        }
        val payload =
            json.encodeToString(
                RegistrationRequestDto(
                    role = submission.role,
                    phone = submission.phone,
                    messenger = submission.messenger,
                    isMinor = submission.isMinor,
                    emergencyName = submission.emergencyName,
                    emergencyPhone = submission.emergencyPhone,
                    notes = submission.notes,
                    signature = submission.signature,
                    guardianName = submission.guardianName,
                    guardianPhone = submission.guardianPhone,
                    waitlist = submission.waitlist,
                ),
            )
        val response =
            client.send(
                HttpRequest(
                    method = HttpMethod.POST,
                    path = "events/${pathSegment(trimmedId)}/registrations",
                    body = payload,
                    headers = mapOf("Idempotency-Key" to idempotencyKey),
                ),
            )
        val dto = decode<RegistrationResponseDto>(response.body)
        val id = dto.id?.trim()?.takeIf { it.isNotEmpty() } ?: throw NetworkError.Decoding()
        val status =
            if (dto.status.equals("waitlisted", ignoreCase = true)) {
                RegistrationStatus.Waitlisted
            } else {
                RegistrationStatus.Going
            }
        return RegistrationResult(
            id = id,
            status = status,
            reference = dto.reference?.trim()?.takeIf { it.isNotEmpty() },
            permitRequired = dto.permit == true,
        )
    }

    override suspend fun markPaymentSent(registrationId: String) {
        val trimmedId = registrationId.trim()
        if (trimmedId.isEmpty() || trimmedId == "." || trimmedId == "..") {
            throw NetworkError.NotFound()
        }
        client.send(
            HttpRequest(
                method = HttpMethod.POST,
                path = "me/registrations/${pathSegment(trimmedId)}/payment-sent",
                body = "{}",
            ),
        )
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
