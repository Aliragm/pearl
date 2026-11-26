package gg.pearl.mobile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Review
import gg.pearl.mobile.domain.model.UserProfile
import gg.pearl.mobile.domain.repository.ReviewRepository
import gg.pearl.mobile.domain.repository.UserRepository
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.state.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileData(
    val user: UserProfile,
    val reviews: List<Review>,
)

class ProfileViewModel(
    private val userId: String,
    private val userRepository: UserRepository,
    private val reviewRepository: ReviewRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<ProfileData>>(UiState.Loading)
    val uiState: StateFlow<UiState<ProfileData>> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun onRetry() {
        load()
    }

    fun load() {
        loadJob?.cancel()
        _uiState.value = UiState.Loading
        loadJob = viewModelScope.launch {
            when (val userResult = userRepository.getUserProfile(userId)) {
                is DomainResult.Failure -> {
                    _uiState.value = UiState.Error(
                        failure = userResult.failure,
                        message = userResult.failure.toUserMessage(),
                    )
                }
                is DomainResult.Success -> {
                    val user = userResult.data
                    when (val reviewsResult = reviewRepository.getReviewsByUser(user.id)) {
                        is DomainResult.Failure -> {
                            _uiState.value = UiState.Error(
                                failure = reviewsResult.failure,
                                message = reviewsResult.failure.toUserMessage(),
                            )
                        }
                        is DomainResult.Success -> {
                            _uiState.value = UiState.Success(
                                data = ProfileData(
                                    user = user,
                                    reviews = reviewsResult.data,
                                ),
                                isStale = userResult.isStale || reviewsResult.isStale,
                            )
                        }
                    }
                }
            }
        }
    }
}
