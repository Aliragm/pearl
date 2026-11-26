package gg.pearl.mobile

import app.cash.turbine.test
import gg.pearl.mobile.domain.failure.AppFailure
import gg.pearl.mobile.domain.model.DomainResult
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.domain.model.UserProfile
import gg.pearl.mobile.fakes.FakeGameRepository
import gg.pearl.mobile.fakes.FakeReviewRepository
import gg.pearl.mobile.fakes.FakeUserRepository
import gg.pearl.mobile.fakes.SampleFixtures
import gg.pearl.mobile.presentation.state.UiState
import gg.pearl.mobile.presentation.viewmodel.CreateReviewViewModel
import gg.pearl.mobile.presentation.viewmodel.GameDetailData
import gg.pearl.mobile.presentation.viewmodel.GameDetailViewModel
import gg.pearl.mobile.presentation.viewmodel.MenuData
import gg.pearl.mobile.presentation.viewmodel.MenuViewModel
import gg.pearl.mobile.presentation.viewmodel.ProfileData
import gg.pearl.mobile.presentation.viewmodel.ProfileViewModel
import gg.pearl.mobile.presentation.viewmodel.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {

    @Test
    fun menuViewModelLoadingToSuccess() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MenuViewModel(
                gameRepository = FakeGameRepository(),
                reviewRepository = FakeReviewRepository(),
                userRepository = FakeUserRepository(),
            )

            viewModel.uiState.test {
                assertIs<UiState.Loading>(awaitItem())
                val success = assertIs<UiState.Success<MenuData>>(awaitItem())
                assertFalse(success.isStale)
                assertEquals(2, success.data.games.size)
                assertEquals(1, success.data.reviews.size)
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun menuViewModelLoadingToEmpty() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MenuViewModel(
                gameRepository = FakeGameRepository(gamesProvider = { DomainResult.Success(emptyList()) }),
                reviewRepository = FakeReviewRepository(recentProvider = { DomainResult.Success(emptyList()) }),
                userRepository = FakeUserRepository(),
            )

            viewModel.uiState.test {
                assertIs<UiState.Loading>(awaitItem())
                assertIs<UiState.Empty>(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun menuViewModelNoConnectionErrorAndRetryRecovers() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var shouldFail = true
            val gameRepo = FakeGameRepository(
                gamesProvider = {
                    if (shouldFail) DomainResult.Failure(AppFailure.NoConnection)
                    else DomainResult.Success(listOf(SampleFixtures.gameGta))
                }
            )
            val viewModel = MenuViewModel(
                gameRepository = gameRepo,
                reviewRepository = FakeReviewRepository(),
                userRepository = FakeUserRepository(),
            )

            viewModel.uiState.test {
                assertIs<UiState.Loading>(awaitItem())
                val error = assertIs<UiState.Error>(awaitItem())
                assertEquals(AppFailure.NoConnection, error.failure)
                assertTrue(error.message.contains("Sem conexão", ignoreCase = true))

                shouldFail = false
                viewModel.onRetry()

                assertIs<UiState.Loading>(awaitItem())
                val recovered = assertIs<UiState.Success<MenuData>>(awaitItem())
                assertEquals("Grand Theft Auto VI", recovered.data.games.first().name)
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun menuViewModelInvalidResponseFailure() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MenuViewModel(
                gameRepository = FakeGameRepository(
                    gamesProvider = { DomainResult.Failure(AppFailure.InvalidResponse("HTTP 500")) }
                ),
                reviewRepository = FakeReviewRepository(),
                userRepository = FakeUserRepository(),
            )

            viewModel.uiState.test {
                assertIs<UiState.Loading>(awaitItem())
                val error = assertIs<UiState.Error>(awaitItem())
                assertIs<AppFailure.InvalidResponse>(error.failure)
                assertTrue(error.message.contains("servidor", ignoreCase = true))
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun menuViewModelPropagatesStaleFlagFromCache() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = MenuViewModel(
                gameRepository = FakeGameRepository(
                    gamesProvider = { DomainResult.Success(listOf(SampleFixtures.gameGta), isStale = true) }
                ),
                reviewRepository = FakeReviewRepository(),
                userRepository = FakeUserRepository(),
            )

            viewModel.uiState.test {
                assertIs<UiState.Loading>(awaitItem())
                val success = assertIs<UiState.Success<MenuData>>(awaitItem())
                assertTrue(success.isStale)
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun searchViewModelQueryChangeAndPlatformFilter() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val gameRepo = FakeGameRepository()
            val viewModel = SearchViewModel(gameRepository = gameRepo)

            viewModel.uiState.test {
                val initial = awaitItem()
                assertIs<UiState.Loading>(initial.resultsState)

                val loaded = awaitItem()
                val initialGames = assertIs<UiState.Success<List<Game>>>(loaded.resultsState).data
                assertEquals(2, initialGames.size)

                viewModel.onSearchQueryChange("Zelda")
                val searching = awaitItem()
                assertEquals("Zelda", searching.query)
                assertIs<UiState.Loading>(searching.resultsState)

                val searched = awaitItem()
                val zeldaOnly = assertIs<UiState.Success<List<Game>>>(searched.resultsState).data
                assertEquals(listOf(SampleFixtures.gameZelda), zeldaOnly)

                viewModel.onPlatformSelected("PC")
                val emptyByPlatform = awaitItem()
                assertEquals("PC", emptyByPlatform.selectedPlatform)
                assertIs<UiState.Empty>(emptyByPlatform.resultsState)

                viewModel.onClearFilters()
                val clearing = awaitItem()
                assertEquals("", clearing.query)
                assertEquals(null, clearing.selectedPlatform)
                assertIs<UiState.Loading>(clearing.resultsState)

                val restored = awaitItem()
                val allGames = assertIs<UiState.Success<List<Game>>>(restored.resultsState).data
                assertEquals(2, allGames.size)
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun gameDetailAndProfileViewModelsLoadAndRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val detailVm = GameDetailViewModel(
                gameId = SampleFixtures.gameGta.id,
                gameRepository = FakeGameRepository(),
                reviewRepository = FakeReviewRepository(),
            )
            detailVm.uiState.test {
                assertIs<UiState.Loading>(awaitItem())
                val success = assertIs<UiState.Success<GameDetailData>>(awaitItem())
                assertEquals("Grand Theft Auto VI", success.data.game.name)
                assertEquals(1, success.data.reviews.size)
                cancelAndIgnoreRemainingEvents()
            }

            var profileFails = true
            val profileVm = ProfileViewModel(
                userId = SampleFixtures.userSensato.id,
                userRepository = FakeUserRepository(
                    profileProvider = {
                        if (profileFails) DomainResult.Failure(AppFailure.NoConnection)
                        else DomainResult.Success<UserProfile>(SampleFixtures.userSensato)
                    }
                ),
                reviewRepository = FakeReviewRepository(),
            )
            profileVm.uiState.test {
                assertIs<UiState.Loading>(awaitItem())
                assertEquals(AppFailure.NoConnection, assertIs<UiState.Error>(awaitItem()).failure)

                profileFails = false
                profileVm.onRetry()
                assertIs<UiState.Loading>(awaitItem())
                val profileSuccess = assertIs<UiState.Success<ProfileData>>(awaitItem())
                assertEquals("User sensato", profileSuccess.data.user.name)
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun createReviewViewModelPreservesFormOnFailureAndSubmitsOnRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var shouldFailSubmit = true
            val reviewRepo = FakeReviewRepository(
                createProvider = { input ->
                    if (shouldFailSubmit) {
                        DomainResult.Failure(AppFailure.NoConnection)
                    } else {
                        DomainResult.Success(SampleFixtures.reviewOne.copy(title = input.title, content = input.content))
                    }
                }
            )
            val viewModel = CreateReviewViewModel(
                gameId = SampleFixtures.gameGta.id,
                gameRepository = FakeGameRepository(),
                reviewRepository = reviewRepo,
                userRepository = FakeUserRepository(),
            )

            viewModel.uiState.test {
                assertIs<UiState.Loading>(awaitItem().gameState)
                assertIs<UiState.Success<Game>>(awaitItem().gameState)

                viewModel.onTitleChange("Experiência incrível")
                assertEquals("Experiência incrível", awaitItem().title)

                viewModel.onContentChange("Narrativa envolvente e desempenho sólido em todas as missões.")
                assertEquals("Narrativa envolvente e desempenho sólido em todas as missões.", awaitItem().content)

                viewModel.onStarsChange(4)
                assertEquals(4, awaitItem().stars)

                viewModel.onSubmitReview()
                assertTrue(awaitItem().isSubmitting)

                val afterFailure = awaitItem()
                assertFalse(afterFailure.isSubmitting)
                assertFalse(afterFailure.isSubmitted)
                assertNotNull(afterFailure.submitError)
                assertEquals("Experiência incrível", afterFailure.title)
                assertEquals("Narrativa envolvente e desempenho sólido em todas as missões.", afterFailure.content)
                assertEquals(4, afterFailure.stars)
                assertEquals("User sensato", afterFailure.userName)
                assertEquals("sensato@pearl.gg", afterFailure.email)

                shouldFailSubmit = false
                viewModel.onSubmitReview()
                assertTrue(awaitItem().isSubmitting)

                val afterSuccess = awaitItem()
                assertFalse(afterSuccess.isSubmitting)
                assertTrue(afterSuccess.isSubmitted)
                assertEquals(2, reviewRepo.createdInputs.size)
                cancelAndIgnoreRemainingEvents()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }
}
