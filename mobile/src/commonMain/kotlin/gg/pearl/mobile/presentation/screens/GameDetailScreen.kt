package gg.pearl.mobile.presentation.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.presentation.components.AppBar
import gg.pearl.mobile.presentation.components.EmptyState
import gg.pearl.mobile.presentation.components.ErrorState
import gg.pearl.mobile.presentation.components.LoadingState
import gg.pearl.mobile.presentation.components.ReviewCard
import gg.pearl.mobile.presentation.components.StaleDataBanner
import gg.pearl.mobile.presentation.components.StarRatingBar
import gg.pearl.mobile.presentation.components.defaultGameCover
import gg.pearl.mobile.presentation.components.gameCoverDescription
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.theme.PearlTheme
import gg.pearl.mobile.presentation.viewmodel.GameDetailData
import gg.pearl.mobile.presentation.viewmodel.GameDetailViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import kotlin.math.roundToInt

@Composable
fun GameDetailScreen(
    viewModel: GameDetailViewModel,
    onBackClick: (() -> Unit)? = null,
    onWriteReviewClick: (String) -> Unit = {},
    onUserClick: (String) -> Unit = {},
    isExpandedWidth: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    GameDetailScreenContent(
        uiState = uiState,
        onRetry = viewModel::onRetry,
        onBackClick = onBackClick,
        onWriteReviewClick = onWriteReviewClick,
        onUserClick = onUserClick,
        isExpandedWidth = isExpandedWidth,
    )
}

@Composable
fun GameDetailScreenContent(
    uiState: UiState<GameDetailData>,
    onRetry: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    onWriteReviewClick: (String) -> Unit = {},
    onUserClick: (String) -> Unit = {},
    isExpandedWidth: Boolean = false,
) {
    val title = (uiState as? UiState.Success)?.data?.game?.name ?: "Detalhes do jogo"

    AppBar(
        title = title,
        onBackClick = onBackClick,
    ) { innerPadding ->
        when (uiState) {
            UiState.Loading -> {
                LoadingState(
                    message = "Carregando detalhes do jogo...",
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            UiState.Empty -> {
                EmptyState(
                    title = "Jogo indisponível",
                    message = "Não há detalhes disponíveis para este jogo no momento.",
                    actionLabel = "Tentar de novo",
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
                val game = uiState.data.game
                val reviews = uiState.data.reviews

                if (isExpandedWidth) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(0.45f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (uiState.isStale) {
                                StaleDataBanner(onRefresh = onRetry)
                            }
                            GameHeaderSection(
                                game = game,
                                onWriteReviewClick = { onWriteReviewClick(game.id) }
                            )
                        }

                        LazyColumn(
                            modifier = Modifier.weight(0.55f),
                            contentPadding = PaddingValues(bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item {
                                Text(
                                    text = "Avaliações da comunidade (${reviews.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.semantics { heading() }
                                )
                            }
                            if (reviews.isEmpty()) {
                                item {
                                    EmptyState(
                                        title = "Sem avaliações ainda",
                                        message = "Ninguém avaliou ${game.name} até o momento. Que tal inaugurar as análises?",
                                        actionLabel = "Avaliar",
                                        onActionClick = { onWriteReviewClick(game.id) }
                                    )
                                }
                            } else {
                                items(reviews, key = { it.id }) { review ->
                                    ReviewCard(
                                        onNavigateToProfile = { onUserClick(review.userId) },
                                        userName = review.userName,
                                        image = defaultGameCover(),
                                        contentDescription = gameCoverDescription(review.gameName),
                                        gameName = review.gameName,
                                        title = review.title,
                                        review = review.content,
                                        stars = review.stars,
                                        date = review.date
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(
                            start = 24.dp,
                            end = 24.dp,
                            top = 16.dp,
                            bottom = 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        if (uiState.isStale) {
                            item {
                                StaleDataBanner(onRefresh = onRetry)
                            }
                        }
                        item {
                            GameHeaderSection(
                                game = game,
                                onWriteReviewClick = { onWriteReviewClick(game.id) }
                            )
                        }
                        item {
                            Text(
                                text = "Avaliações da comunidade (${reviews.size})",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                        if (reviews.isEmpty()) {
                            item {
                                EmptyState(
                                    title = "Sem avaliações ainda",
                                    message = "Ninguém avaliou ${game.name} até o momento. Que tal inaugurar as análises?",
                                    actionLabel = "Avaliar",
                                    onActionClick = { onWriteReviewClick(game.id) }
                                )
                            }
                        } else {
                            items(reviews, key = { it.id }) { review ->
                                ReviewCard(
                                    onNavigateToProfile = { onUserClick(review.userId) },
                                    userName = review.userName,
                                    image = defaultGameCover(),
                                    contentDescription = gameCoverDescription(review.gameName),
                                    gameName = review.gameName,
                                    title = review.title,
                                    review = review.content,
                                    stars = review.stars,
                                    date = review.date
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameHeaderSection(
    game: Game,
    onWriteReviewClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(
            painter = painterResource(defaultGameCover()),
            contentDescription = gameCoverDescription(game.name),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(MaterialTheme.shapes.extraLarge)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = game.developer,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StarRatingBar(
                    stars = game.meanScore.roundToInt(),
                    starSize = 24.dp
                )
            }

            FilledTonalButton(onClick = onWriteReviewClick) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Avaliar")
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            game.platforms.forEach { platform ->
                AssistChip(
                    onClick = {},
                    label = { Text(platform) }
                )
            }
        }

        Text(
            text = "Sinopse",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() }
        )

        Text(
            text = game.synopsis,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun GameDetailScreenPreview() {
    PearlTheme {
        GameDetailScreenContent(
            uiState = UiState.Success(
                GameDetailData(
                    game = Game(
                        id = "gta-vi",
                        name = "Grand Theft Auto VI",
                        developer = "Rockstar Games",
                        platforms = listOf("Playstation", "Xbox"),
                        meanScore = 4.8,
                        synopsis = "Explore Leonida e Vice City.",
                    ),
                    reviews = emptyList(),
                )
            ),
            onRetry = {},
            onBackClick = {},
        )
    }
}
