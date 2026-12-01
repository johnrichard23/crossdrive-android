package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.core.AppEnvironment
import okhttp3.OkHttpClient

internal object HttpClientFactory {
    fun create(
        environment: AppEnvironment,
        okHttpClient: OkHttpClient,
    ): HttpClient =
        if (environment.useStubApi) {
            StubHttpClient(simulateOffline = environment.simulateOffline)
        } else {
            OkHttpClientAdapter(
                baseUrl = environment.apiBaseUrl,
                callFactory = okHttpClient,
            )
        }
}
