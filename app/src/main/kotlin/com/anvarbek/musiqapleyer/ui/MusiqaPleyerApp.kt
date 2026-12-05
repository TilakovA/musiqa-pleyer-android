package com.anvarbek.musiqapleyer.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.anvarbek.musiqapleyer.ui.screens.HomeScreen
import com.anvarbek.musiqapleyer.ui.screens.NowPlayingScreen
import com.anvarbek.musiqapleyer.ui.screens.PlaylistsScreen
import com.anvarbek.musiqapleyer.ui.screens.SearchScreen

object Routes {
    const val HOME = "home"
    const val NOW_PLAYING = "now_playing"
    const val PLAYLISTS = "playlists"
    const val SEARCH = "search"
}

@Composable
fun MusiqaPleyerApp(onRequestPermissions: () -> Unit = {}) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenNowPlaying = { navController.navigate(Routes.NOW_PLAYING) },
                onOpenPlaylists = { navController.navigate(Routes.PLAYLISTS) },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onRequestPermissions = onRequestPermissions
            )
        }
        composable(Routes.NOW_PLAYING) {
            NowPlayingScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.PLAYLISTS) {
            PlaylistsScreen(
                onOpenNowPlaying = { navController.navigate(Routes.NOW_PLAYING) },
                onOpenHome = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) } },
                onOpenSearch = { navController.navigate(Routes.SEARCH) }
            )
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                onCancel = { navController.popBackStack() },
                onOpenHome = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) } },
                onOpenPlaylists = { navController.navigate(Routes.PLAYLISTS) }
            )
        }
    }
}
