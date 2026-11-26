package gg.pearl.mobile.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.domain.model.Review
import gg.pearl.mobile.presentation.components.AppBar
import gg.pearl.mobile.presentation.components.EmptyState
import gg.pearl.mobile.presentation.components.ErrorState
import gg.pearl.mobile.presentation.components.LastReviews
import gg.pearl.mobile.presentation.components.LoadingState
import gg.pearl.mobile.presentation.components.StaleDataBanner
import gg.pearl.mobile.presentation.components.TopTenMonth
import gg.pearl.mobile.presentation.components.TrendingGames
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.theme.PearlTheme
import gg.pearl.mobile.presentation.viewmodel.MenuData
import gg.pearl.mobile.presentation.viewmodel.MenuViewModel
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun MenuScreen(
    viewModel: MenuViewModel,
    onNavigateToProfile: (String) -> Unit = {},
    onGameClick: (String) -> Unit = {},
    onWriteReviewClick: (String) -> Unit = {},
    isExpandedWidth: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MenuScreenContent(
        uiState = uiState,
        onRetry = viewModel::onRetry,
        onNavigateToProfile = onNavigateToProfile,
        onGameClick = onGameClick,
        onWriteReviewClick = onWriteReviewClick,
        isExpandedWidth = isExpandedWidth,
    )
}

@Composable
fun MenuScreenContent(
    uiState: UiState<MenuData>,
    onRetry: () -> Unit,
    onNavigateToProfile: (String) -> Unit = {},
    onGameClick: (String) -> Unit = {},
    onWriteReviewClick: (String) -> Unit = {},
    isExpandedWidth: Boolean = false,
) {
    val successData = (uiState as? UiState.Success)?.data
    val currentUserId = successData?.currentUserId ?: "user-sensato"
    val games = successData?.games.orEmpty()

    AppBar(
        title = "Para você",
        actions = {
            IconButton(onClick = { onNavigateToProfile(currentUserId) }) {
                Icon(Icons.Filled.AccountCircle, contentDescription = "Meu perfil")
            }
        },
        floatingActionButton = {
            if (games.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { onWriteReviewClick(games.first().id) }
                ) {
                    Icon(
                        imageVector = Icons.Filled.RateReview,
                        contentDescription = "Nova avaliação"
                    )
                }
            }
        }
    ) { innerPadding ->
        when (uiState) {
            UiState.Loading -> {
                LoadingState(
                    message = "Carregando jogos e avaliações...",
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            UiState.Empty -> {
                EmptyState(
                    title = "Bem-vindo ao Pearl.gg",
                    message = "Ainda não há jogos ou avaliações carregados no feed.",
                    actionLabel = "Atualizar",
                    onActionClick = onRetry,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            is UiState.Error -> {
                ErrorState(
                    failure = uiState.failure,
                    message = uiState.message,
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            is UiState.Success -> {
                val data = uiState.data
                if (isExpandedWidth) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(0.55f),
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (uiState.isStale) {
                                item {
                                    StaleDataBanner(
                                        onRefresh = onRetry,
                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            item {
                                TrendingGames(
                                    games = data.games,
                                    onGameClick = onGameClick
                                )
                            }
                            item {
                                TopTenMonth(
                                    games = data.games,
                                    onGameClick = onGameClick
                                )
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(0.45f),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item {
                                LastReviews(
                                    reviews = data.reviews,
                                    onNavigateToProfile = onNavigateToProfile,
                                    onGameClick = onGameClick
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (uiState.isStale) {
                            item {
                                StaleDataBanner(
                                    onRefresh = onRetry,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                                )
                            }
                        }
                        item {
                            TrendingGames(
                                games = data.games,
                                onGameClick = onGameClick
                            )
                        }
                        item {
                            LastReviews(
                                reviews = data.reviews,
                                onNavigateToProfile = onNavigateToProfile,
                                onGameClick = onGameClick
                            )
                        }
                        item {
                            TopTenMonth(
                                games = data.games,
                                onGameClick = onGameClick
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun MenuScreenPreview() {
    PearlTheme {
        MenuScreenContent(
            uiState = UiState.Success(
                MenuData(
                    games = listOf(
                        Game(
                            id = "gta-vi",
                            name = "Grand Theft Auto VI",
                            developer = "Rockstar Games",
                            platforms = listOf("Playstation", "Xbox"),
                            meanScore = 4.8,
                        )
                    ),
                    reviews = listOf(
                        Review(
                            id = "rev-1",
                            gameId = "gta-vi",
                            gameName = "Grand Theft Auto VI",
                            userId = "user-sensato",
                            userName = "User sensato",
                            title = "Ambientação impecável",
                            content = "Mundo aberto impressionante.",
                            stars = 5,
                            date = "Hoje • 15:50",
                        )
                    ),
                    currentUserId = "user-sensato",
                )
            ),
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun MenuScreenEmptyPreview() {
    PearlTheme(darkTheme = true) {
        MenuScreenContent(
            uiState = UiState.Empty,
            onRetry = {},
        )
    }
}
