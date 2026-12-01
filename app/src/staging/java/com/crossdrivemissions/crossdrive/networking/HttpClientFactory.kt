package com.crossdrivemissions.crossdrive.networking

import com.crossdrivemissions.crossdrive.core.AppEnvironment
import okhttp3.OkHttpClient

internal object HttpClientFactory {
    fun create(
        environment: AppEnvironment,
        okHttpClient: OkHttpClient,
    ): HttpClient =
        OkHttpClientAdapter(
            baseUrl = environment.apiBaseUrl,
            callFactory = okHttpClient,
        )
}
