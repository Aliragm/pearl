package gg.pearl.mobile.domain.failure

sealed interface AppFailure {
    data object NoConnection : AppFailure
    data class InvalidResponse(val details: String? = null) : AppFailure
    data class NotFound(val resource: String? = null) : AppFailure
    data class Unexpected(val details: String? = null) : AppFailure
}
