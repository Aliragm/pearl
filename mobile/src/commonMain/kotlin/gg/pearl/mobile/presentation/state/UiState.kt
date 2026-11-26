package gg.pearl.mobile.presentation.state

import gg.pearl.mobile.domain.failure.AppFailure

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>

    data object Empty : UiState<Nothing>

    data class Success<T>(
        val data: T,
        val isStale: Boolean = false,
    ) : UiState<T>

    data class Error(
        val failure: AppFailure,
        val message: String,
    ) : UiState<Nothing>
}
