package com.crossdrivemissions.crossdrive.networking

data class HttpRequest(
    val method: HttpMethod,
    val path: String,
    val body: String? = null,
    val headers: Map<String, String> = emptyMap(),
)
