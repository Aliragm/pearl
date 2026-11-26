package gg.pearl.mobile.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.presentation.components.AppSearchBar
import gg.pearl.mobile.presentation.components.EmptyState
import gg.pearl.mobile.presentation.components.ErrorState
import gg.pearl.mobile.presentation.components.FilterBar
import gg.pearl.mobile.presentation.components.LoadingState
import gg.pearl.mobile.presentation.components.SearchCard
import gg.pearl.mobile.presentation.components.StaleDataBanner
import gg.pearl.mobile.presentation.components.StarRatingBar
import gg.pearl.mobile.presentation.components.defaultGameCover
import gg.pearl.mobile.presentation.components.gameCoverDescription
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.theme.PearlTheme
import gg.pearl.mobile.presentation.viewmodel.SearchUiState
import gg.pearl.mobile.presentation.viewmodel.SearchViewModel
import org.jetbrains.compose.ui.tooling.preview.Preview
import kotlin.math.roundToInt

private val SearchBarSpace: Dp = 80.dp
private val FilterBarSpace: Dp = 56.dp

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onGameClick: (String) -> Unit = {},
    onWriteReviewClick: (String) -> Unit = {},
    isExpandedWidth: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SearchScreenContent(
        uiState = uiState,
        onQueryChange = viewModel::onSearchQueryChange,
        onSearch = { viewModel.onSearchSubmit() },
        onPlatformSelected = viewModel::onPlatformSelected,
        onClearFilters = viewModel::onClearFilters,
        onRetry = viewModel::onRetry,
        onPreviewGameSelected = viewModel::onPreviewGameSelected,
        onGameClick = onGameClick,
        onWriteReviewClick = onWriteReviewClick,
        isExpandedWidth = isExpandedWidth,
    )
}

@Composable
fun SearchScreenContent(
    uiState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onPlatformSelected: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onPreviewGameSelected: (String) -> Unit,
    onGameClick: (String) -> Unit = {},
    onWriteReviewClick: (String) -> Unit = {},
    isExpandedWidth: Boolean = false,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (val results = uiState.resultsState) {
            UiState.Loading -> {
                LoadingState(
                    message = "Buscando jogos...",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = SearchBarSpace + FilterBarSpace)
                )
            }

            UiState.Empty -> {
                val hasFilters = uiState.selectedPlatform != null || uiState.query.isNotBlank()
                EmptyState(
                    title = "Nenhum jogo encontrado",
                    message = "Não encontramos resultados para os filtros selecionados. Tente limpar o filtro de plataforma ou buscar outro termo.",
                    icon = Icons.Outlined.SearchOff,
                    actionLabel = if (hasFilters) "Limpar filtros" else "Tentar de novo",
                    onActionClick = if (hasFilters) onClearFilters else onRetry,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = SearchBarSpace + FilterBarSpace)
                )
            }

            is UiState.Error -> {
                ErrorState(
                    failure = results.failure,
                    message = results.message,
                    onRetry = onRetry,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = SearchBarSpace + FilterBarSpace)
                )
            }

            is UiState.Success -> {
                val filteredGames = results.data
                if (isExpandedWidth) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = SearchBarSpace + FilterBarSpace,
                                bottom = 16.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (results.isStale) {
                            StaleDataBanner(onRefresh = onRetry)
                        }
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 160.dp),
                                modifier = Modifier.weight(0.6f).fillMaxHeight(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(filteredGames, key = { it.id }) { game ->
                                    SearchCard(
                                        image = defaultGameCover(),
                                        contentDescription = gameCoverDescription(game.name),
                                        name = game.name,
                                        developer = game.developer,
                                        width = Dp.Unspecified,
                                        onClick = { onPreviewGameSelected(game.id) }
                                    )
                                }
                            }

                            val activeGame = filteredGames.find { it.id == uiState.selectedPreviewGameId }
                                ?: filteredGames.first()
                            Card(
                                modifier = Modifier.weight(0.4f).fillMaxHeight(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = activeGame.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    Text(
                                        text = activeGame.developer,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    StarRatingBar(
                                        stars = activeGame.meanScore.roundToInt(),
                                        starSize = 20.dp
                                    )
                                    Text(
                                        text = "Plataformas: ${activeGame.platforms.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = activeGame.synopsis,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onGameClick(activeGame.id) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Ver página")
                                        }
                                        Button(
                                            onClick = { onWriteReviewClick(activeGame.id) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Avaliar")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = SearchBarSpace + FilterBarSpace,
                            bottom = 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (results.isStale) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                StaleDataBanner(onRefresh = onRetry)
                            }
                        }
                        items(filteredGames, key = { it.id }) { game ->
                            SearchCard(
                                image = defaultGameCover(),
                                contentDescription = gameCoverDescription(game.name),
                                name = game.name,
                                developer = game.developer,
                                width = Dp.Unspecified,
                                onClick = { onGameClick(game.id) }
                            )
                        }
                    }
                }
            }
        }

        FilterBar(
            platforms = uiState.platforms,
            selectedPlatform = uiState.selectedPlatform,
            onPlatformSelected = onPlatformSelected,
            topInset = SearchBarSpace,
        )

        AppSearchBar(
            query = uiState.query,
            onQueryChange = onQueryChange,
            onSearch = onSearch,
            searchResults = uiState.suggestions,
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        )
    }
}

@Preview
@Composable
private fun SearchScreenPreview() {
    PearlTheme {
        SearchScreenContent(
            uiState = SearchUiState(
                platforms = listOf("Playstation", "Xbox", "PC", "Nintendo"),
                resultsState = UiState.Success(
                    listOf(
                        Game(
                            id = "gta-vi",
                            name = "Grand Theft Auto VI",
                            developer = "Rockstar Games",
                            platforms = listOf("Playstation", "Xbox"),
                            meanScore = 4.8,
                        )
                    )
                )
            ),
            onQueryChange = {},
            onSearch = {},
            onPlatformSelected = {},
            onClearFilters = {},
            onRetry = {},
            onPreviewGameSelected = {},
        )
    }
}

@Preview
@Composable
private fun SearchScreenEmptyPreview() {
    PearlTheme(darkTheme = true) {
        SearchScreenContent(
            uiState = SearchUiState(
                platforms = listOf("Playstation", "Xbox", "PC", "Nintendo"),
                resultsState = UiState.Empty,
            ),
            onQueryChange = {},
            onSearch = {},
            onPlatformSelected = {},
            onClearFilters = {},
            onRetry = {},
            onPreviewGameSelected = {},
        )
    }
}
