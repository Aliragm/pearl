package gg.pearl.mobile.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import gg.pearl.mobile.presentation.screens.CreateReviewScreen
import gg.pearl.mobile.presentation.screens.GameDetailScreen
import gg.pearl.mobile.presentation.screens.MenuScreen
import gg.pearl.mobile.presentation.screens.ProfileScreen
import gg.pearl.mobile.presentation.screens.SearchScreen
import gg.pearl.mobile.presentation.viewmodel.CreateReviewViewModel
import gg.pearl.mobile.presentation.viewmodel.GameDetailViewModel
import gg.pearl.mobile.presentation.viewmodel.MenuViewModel
import gg.pearl.mobile.presentation.viewmodel.ProfileViewModel
import gg.pearl.mobile.presentation.viewmodel.SearchViewModel
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val KEY_REFRESH_REVIEWS = "refresh_reviews"

@Serializable
data object MenuRoute

@Serializable
data object SearchRoute

@Serializable
data class ProfileRoute(val userId: String = "user-sensato")

@Serializable
data class GameDetailRoute(val gameId: String)

@Serializable
data class CreateReviewRoute(val gameId: String)

enum class TopLevelDestination(
    val route: Any,
    val label: String,
    val icon: ImageVector,
    val contentDescription: String
) {
    MENU(MenuRoute, "Menu", Icons.Filled.Home, "Menu principal"),
    SEARCH(SearchRoute, "Pesquisa", Icons.Filled.Search, "Pesquisar jogos"),
    PROFILE(ProfileRoute("user-sensato"), "Perfil", Icons.Filled.Person, "Meu perfil")
}

fun NavDestination?.isTopLevelDestinationInHierarchy(destination: TopLevelDestination): Boolean {
    if (this == null) return false
    return hierarchy.any { navDest ->
        when (destination) {
            TopLevelDestination.MENU -> navDest.hasRoute<MenuRoute>()
            TopLevelDestination.SEARCH -> navDest.hasRoute<SearchRoute>()
            TopLevelDestination.PROFILE -> navDest.hasRoute<ProfileRoute>()
        }
    }
}

fun NavHostController.navigateToTab(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    isExpandedWidth: Boolean = false,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = MenuRoute,
        modifier = modifier
    ) {
        composable<MenuRoute> { backStackEntry ->
            val viewModel = koinViewModel<MenuViewModel>()
            val shouldRefresh by backStackEntry.savedStateHandle
                .getStateFlow(KEY_REFRESH_REVIEWS, false)
                .collectAsStateWithLifecycle()

            LaunchedEffect(shouldRefresh) {
                if (shouldRefresh) {
                    viewModel.load()
                    backStackEntry.savedStateHandle[KEY_REFRESH_REVIEWS] = false
                }
            }

            MenuScreen(
                viewModel = viewModel,
                isExpandedWidth = isExpandedWidth,
                onNavigateToProfile = { userId ->
                    navController.navigate(ProfileRoute(userId = userId))
                },
                onGameClick = { gameId ->
                    navController.navigate(GameDetailRoute(gameId = gameId))
                },
                onWriteReviewClick = { gameId ->
                    navController.navigate(CreateReviewRoute(gameId = gameId))
                }
            )
        }

        composable<SearchRoute> {
            val viewModel = koinViewModel<SearchViewModel>()

            SearchScreen(
                viewModel = viewModel,
                isExpandedWidth = isExpandedWidth,
                onGameClick = { gameId ->
                    navController.navigate(GameDetailRoute(gameId = gameId))
                },
                onWriteReviewClick = { gameId ->
                    navController.navigate(CreateReviewRoute(gameId = gameId))
                }
            )
        }

        composable<ProfileRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ProfileRoute>()
            val viewModel = koinViewModel<ProfileViewModel>(
                key = route.userId,
                parameters = { parametersOf(route.userId) }
            )
            val shouldRefresh by backStackEntry.savedStateHandle
                .getStateFlow(KEY_REFRESH_REVIEWS, false)
                .collectAsStateWithLifecycle()

            LaunchedEffect(shouldRefresh) {
                if (shouldRefresh) {
                    viewModel.load()
                    backStackEntry.savedStateHandle[KEY_REFRESH_REVIEWS] = false
                }
            }

            val canPop = navController.previousBackStackEntry != null

            ProfileScreen(
                viewModel = viewModel,
                isExpandedWidth = isExpandedWidth,
                onBackClick = if (canPop) {
                    { navController.popBackStack() }
                } else {
                    { navController.navigateToTab(TopLevelDestination.MENU) }
                },
                onGameClick = { gameId ->
                    navController.navigate(GameDetailRoute(gameId = gameId))
                }
            )
        }

        composable<GameDetailRoute>(
            deepLinks = listOf(
                navDeepLink<GameDetailRoute>(basePath = "pearl://game"),
                navDeepLink<GameDetailRoute>(basePath = "https://pearl.gg/game")
            )
        ) { backStackEntry ->
            val route = backStackEntry.toRoute<GameDetailRoute>()
            val viewModel = koinViewModel<GameDetailViewModel>(
                key = route.gameId,
                parameters = { parametersOf(route.gameId) }
            )
            val shouldRefresh by backStackEntry.savedStateHandle
                .getStateFlow(KEY_REFRESH_REVIEWS, false)
                .collectAsStateWithLifecycle()

            LaunchedEffect(shouldRefresh) {
                if (shouldRefresh) {
                    viewModel.load()
                    backStackEntry.savedStateHandle[KEY_REFRESH_REVIEWS] = false
                }
            }

            GameDetailScreen(
                viewModel = viewModel,
                isExpandedWidth = isExpandedWidth,
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navController.navigate(MenuRoute)
                    }
                },
                onWriteReviewClick = { gameId ->
                    navController.navigate(CreateReviewRoute(gameId = gameId))
                },
                onUserClick = { userId ->
                    navController.navigate(ProfileRoute(userId = userId))
                }
            )
        }

        composable<CreateReviewRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<CreateReviewRoute>()
            val viewModel = koinViewModel<CreateReviewViewModel>(
                key = route.gameId,
                parameters = { parametersOf(route.gameId) }
            )

            CreateReviewScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onReviewSubmitted = {
                    navController.previousBackStackEntry?.savedStateHandle?.set(KEY_REFRESH_REVIEWS, true)
                    runCatching {
                        navController.getBackStackEntry<MenuRoute>().savedStateHandle[KEY_REFRESH_REVIEWS] = true
                    }
                    runCatching {
                        navController.getBackStackEntry<ProfileRoute>().savedStateHandle[KEY_REFRESH_REVIEWS] = true
                    }
                    navController.popBackStack()
                }
            )
        }
    }
}
