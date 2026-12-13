package com.nexoraradar.ai.data.security

import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.TlsVersion
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Enforces HTTPS-only connections, strict TLS 1.2/1.3 cipher suites, timeouts,
 * and rate-limit safety. Never disables SSL certificate verification.
 */
object SecureNetworkClient {

    private val httpsOnlyInterceptor = Interceptor { chain ->
        val request = chain.request()
        if (!request.url.isHttps) {
            throw IOException("Blocked non-HTTPS request to ${request.url.host}")
        }
        val response: Response = chain.proceed(request)
        if (response.code == 429) {
            response.close()
            throw IOException("Provider rate limit reached (HTTP 429). Backing off.")
        }
        response
    }

    private val strictTlsSpec = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
        .tlsVersions(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)
        .build()

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectionSpecs(listOf(strictTlsSpec))
            .addInterceptor(httpsOnlyInterceptor)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
