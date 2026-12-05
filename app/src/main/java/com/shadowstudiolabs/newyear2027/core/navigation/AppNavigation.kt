package com.shadowstudiolabs.newyear2027.core.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shadowstudiolabs.newyear2027.AppContainer
import com.shadowstudiolabs.newyear2027.ui.about.AboutScreen
import com.shadowstudiolabs.newyear2027.ui.components.AppBottomBar
import com.shadowstudiolabs.newyear2027.ui.components.AppTab
import com.shadowstudiolabs.newyear2027.ui.games.GamesScreen
import com.shadowstudiolabs.newyear2027.ui.games.BalloonPopScreen
import com.shadowstudiolabs.newyear2027.ui.games.JumbledWordScreen
import com.shadowstudiolabs.newyear2027.ui.games.SantaRunScreen
import com.shadowstudiolabs.newyear2027.ui.home.HomeScreen
import com.shadowstudiolabs.newyear2027.ui.intro.IntroScreen
import com.shadowstudiolabs.newyear2027.ui.postcard.PostcardScreen
import com.shadowstudiolabs.newyear2027.ui.settings.SettingsScreen
import com.shadowstudiolabs.newyear2027.ui.settings.ThemeSelectionScreen
import com.shadowstudiolabs.newyear2027.ui.wallpapers.WallpaperScreen

object Routes {
    const val INTRO = "intro"
    const val HOME = "home"
    const val GAMES = "games"
    const val BALLOON_POP = "balloon_pop"
    const val JUMBLED_WORD = "jumbled_word"
    const val SANTA_RUN = "santa_run"
    const val SETTINGS = "settings"
    const val THEMES = "themes"
    const val WALLPAPERS = "wallpapers"
    const val ABOUT = "about"
    const val POSTCARD = "postcard/{postcardId}"

    fun postcard(cardId: String): String = "postcard/$cardId"
}

@Composable
fun AppNavigation(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val selectedTab = when (currentRoute) {
        Routes.SETTINGS -> AppTab.SETTINGS
        Routes.WALLPAPERS -> AppTab.WALLPAPERS
        Routes.GAMES -> AppTab.GAMES
        else -> AppTab.HOME
    }
    val showBottomBar = currentRoute == Routes.HOME || currentRoute == Routes.GAMES ||
        currentRoute == Routes.WALLPAPERS || currentRoute == Routes.SETTINGS

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.INTRO,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 12 }
            },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = {
                fadeIn(tween(220)) + slideInHorizontally(tween(260)) { -it / 12 }
            },
            popExitTransition = { fadeOut(tween(160)) }
        ) {
            composable(Routes.INTRO) {
                IntroScreen(
                    onFinished = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.INTRO) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    container = container,
                    onOpenPostcard = { cardId ->
                        navController.navigate(Routes.postcard(cardId))
                    }
                )
            }

            composable(Routes.GAMES) {
                GamesScreen(
                    onPlayBalloonPop = { navController.navigate(Routes.BALLOON_POP) },
                    onPlayJumbledWord = { navController.navigate(Routes.JUMBLED_WORD) },
                    onPlaySantaRun = { navController.navigate(Routes.SANTA_RUN) }
                )
            }

            composable(Routes.BALLOON_POP) {
                BalloonPopScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.JUMBLED_WORD) {
                JumbledWordScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SANTA_RUN) {
                SantaRunScreen(
                    container = container,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    container = container,
                    onOpenThemes = { navController.navigate(Routes.THEMES) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) }
                )
            }

            composable(Routes.THEMES) {
                ThemeSelectionScreen(
                    container = container,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.WALLPAPERS) {
                WallpaperScreen(container = container)
            }

            composable(
                route = Routes.POSTCARD,
                arguments = listOf(
                    navArgument("postcardId") { type = NavType.StringType }
                )
            ) {
                PostcardScreen(
                    container = container,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }

        if (showBottomBar) {
            AppBottomBar(
                selected = selectedTab,
                onSelect = { tab ->
                    val route = when (tab) {
                        AppTab.HOME -> Routes.HOME
                        AppTab.GAMES -> Routes.GAMES
                        AppTab.WALLPAPERS -> Routes.WALLPAPERS
                        AppTab.SETTINGS -> Routes.SETTINGS
                    }
                    if (currentRoute != route) {
                        navController.navigate(route) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
