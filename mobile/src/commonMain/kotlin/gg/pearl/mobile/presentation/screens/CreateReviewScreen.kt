package gg.pearl.mobile.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.presentation.components.AppBar
import gg.pearl.mobile.presentation.components.EmptyState
import gg.pearl.mobile.presentation.components.ErrorState
import gg.pearl.mobile.presentation.components.LoadingState
import gg.pearl.mobile.presentation.components.StaleDataBanner
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.theme.PearlTheme
import gg.pearl.mobile.presentation.viewmodel.CreateReviewUiState
import gg.pearl.mobile.presentation.viewmodel.CreateReviewViewModel
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun CreateReviewScreen(
    viewModel: CreateReviewViewModel,
    onBackClick: () -> Unit,
    onReviewSubmitted: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSubmitted) {
        if (uiState.isSubmitted) {
            onReviewSubmitted()
        }
    }

    CreateReviewScreenContent(
        uiState = uiState,
        onRetry = viewModel::onRetry,
        onBackClick = onBackClick,
        onUserNameChange = viewModel::onUserNameChange,
        onEmailChange = viewModel::onEmailChange,
        onTitleChange = viewModel::onTitleChange,
        onContentChange = viewModel::onContentChange,
        onStarsChange = viewModel::onStarsChange,
        onHasSpoilersChange = viewModel::onHasSpoilersChange,
        onSubmitReview = viewModel::onSubmitReview,
    )
}

@Composable
fun CreateReviewScreenContent(
    uiState: CreateReviewUiState,
    onRetry: () -> Unit,
    onBackClick: () -> Unit,
    onUserNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onStarsChange: (Int) -> Unit,
    onHasSpoilersChange: (Boolean) -> Unit,
    onSubmitReview: () -> Unit,
) {
    val gameName = (uiState.gameState as? UiState.Success)?.data?.name ?: "Avaliar jogo"

    AppBar(
        title = if (uiState.gameState is UiState.Success) "Avaliar $gameName" else "Nova avaliação",
        onBackClick = onBackClick,
    ) { innerPadding ->
        when (val gameState = uiState.gameState) {
            UiState.Loading -> {
                LoadingState(
                    message = "Carregando dados do jogo...",
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            UiState.Empty -> {
                EmptyState(
                    title = "Jogo não encontrado",
                    message = "Selecione um jogo válido para publicar sua avaliação.",
                    actionLabel = "Voltar",
                    onActionClick = onBackClick,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            is UiState.Error -> {
                ErrorState(
                    failure = gameState.failure,
                    message = gameState.message,
                    onRetry = onRetry,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            is UiState.Success -> {
                val game = gameState.data
                val validation = uiState.validation

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (gameState.isStale) {
                        StaleDataBanner(onRefresh = onRetry)
                    }

                    uiState.submitError?.let { errorMsg ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    Text(
                        text = "Sua nota para ${game.name}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (starValue in 1..5) {
                            val isSelected = starValue <= uiState.stars
                            Row(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .selectable(
                                        selected = (uiState.stars == starValue),
                                        onClick = { onStarsChange(starValue) },
                                        role = Role.RadioButton
                                    )
                                    .semantics {
                                        contentDescription = "$starValue de 5 estrelas"
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            text = "${uiState.stars}/5",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    if (validation.starsError != null) {
                        Text(
                            text = validation.starsError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    OutlinedTextField(
                        value = uiState.userName,
                        onValueChange = onUserNameChange,
                        label = { Text("Seu nome de usuário") },
                        singleLine = true,
                        isError = validation.userNameError != null,
                        supportingText = {
                            validation.userNameError?.let { Text(it) }
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.email,
                        onValueChange = onEmailChange,
                        label = { Text("E-mail do avaliador") },
                        singleLine = true,
                        isError = validation.emailError != null,
                        supportingText = {
                            validation.emailError?.let { Text(it) }
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        label = { Text("Título da avaliação") },
                        placeholder = { Text("Ex.: Mundo aberto vivo e história envolvente") },
                        singleLine = true,
                        isError = validation.titleError != null,
                        supportingText = {
                            validation.titleError?.let { Text(it) }
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.content,
                        onValueChange = onContentChange,
                        label = { Text("Análise detalhada") },
                        placeholder = { Text("Compartilhe seus pontos sobre gameplay, gráficos e narrativa...") },
                        minLines = 4,
                        isError = validation.contentError != null,
                        supportingText = {
                            validation.contentError?.let { Text(it) }
                                ?: Text("Mínimo de 15 caracteres (${uiState.content.trim().length}/15)")
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .toggleable(
                                value = uiState.hasSpoilers,
                                role = Role.Switch,
                                onValueChange = onHasSpoilersChange
                            )
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                            Text(
                                text = "Esta avaliação contém spoilers",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Avise outros jogadores antes de exibir detalhes da história",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.hasSpoilers,
                            onCheckedChange = null
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBackClick,
                            enabled = !uiState.isSubmitting,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Cancelar")
                        }

                        Button(
                            onClick = onSubmitReview,
                            enabled = validation.isValid && !uiState.isSubmitting,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .semantics { contentDescription = "Enviando avaliação..." },
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Publicar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun CreateReviewScreenInvalidPreview() {
    PearlTheme {
        CreateReviewScreenContent(
            uiState = CreateReviewUiState(
                gameState = UiState.Success(
                    Game(
                        id = "gta-vi",
                        name = "Grand Theft Auto VI",
                        developer = "Rockstar Games",
                    )
                ),
                title = "",
                content = "Curto",
            ),
            onRetry = {},
            onBackClick = {},
            onUserNameChange = {},
            onEmailChange = {},
            onTitleChange = {},
            onContentChange = {},
            onStarsChange = {},
            onHasSpoilersChange = {},
            onSubmitReview = {},
        )
    }
}

@Preview
@Composable
private fun CreateReviewScreenValidDarkPreview() {
    PearlTheme(darkTheme = true) {
        CreateReviewScreenContent(
            uiState = CreateReviewUiState(
                gameState = UiState.Success(
                    Game(
                        id = "gta-vi",
                        name = "Grand Theft Auto VI",
                        developer = "Rockstar Games",
                    )
                ),
                title = "Excelente evolução da franquia",
                content = "A direção de arte e a física dos veículos estão em outro patamar neste título.",
                stars = 5,
                hasSpoilers = true,
            ),
            onRetry = {},
            onBackClick = {},
            onUserNameChange = {},
            onEmailChange = {},
            onTitleChange = {},
            onContentChange = {},
            onStarsChange = {},
            onHasSpoilersChange = {},
            onSubmitReview = {},
        )
    }
}
