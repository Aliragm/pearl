package gg.pearl.mobile.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.domain.repository.GameRepository
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.state.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val selectedPlatform: String? = null,
    val platforms: List<String> = emptyList(),
    val selectedPreviewGameId: String? = null,
    val suggestions: List<String> = emptyList(),
    val resultsState: UiState<List<Game>> = UiState.Loading,
)

class SearchViewModel(
    private val gameRepository: GameRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SearchUiState(platforms = gameRepository.getAvailablePlatforms())
    )
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var lastLoadedGames: List<Game> = emptyList()
    private var lastLoadedIsStale: Boolean = false
    private var hasLoadedResults: Boolean = false

    init {
        fetchGames(query = "")
    }

    fun onSearchQueryChange(query: String) {
        fetchGames(query = query, updateQuery = { query })
    }

    fun onSearchSubmit() {
        fetchGames(query = _uiState.value.query)
    }

    fun onPlatformSelected(platform: String?) {
        _uiState.update { current ->
            if (!hasLoadedResults) {
                current.copy(selectedPlatform = platform)
            } else {
                val filtered = filterByPlatform(lastLoadedGames, platform)
                val nextPreviewId = resolvePreviewId(filtered, current.selectedPreviewGameId)
                val nextResultsState = if (filtered.isEmpty()) {
                    UiState.Empty
                } else {
                    UiState.Success(filtered, isStale = lastLoadedIsStale)
                }
                current.copy(
                    selectedPlatform = platform,
                    selectedPreviewGameId = nextPreviewId,
                    resultsState = nextResultsState,
                )
            }
        }
    }

    fun onClearFilters() {
        fetchGames(query = "", updateQuery = { "" }, clearPlatform = true)
    }

    fun onPreviewGameSelected(gameId: String) {
        _uiState.update { it.copy(selectedPreviewGameId = gameId) }
    }

    fun onRetry() {
        fetchGames(_uiState.value.query)
    }

    private fun fetchGames(
        query: String,
        updateQuery: ((String) -> String)? = null,
        clearPlatform: Boolean = false,
    ) {
        searchJob?.cancel()
        _uiState.update { current ->
            current.copy(
                query = updateQuery?.invoke(current.query) ?: current.query,
                selectedPlatform = if (clearPlatform) null else current.selectedPlatform,
                resultsState = UiState.Loading,
            )
        }
        searchJob = viewModelScope.launch {
            val result = if (query.isBlank()) {
                gameRepository.getGames()
            } else {
                gameRepository.searchGames(query)
            }

            when (result) {
                is DomainResult.Failure -> {
                    hasLoadedResults = false
                    _uiState.update { current ->
                        current.copy(
                            suggestions = emptyList(),
                            resultsState = UiState.Error(
                                failure = result.failure,
                                message = result.failure.toUserMessage(),
                            ),
                        )
                    }
                }
                is DomainResult.Success -> {
                    hasLoadedResults = true
                    lastLoadedGames = result.data
                    lastLoadedIsStale = result.isStale
                    _uiState.update { current ->
                        val filtered = filterByPlatform(result.data, current.selectedPlatform)
                        val suggestions = if (query.isBlank()) {
                            emptyList()
                        } else {
                            result.data.map { it.name }.distinct()
                        }
                        val nextPreviewId = resolvePreviewId(filtered, current.selectedPreviewGameId)
                        val nextResultsState = if (filtered.isEmpty()) {
                            UiState.Empty
                        } else {
                            UiState.Success(filtered, isStale = result.isStale)
                        }
                        current.copy(
                            suggestions = suggestions,
                            selectedPreviewGameId = nextPreviewId,
                            resultsState = nextResultsState,
                        )
                    }
                }
            }
        }
    }

    private fun filterByPlatform(games: List<Game>, platform: String?): List<Game> {
        if (platform == null) return games
        return games.filter { it.supportsPlatform(platform) }
    }

    private fun resolvePreviewId(games: List<Game>, currentPreviewId: String?): String? =
        games.find { it.id == currentPreviewId }?.id ?: games.firstOrNull()?.id
}
