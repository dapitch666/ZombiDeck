package org.anne.zombideck

import android.app.Activity
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.serialization.Serializable
import org.anne.zombideck.settings.SettingsScreen
import org.anne.zombideck.ui.DrawScreen
import org.anne.zombideck.ui.WelcomeScreen

@Serializable object Welcome
@Serializable object Draw
@Serializable object Settings

@Composable
fun ZombiDeckApp(
    playAbominationSound: () -> Unit,
    playShooterSound: () -> Unit,
    navController: NavHostController = rememberNavController()
) {
    ZombiDeckNavHost(
        playAbominationSound = playAbominationSound,
        playShooterSound = playShooterSound,
        navController = navController)
    StatusBarIcons(navController)
}

/** Picks status bar icons that stay readable on top of the current screen. */
@Composable
private fun StatusBarIcons(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val isSettings = backStackEntry?.destination?.hasRoute<Settings>() == true
    // Welcome and Draw have light backgrounds in both themes, only Settings follows the theme.
    val useDarkIcons = !isSettings || !isSystemInDarkTheme()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = useDarkIcons
        }
    }
}

@Composable
fun ZombiDeckNavHost(
    playAbominationSound: () -> Unit,
    playShooterSound: () -> Unit,
    navController: NavHostController,
) {
    NavHost(
        navController = navController,
        startDestination = Welcome
    ) {
        composable<Welcome>(
            exitTransition = {
                fadeOut(
                    animationSpec = tween(700, delayMillis = 700)
                )
            },
            popEnterTransition = { EnterTransition.None }
            ) {
            WelcomeScreen(
                navigateToDraw = { navController.navigate(Draw) },
                navigateToSettings = { navController.navigate(Settings) },
            )
        }
        composable<Draw> {
            DrawScreen(
                playAbominationSound = playAbominationSound,
                playShooterSound = playShooterSound,
                navigateUp = { navController.popBackStack() },
            )
        }
        composable<Settings>(
            enterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(700, delayMillis = 100)
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(700, delayMillis = 100)
                )
            }
        ) {
            SettingsScreen(
                navigateUp = { navController.popBackStack() }
            )
        }
    }
}
