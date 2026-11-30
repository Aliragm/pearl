package gg.pearl.mobile.data.remote

import gg.pearl.mobile.domain.failure.AppFailure
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ResponseException
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.JsonConvertException
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

private val UUID_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

fun String.isValidUuid(): Boolean = UUID_REGEX.matches(this)

fun Throwable.toAppFailure(): AppFailure {
    if (this is CancellationException) throw this

    return when (this) {
        is ClientRequestException -> {
            if (response.status == HttpStatusCode.NotFound) {
                AppFailure.NotFound(message)
            } else {
                AppFailure.InvalidResponse("HTTP ${response.status.value}")
            }
        }
        is ResponseException -> AppFailure.InvalidResponse("HTTP ${response.status.value}")
        is SerializationException -> AppFailure.InvalidResponse(message)
        is JsonConvertException -> AppFailure.InvalidResponse(message)
        is HttpRequestTimeoutException -> AppFailure.NoConnection
        is UnresolvedAddressException -> AppFailure.NoConnection
        is IOException -> AppFailure.NoConnection
        else -> {
            val nested = cause
            if (nested != null && nested !== this) {
                when (val mapped = nested.toAppFailure()) {
                    AppFailure.NoConnection,
                    is AppFailure.InvalidResponse,
                    is AppFailure.NotFound -> mapped
                    is AppFailure.Unexpected -> AppFailure.Unexpected(message)
                }
            } else {
                AppFailure.Unexpected(message)
            }
        }
    }
}
