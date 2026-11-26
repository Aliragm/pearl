package gg.pearl.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import gg.pearl.mobile.domain.failure.AppFailure
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.repository.GameRepository
import gg.pearl.mobile.domain.repository.ReviewRepository
import gg.pearl.mobile.domain.repository.UserRepository
import gg.pearl.mobile.fakes.FakeGameRepository
import gg.pearl.mobile.fakes.FakeReviewRepository
import gg.pearl.mobile.fakes.FakeUserRepository
import gg.pearl.mobile.fakes.SampleFixtures
import gg.pearl.mobile.presentation.components.AdaptiveNavigationShell
import gg.pearl.mobile.presentation.components.LoadingState
import gg.pearl.mobile.presentation.screens.CreateReviewScreen
import gg.pearl.mobile.presentation.screens.GameDetailScreen
import gg.pearl.mobile.presentation.screens.MenuScreen
import gg.pearl.mobile.presentation.screens.ProfileScreen
import gg.pearl.mobile.presentation.screens.SearchScreen
import gg.pearl.mobile.presentation.theme.PearlTheme
import gg.pearl.mobile.presentation.viewmodel.CreateReviewViewModel
import gg.pearl.mobile.presentation.viewmodel.GameDetailViewModel
import gg.pearl.mobile.presentation.viewmodel.MenuViewModel
import gg.pearl.mobile.presentation.viewmodel.ProfileViewModel
import gg.pearl.mobile.presentation.viewmodel.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.compose.KoinApplication
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ScreenUiTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class TestLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this).apply {
            currentState = Lifecycle.State.RESUMED
        }
        override val lifecycle: Lifecycle get() = registry
    }

    private class TestViewModelStoreOwner : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    private fun ComposeUiTest.setPearlContent(content: @Composable () -> Unit) {
        setContent {
            val lifecycleOwner = remember { TestLifecycleOwner() }
            val viewModelStoreOwner = remember { TestViewModelStoreOwner() }
            CompositionLocalProvider(
                LocalLifecycleOwner provides lifecycleOwner,
                LocalViewModelStoreOwner provides viewModelStoreOwner,
            ) {
                PearlTheme {
                    content()
                }
            }
        }
    }

    @Test
    fun loadingStateHasAccessibleProgressIndicator() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPearlContent {
            LoadingState(message = "Carregando jogos...")
        }
        mainClock.advanceTimeByFrame()

        onNodeWithContentDescription("Carregando jogos...").assertIsDisplayed()
    }

    @Test
    fun menuScreenDisplaysGamesReviewsAndOfflineBanner() = runComposeUiTest {
        val viewModel = MenuViewModel(
            gameRepository = FakeGameRepository(
                gamesProvider = { DomainResult.Success(listOf(SampleFixtures.gameGta), isStale = true) }
            ),
            reviewRepository = FakeReviewRepository(),
            userRepository = FakeUserRepository(),
        )

        setPearlContent {
            MenuScreen(viewModel = viewModel)
        }

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Grand Theft Auto VI").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("Para você").assertIsDisplayed()
        onNodeWithText("Exibindo dados salvos localmente", substring = true).assertIsDisplayed()
        onNodeWithText("Ambientação impecável").assertIsDisplayed()
    }

    @Test
    fun menuScreenShowsErrorAndRetriesWhenButtonClicked() = runComposeUiTest {
        var shouldFail = true
        val viewModel = MenuViewModel(
            gameRepository = FakeGameRepository(
                gamesProvider = {
                    if (shouldFail) DomainResult.Failure(AppFailure.NoConnection)
                    else DomainResult.Success(listOf(SampleFixtures.gameGta))
                }
            ),
            reviewRepository = FakeReviewRepository(),
            userRepository = FakeUserRepository(),
        )

        setPearlContent {
            MenuScreen(viewModel = viewModel)
        }

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Tentar de novo").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("Sem conexão").assertIsDisplayed()
        shouldFail = false
        onNodeWithText("Tentar de novo").performClick()

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Grand Theft Auto VI").fetchSemanticsNodes().isNotEmpty()
        }
        onAllNodesWithText("Grand Theft Auto VI").onFirst().assertIsDisplayed()
    }

    @Test
    fun menuScreenShowsEmptyStateWithRefreshAction() = runComposeUiTest {
        val viewModel = MenuViewModel(
            gameRepository = FakeGameRepository(gamesProvider = { DomainResult.Success(emptyList()) }),
            reviewRepository = FakeReviewRepository(recentProvider = { DomainResult.Success(emptyList()) }),
            userRepository = FakeUserRepository(),
        )

        setPearlContent {
            MenuScreen(viewModel = viewModel)
        }

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Bem-vindo ao Pearl.gg").fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText("Bem-vindo ao Pearl.gg").assertIsDisplayed()
        onNodeWithText("Atualizar").assertIsDisplayed()
    }

    @Test
    fun searchScreenFiltersByPlatformAndClearsFilters() = runComposeUiTest {
        val viewModel = SearchViewModel(gameRepository = FakeGameRepository())

        setPearlContent {
            SearchScreen(viewModel = viewModel)
        }

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Grand Theft Auto VI").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("PC").performClick()
        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Nenhum jogo encontrado").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("Limpar filtros").performClick()
        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Grand Theft Auto VI").fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText("Zelda Tears of the Kingdom").assertIsDisplayed()
    }

    @Test
    fun gameDetailScreenRendersGameAndReviews() = runComposeUiTest {
        val viewModel = GameDetailViewModel(
            gameId = SampleFixtures.gameGta.id,
            gameRepository = FakeGameRepository(),
            reviewRepository = FakeReviewRepository(),
        )

        setPearlContent {
            GameDetailScreen(viewModel = viewModel, onBackClick = {})
        }

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Sinopse").fetchSemanticsNodes().isNotEmpty()
        }

        onAllNodesWithText("Grand Theft Auto VI").onFirst().assertIsDisplayed()
        onNodeWithText("Explore Vice City e Leonida.").assertIsDisplayed()
        onNodeWithText("Avaliar").assertIsDisplayed()
        onNodeWithText("Ambientação impecável").assertIsDisplayed()
    }

    @Test
    fun profileScreenRendersUserAndReviews() = runComposeUiTest {
        val viewModel = ProfileViewModel(
            userId = SampleFixtures.userSensato.id,
            userRepository = FakeUserRepository(),
            reviewRepository = FakeReviewRepository(),
        )

        setPearlContent {
            ProfileScreen(viewModel = viewModel, onBackClick = {})
        }

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Sobre mim").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("User sensato").assertIsDisplayed()
        onNodeWithText("Últimas avaliações").assertIsDisplayed()
        onNodeWithText("Grand Theft Auto VI").assertIsDisplayed()
    }

    @Test
    fun createReviewScreenValidatesInvalidAndSubmitsValidForm() = runComposeUiTest {
        val reviewRepo = FakeReviewRepository()
        val viewModel = CreateReviewViewModel(
            gameId = SampleFixtures.gameGta.id,
            gameRepository = FakeGameRepository(),
            reviewRepository = reviewRepo,
            userRepository = FakeUserRepository(),
        )
        var submitted = false

        setPearlContent {
            CreateReviewScreen(
                viewModel = viewModel,
                onBackClick = {},
                onReviewSubmitted = { submitted = true },
            )
        }

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Publicar").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("Publicar").performScrollTo().assertIsNotEnabled()

        onNodeWithText("Título da avaliação").performScrollTo().performTextInput("Obra prima absoluta")
        onNodeWithText("Análise detalhada")
            .performScrollTo()
            .performTextInput("História envolvente, ótima física e exploração incrível.")

        onNodeWithText("Publicar").performScrollTo().assertIsEnabled()
        onNodeWithText("Publicar").performClick()

        waitUntil(timeoutMillis = 5_000L) { submitted }
        assertTrue(submitted)
        assertEquals(1, reviewRepo.createdInputs.size)
    }

    @Test
    fun createReviewScreenKeepsTypedDataWhenSubmitFails() = runComposeUiTest {
        val reviewRepo = FakeReviewRepository(
            createProvider = { DomainResult.Failure(AppFailure.NoConnection) }
        )
        val viewModel = CreateReviewViewModel(
            gameId = SampleFixtures.gameGta.id,
            gameRepository = FakeGameRepository(),
            reviewRepository = reviewRepo,
            userRepository = FakeUserRepository(),
        )

        setPearlContent {
            CreateReviewScreen(
                viewModel = viewModel,
                onBackClick = {},
                onReviewSubmitted = {},
            )
        }

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Publicar").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("Título da avaliação").performScrollTo().performTextInput("Título preservado")
        onNodeWithText("Análise detalhada")
            .performScrollTo()
            .performTextInput("Conteúdo suficientemente longo para validar o formulário.")

        onNodeWithText("Publicar").performScrollTo().performClick()

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Sem conexão com a internet", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        onNodeWithText("Título preservado").performScrollTo().assertIsDisplayed()
        onNodeWithText("Conteúdo suficientemente longo para validar o formulário.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun navigationBetweenMenuSearchGameDetailAndProfileWorks() = runComposeUiTest {
        val fakeModule = module {
            single<GameRepository> { FakeGameRepository() }
            single<ReviewRepository> { FakeReviewRepository() }
            single<UserRepository> { FakeUserRepository() }

            viewModel { MenuViewModel(get(), get(), get()) }
            viewModel { SearchViewModel(get()) }
            viewModel { (gameId: String) -> GameDetailViewModel(gameId, get(), get()) }
            viewModel { (userId: String) -> ProfileViewModel(userId, get(), get()) }
            viewModel { (gameId: String) -> CreateReviewViewModel(gameId, get(), get(), get()) }
        }

        setPearlContent {
            KoinApplication(application = { modules(fakeModule) }) {
                AdaptiveNavigationShell(isExpandedWidth = false)
            }
        }

        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Para você").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("Pesquisa").performClick()
        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Zelda Tears of the Kingdom").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("Zelda Tears of the Kingdom").performClick()
        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Aventura em Hyrule.").fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText("Sinopse").assertIsDisplayed()

        onNodeWithContentDescription("Voltar").performClick()
        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("Perfil").fetchSemanticsNodes().isNotEmpty()
        }

        onNodeWithText("Perfil").performClick()
        waitUntil(timeoutMillis = 5_000L) {
            onAllNodesWithText("User sensato").fetchSemanticsNodes().isNotEmpty()
        }
        onNodeWithText("Sobre mim").assertIsDisplayed()
    }
}
