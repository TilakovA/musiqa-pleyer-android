package com.anvarbek.musiqapleyer.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.anvarbek.musiqapleyer.ui.screens.HomeScreen
import com.anvarbek.musiqapleyer.ui.screens.NowPlayingScreen
import com.anvarbek.musiqapleyer.ui.screens.PlaylistDetailScreen
import com.anvarbek.musiqapleyer.ui.screens.PlaylistsScreen
import com.anvarbek.musiqapleyer.ui.screens.ProfileScreen
import com.anvarbek.musiqapleyer.ui.screens.SearchScreen

object Routes {
    const val HOME = "home"
    const val NOW_PLAYING = "now_playing"
    const val PLAYLISTS = "playlists"
    const val PLAYLIST_DETAIL = "playlist_detail/{playlistId}"
    const val SEARCH = "search"
    const val PROFILE = "profile"

    fun playlistDetail(id: String) = "playlist_detail/$id"
}

@Composable
fun MusiqaPleyerApp(onRequestPermissions: () -> Unit = {}) {
    val navController = rememberNavController()
    val transitionDuration = 260

    // Bildirishnoma/bloklash ekranidan "Musiqa yangramoqda" sahifasini
    // ochish so'ralgan bo'lsa — shu yerda tinglab, navigatsiya qilamiz.
    LaunchedEffect(Unit) {
        NavEvents.openNowPlaying.collect {
            navController.navigate(Routes.NOW_PLAYING) { launchSingleTop = true }
            NavEvents.consumeOpenNowPlaying()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            fadeIn(tween(transitionDuration)) + slideInHorizontally(tween(transitionDuration)) { it / 6 }
        },
        exitTransition = {
            fadeOut(tween(transitionDuration))
        },
        popEnterTransition = {
            fadeIn(tween(transitionDuration))
        },
        popExitTransition = {
            fadeOut(tween(transitionDuration)) + slideOutHorizontally(tween(transitionDuration)) { it / 6 }
        }
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenNowPlaying = { navController.navigate(Routes.NOW_PLAYING) },
                onOpenPlaylists = { navController.navigate(Routes.PLAYLISTS) },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onOpenProfile = { navController.navigate(Routes.PROFILE) },
                onRequestPermissions = onRequestPermissions
            )
        }
        composable(Routes.NOW_PLAYING) {
            NowPlayingScreen(
                onBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(Routes.PROFILE) }
            )
        }
        composable(Routes.PLAYLISTS) {
            PlaylistsScreen(
                onOpenPlaylist = { id -> navController.navigate(Routes.playlistDetail(id)) },
                onOpenHome = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) } },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onOpenProfile = { navController.navigate(Routes.PROFILE) }
            )
        }
        composable(
            Routes.PLAYLIST_DETAIL,
            arguments = listOf(navArgument("playlistId") { type = NavType.StringType })
        ) { backStackEntry ->
            val playlistId = backStackEntry.arguments?.getString("playlistId") ?: ""
            PlaylistDetailScreen(
                playlistId = playlistId,
                onBack = { navController.popBackStack() },
                onOpenNowPlaying = { navController.navigate(Routes.NOW_PLAYING) }
            )
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                onCancel = { navController.popBackStack() },
                onOpenHome = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) } },
                onOpenPlaylists = { navController.navigate(Routes.PLAYLISTS) },
                onOpenProfile = { navController.navigate(Routes.PROFILE) },
                onOpenNowPlaying = { navController.navigate(Routes.NOW_PLAYING) }
            )
        }
        composable(Routes.PROFILE) {
            ProfileScreen(
                onOpenHome = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) } },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onOpenPlaylists = { navController.navigate(Routes.PLAYLISTS) }
            )
        }
    }
}
