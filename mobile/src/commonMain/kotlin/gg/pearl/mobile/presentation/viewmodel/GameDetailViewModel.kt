package gg.pearl.mobile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.domain.model.Review
import gg.pearl.mobile.domain.repository.GameRepository
import gg.pearl.mobile.domain.repository.ReviewRepository
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.state.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class GameDetailData(
    val game: Game,
    val reviews: List<Review>,
)

class GameDetailViewModel(
    private val gameId: String,
    private val gameRepository: GameRepository,
    private val reviewRepository: ReviewRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<GameDetailData>>(UiState.Loading)
    val uiState: StateFlow<UiState<GameDetailData>> = _uiState.asStateFlow()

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
            when (val gameResult = gameRepository.getGameById(gameId)) {
                is DomainResult.Failure -> {
                    _uiState.value = UiState.Error(
                        failure = gameResult.failure,
                        message = gameResult.failure.toUserMessage(),
                    )
                }
                is DomainResult.Success -> {
                    val game = gameResult.data
                    when (val reviewsResult = reviewRepository.getReviewsByGame(game.id)) {
                        is DomainResult.Failure -> {
                            _uiState.value = UiState.Error(
                                failure = reviewsResult.failure,
                                message = reviewsResult.failure.toUserMessage(),
                            )
                        }
                        is DomainResult.Success -> {
                            _uiState.value = UiState.Success(
                                data = GameDetailData(
                                    game = game,
                                    reviews = reviewsResult.data,
                                ),
                                isStale = gameResult.isStale || reviewsResult.isStale,
                            )
                        }
                    }
                }
            }
        }
    }
}
