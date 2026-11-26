package gg.pearl.mobile.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gg.pearl.mobile.domain.model.UserProfile
import gg.pearl.mobile.presentation.components.AppBar
import gg.pearl.mobile.presentation.components.EmptyState
import gg.pearl.mobile.presentation.components.ErrorState
import gg.pearl.mobile.presentation.components.LoadingState
import gg.pearl.mobile.presentation.components.ProfileDescription
import gg.pearl.mobile.presentation.components.ProfileReviewCard
import gg.pearl.mobile.presentation.components.ProfileTop
import gg.pearl.mobile.presentation.components.StaleDataBanner
import gg.pearl.mobile.presentation.components.defaultGameCover
import gg.pearl.mobile.presentation.components.gameCoverDescription
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.theme.PearlTheme
import gg.pearl.mobile.presentation.viewmodel.ProfileData
import gg.pearl.mobile.presentation.viewmodel.ProfileViewModel
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBackClick: (() -> Unit)? = null,
    onGameClick: (String) -> Unit = {},
    isExpandedWidth: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProfileScreenContent(
        uiState = uiState,
        onRetry = viewModel::onRetry,
        onBackClick = onBackClick,
        onGameClick = onGameClick,
        isExpandedWidth = isExpandedWidth,
    )
}

@Composable
fun ProfileScreenContent(
    uiState: UiState<ProfileData>,
    onRetry: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    onGameClick: (String) -> Unit = {},
    isExpandedWidth: Boolean = false,
) {
    AppBar(
        title = "Perfil",
        onBackClick = onBackClick,
    ) { innerPadding ->
        when (uiState) {
            UiState.Loading -> {
                LoadingState(
                    message = "Carregando perfil...",
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            UiState.Empty -> {
                EmptyState(
                    title = "Perfil indisponível",
                    message = "Não foi possível carregar as informações deste perfil.",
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
                val user = uiState.data.user
                val reviews = uiState.data.reviews

                if (isExpandedWidth) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(0.4f),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            if (uiState.isStale) {
                                StaleDataBanner(onRefresh = onRetry)
                            }
                            ProfileTop(userName = user.name)
                            ProfileDescription(description = user.description)
                        }

                        LazyColumn(
                            modifier = Modifier.weight(0.6f),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            item {
                                ProfileReviewsHeader()
                            }
                            if (reviews.isEmpty()) {
                                item {
                                    EmptyState(
                                        title = "Nenhuma avaliação publicada",
                                        message = "${user.name} ainda não publicou avaliações de jogos."
                                    )
                                }
                            } else {
                                items(reviews, key = { it.id }) { review ->
                                    ProfileReviewCard(
                                        image = defaultGameCover(),
                                        contentDescription = gameCoverDescription(review.gameName),
                                        gameName = review.gameName,
                                        review = review.content,
                                        date = review.date,
                                        stars = review.stars,
                                        onClick = { onGameClick(review.gameId) }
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
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        if (uiState.isStale) {
                            item {
                                StaleDataBanner(onRefresh = onRetry)
                            }
                        }
                        item { ProfileTop(userName = user.name) }
                        item { ProfileDescription(description = user.description) }
                        item { ProfileReviewsHeader() }
                        if (reviews.isEmpty()) {
                            item {
                                EmptyState(
                                    title = "Nenhuma avaliação publicada",
                                    message = "${user.name} ainda não publicou avaliações de jogos."
                                )
                            }
                        } else {
                            items(reviews, key = { it.id }) { review ->
                                ProfileReviewCard(
                                    image = defaultGameCover(),
                                    contentDescription = gameCoverDescription(review.gameName),
                                    gameName = review.gameName,
                                    review = review.content,
                                    date = review.date,
                                    stars = review.stars,
                                    onClick = { onGameClick(review.gameId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileReviewsHeader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { heading() }
    ) {
        Text(
            text = "Últimas avaliações",
            style = MaterialTheme.typography.headlineMedium,
        )
        Box(
            modifier = Modifier
                .padding(start = 16.dp)
                .size(28.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.onSurfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.surface,
            )
        }
    }
}

@Preview
@Composable
private fun ProfileScreenPreview() {
    PearlTheme {
        ProfileScreenContent(
            uiState = UiState.Success(
                ProfileData(
                    user = UserProfile(
                        id = "user-sensato",
                        name = "User sensato",
                        description = "Entusiasta de RPGs e jogos de mundo aberto.",
                    ),
                    reviews = emptyList(),
                )
            ),
            onRetry = {},
            onBackClick = {},
        )
    }
}
