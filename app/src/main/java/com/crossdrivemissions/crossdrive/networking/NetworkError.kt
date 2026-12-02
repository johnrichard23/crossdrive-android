package com.crossdrivemissions.crossdrive.networking

sealed class NetworkError(
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {
    class Offline(
        cause: Throwable? = null,
    ) : NetworkError("Offline", cause)

    class NotFound(
        val detail: String? = null,
    ) : NetworkError(detail ?: "Not found")

    class Http(
        val statusCode: Int,
        val detail: String? = null,
        val retryAfterSeconds: Int? = null,
    ) : NetworkError("HTTP $statusCode")

    class Decoding(
        cause: Throwable? = null,
    ) : NetworkError("Invalid server response", cause)

    class Unknown(
        cause: Throwable? = null,
    ) : NetworkError("Unknown network error", cause)
}
