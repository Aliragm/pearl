package gg.pearl.mobile.domain.model

import gg.pearl.mobile.domain.failure.AppFailure

sealed interface DomainResult<out T> {
    data class Success<T>(
        val data: T,
        val isStale: Boolean = false,
    ) : DomainResult<T>

    data class Failure(
        val failure: AppFailure,
    ) : DomainResult<Nothing>
}
