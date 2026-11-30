package gg.pearl.mobile

import gg.pearl.mobile.di.appModule
import gg.pearl.mobile.domain.repository.GameRepository
import gg.pearl.mobile.domain.repository.ReviewRepository
import gg.pearl.mobile.domain.repository.UserRepository
import gg.pearl.mobile.presentation.viewmodel.CreateReviewViewModel
import gg.pearl.mobile.presentation.viewmodel.GameDetailViewModel
import gg.pearl.mobile.presentation.viewmodel.MenuViewModel
import gg.pearl.mobile.presentation.viewmodel.ProfileViewModel
import gg.pearl.mobile.presentation.viewmodel.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertSame

@OptIn(ExperimentalCoroutinesApi::class)
class DiModuleTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun appModuleResolvesRepositoriesAndViewModels() {
        val koinApp = koinApplication {
            modules(appModule)
        }
        try {
            val koin = koinApp.koin

            val gameRepo1 = koin.get<GameRepository>()
            val gameRepo2 = koin.get<GameRepository>()
            assertSame(gameRepo1, gameRepo2)

            val reviewRepo1 = koin.get<ReviewRepository>()
            val reviewRepo2 = koin.get<ReviewRepository>()
            assertSame(reviewRepo1, reviewRepo2)

            val userRepo1 = koin.get<UserRepository>()
            val userRepo2 = koin.get<UserRepository>()
            assertSame(userRepo1, userRepo2)

            val menuViewModel = koin.get<MenuViewModel>()
            val searchViewModel = koin.get<SearchViewModel>()
            val gameDetailViewModel = koin.get<GameDetailViewModel> { parametersOf("gta-vi") }
            val profileViewModel = koin.get<ProfileViewModel> { parametersOf("user-sensato") }
            val createReviewViewModel = koin.get<CreateReviewViewModel> { parametersOf("gta-vi") }

            assertNotNull(menuViewModel)
            assertNotNull(searchViewModel)
            assertNotNull(gameDetailViewModel)
            assertNotNull(profileViewModel)
            assertNotNull(createReviewViewModel)
        } finally {
            koinApp.close()
        }
    }
}
