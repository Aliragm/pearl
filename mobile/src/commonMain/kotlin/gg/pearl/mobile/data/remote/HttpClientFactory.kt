package gg.pearl.mobile.data.remote

import gg.pearl.mobile.getBackendBaseUrl
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

@OptIn(ExperimentalSerializationApi::class)
fun createPearlJson(): Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
}

fun createPearlHttpClient(
    baseUrl: String = getBackendBaseUrl(),
    engine: HttpClientEngine? = null,
    json: Json = createPearlJson(),
): HttpClient {
    val normalizedBaseUrl = baseUrl.trimEnd('/') + "/"
    val config: HttpClientConfig<*>.() -> Unit = {
        expectSuccess = true
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 15_000
        }
        defaultRequest {
            url(normalizedBaseUrl)
        }
    }

    return if (engine != null) {
        HttpClient(engine, config)
    } else {
        HttpClient(config)
    }
}
