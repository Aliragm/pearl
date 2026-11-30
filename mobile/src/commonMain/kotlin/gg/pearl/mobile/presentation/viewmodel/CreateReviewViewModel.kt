package gg.pearl.mobile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gg.pearl.mobile.domain.model.CreateReviewInput
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.domain.repository.GameRepository
import gg.pearl.mobile.domain.repository.ReviewRepository
import gg.pearl.mobile.domain.repository.UserRepository
import gg.pearl.mobile.domain.validation.ReviewFormValidation
import gg.pearl.mobile.domain.validation.validateReviewForm
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.state.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateReviewUiState(
    val gameState: UiState<Game> = UiState.Loading,
    val userName: String = "User sensato",
    val email: String = "sensato@pearl.gg",
    val title: String = "",
    val content: String = "",
    val stars: Int = 5,
    val hasSpoilers: Boolean = false,
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val isSubmitted: Boolean = false,
) {
    val validation: ReviewFormValidation
        get() = validateReviewForm(
            userName = userName,
            email = email,
            title = title,
            content = content,
            stars = stars,
        )
}

class CreateReviewViewModel(
    private val gameId: String,
    private val gameRepository: GameRepository,
    private val reviewRepository: ReviewRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateReviewUiState())
    val uiState: StateFlow<CreateReviewUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadGame()
    }

    fun onRetry() {
        loadGame()
    }

    fun loadGame() {
        loadJob?.cancel()
        _uiState.update { it.copy(gameState = UiState.Loading) }
        loadJob = viewModelScope.launch {
            val currentUserResult = userRepository.getUserProfile(userRepository.getCurrentUserId())
            val gameResult = gameRepository.getGameById(gameId)
            _uiState.update { current ->
                val resolvedUser = (currentUserResult as? DomainResult.Success)?.data
                val nextUserName = if (current.userName == "User sensato" && resolvedUser != null && resolvedUser.name.isNotBlank()) {
                    resolvedUser.name
                } else {
                    current.userName
                }
                val nextEmail = if (current.email == "sensato@pearl.gg" && resolvedUser != null && resolvedUser.email.isNotBlank()) {
                    resolvedUser.email
                } else {
                    current.email
                }
                val nextGameState = when (gameResult) {
                    is DomainResult.Failure -> UiState.Error(
                        failure = gameResult.failure,
                        message = gameResult.failure.toUserMessage(),
                    )
                    is DomainResult.Success -> UiState.Success(
                        data = gameResult.data,
                        isStale = gameResult.isStale,
                    )
                }
                current.copy(
                    gameState = nextGameState,
                    userName = nextUserName,
                    email = nextEmail,
                )
            }
        }
    }

    fun onUserNameChange(value: String) {
        _uiState.update { it.copy(userName = value, submitError = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, submitError = null) }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, submitError = null) }
    }

    fun onContentChange(value: String) {
        _uiState.update { it.copy(content = value, submitError = null) }
    }

    fun onStarsChange(value: Int) {
        _uiState.update { it.copy(stars = value, submitError = null) }
    }

    fun onHasSpoilersChange(value: Boolean) {
        _uiState.update { it.copy(hasSpoilers = value, submitError = null) }
    }

    fun onDismissSubmitError() {
        _uiState.update { it.copy(submitError = null) }
    }

    fun onSubmitReview() {
        val current = _uiState.value
        val game = (current.gameState as? UiState.Success)?.data ?: return
        if (!current.validation.isValid || current.isSubmitting) return

        _uiState.update { it.copy(isSubmitting = true, submitError = null) }
        viewModelScope.launch {
            val result = reviewRepository.createReview(
                CreateReviewInput(
                    gameId = game.id,
                    game = game,
                    userId = userRepository.getCurrentUserId(),
                    userName = current.userName.trim(),
                    email = current.email.trim(),
                    title = current.title.trim(),
                    content = current.content.trim(),
                    stars = current.stars,
                    hasSpoilers = current.hasSpoilers,
                )
            )
            when (result) {
                is DomainResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, isSubmitted = true) }
                }
                is DomainResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitError = result.failure.toUserMessage(),
                        )
                    }
                }
            }
        }
    }
}
