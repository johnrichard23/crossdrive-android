package com.crossdrivemissions.crossdrive.networking

interface HttpClient {
    suspend fun send(request: HttpRequest): HttpResponse
}
