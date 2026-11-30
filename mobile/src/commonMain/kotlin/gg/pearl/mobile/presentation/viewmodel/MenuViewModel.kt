package gg.pearl.mobile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.domain.model.Review
import gg.pearl.mobile.domain.repository.GameRepository
import gg.pearl.mobile.domain.repository.ReviewRepository
import gg.pearl.mobile.domain.repository.UserRepository
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.state.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MenuData(
    val games: List<Game>,
    val reviews: List<Review>,
    val currentUserId: String,
)

class MenuViewModel(
    private val gameRepository: GameRepository,
    private val reviewRepository: ReviewRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<MenuData>>(UiState.Loading)
    val uiState: StateFlow<UiState<MenuData>> = _uiState.asStateFlow()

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
            val gamesResult = gameRepository.getGames()
            val reviewsResult = reviewRepository.getRecentReviews()

            _uiState.value = when {
                gamesResult is DomainResult.Failure ->
                    UiState.Error(
                        failure = gamesResult.failure,
                        message = gamesResult.failure.toUserMessage(),
                    )
                reviewsResult is DomainResult.Failure ->
                    UiState.Error(
                        failure = reviewsResult.failure,
                        message = reviewsResult.failure.toUserMessage(),
                    )
                gamesResult is DomainResult.Success && reviewsResult is DomainResult.Success -> {
                    val games = gamesResult.data
                    val reviews = reviewsResult.data
                    if (games.isEmpty() && reviews.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(
                            data = MenuData(
                                games = games,
                                reviews = reviews,
                                currentUserId = userRepository.getCurrentUserId(),
                            ),
                            isStale = gamesResult.isStale || reviewsResult.isStale,
                        )
                    }
                }
                else -> UiState.Empty
            }
        }
    }
}
