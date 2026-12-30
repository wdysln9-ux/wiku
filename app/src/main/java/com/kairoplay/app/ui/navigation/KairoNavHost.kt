package com.kairoplay.app.ui.navigation

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kairoplay.app.ui.auth.AuthScreen
import com.kairoplay.app.ui.chat.ChatScreen
import com.kairoplay.app.ui.detail.DetailScreen
import com.kairoplay.app.ui.history.HistoryScreen
import com.kairoplay.app.ui.list.ListKind
import com.kairoplay.app.ui.list.ListScreen
import com.kairoplay.app.ui.main.MainScreen
import com.kairoplay.app.ui.minigame.ChessScreen
import com.kairoplay.app.ui.minigame.LudoScreen
import com.kairoplay.app.ui.minigame.MinigameScreen
import com.kairoplay.app.ui.minigame.SusunBalokScreen
import com.kairoplay.app.ui.minigame.TebakAnimeScreen
import com.kairoplay.app.ui.player.PlayerScreen
import com.kairoplay.app.ui.profile.ProfileScreen
import com.kairoplay.app.ui.premium.PremiumScreen
import com.kairoplay.app.ui.settings.SettingsScreen
import com.kairoplay.app.ui.theme.KairoColors
import com.kairoplay.app.ui.theme.LocalAnimationsEnabled
import com.kairoplay.app.ui.theme.orNone

/**
 * Rute aplikasi. Argumen dibaca ViewModel lewat SavedStateHandle dengan nama yang sama
 * ("malId", "episode", "title", "total", "url").
 */
object Routes {
    const val MAIN = "main"
    const val PROFILE = "profile"
    const val PREMIUM = "premium"
    const val SETTINGS = "settings"
    const val AUTH = "auth"
    const val HISTORY = "history"
    const val MINIGAME = "minigame"
    const val GAME_SUSUN_BALOK = "minigame/susun_balok"
    const val GAME_CATUR = "minigame/catur"
    const val GAME_LUDO = "minigame/ludo"
    const val GAME_TEBAK_ANIME = "minigame/tebak_anime"

    const val CHAT_PATTERN = "chat/{room}"
    fun chatGlobal(): String = "chat/global"


    const val LIST_PATTERN = "list/{kind}?genre={genre}"

    fun list(kind: ListKind, genre: String = ""): String = buildString {
        append("list/").append(kind.name)
        if (genre.isNotBlank()) append("?genre=").append(Uri.encode(genre))
    }

    const val DETAIL_PATTERN = "detail/{malId}"
    fun detail(malId: Int): String = "detail/$malId"

    const val PLAYER_PATTERN =
        "player/{malId}/{episode}?title={title}&total={total}&url={url}"

    fun player(
        malId: Int,
        episode: Int,
        title: String,
        total: Int,
        manualUrl: String = "",
    ): String = buildString {
        append("player/").append(malId).append('/').append(episode)
        append("?title=").append(Uri.encode(title))
        append("&total=").append(total)
        if (manualUrl.isNotBlank()) append("&url=").append(Uri.encode(manualUrl.trim()))
    }
}

private const val TransitionMs = 320
private val Ease = FastOutSlowInEasing

private fun pushEnter(): EnterTransition =
    fadeIn(tween(TransitionMs, easing = Ease)) +
        slideInHorizontally(tween<IntOffset>(TransitionMs, easing = Ease)) { fullWidth -> fullWidth / 10 }

private fun pushExit(): ExitTransition =
    fadeOut(tween(TransitionMs / 2, easing = Ease)) +
        slideOutHorizontally(tween<IntOffset>(TransitionMs / 2, easing = Ease)) { fullWidth -> -fullWidth / 14 }

private fun popEnter(): EnterTransition =
    fadeIn(tween(TransitionMs, easing = Ease)) +
        slideInHorizontally(tween<IntOffset>(TransitionMs, easing = Ease)) { fullWidth -> -fullWidth / 14 }

private fun popExit(): ExitTransition =
    fadeOut(tween(TransitionMs / 2, easing = Ease)) +
        slideOutHorizontally(tween<IntOffset>(TransitionMs / 2, easing = Ease)) { fullWidth -> fullWidth / 10 }

@Composable
fun KairoNavHost(
    navController: NavHostController = rememberNavController(),
    openMalId: Int? = null,
    onOpenHandled: () -> Unit = {},
) {
    val animations = LocalAnimationsEnabled.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(KairoColors.BgTop, KairoColors.BgBottom))),
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.MAIN,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { pushEnter().orNone(animations) },
            exitTransition = { pushExit().orNone(animations) },
            popEnterTransition = { popEnter().orNone(animations) },
            popExitTransition = { popExit().orNone(animations) },
        ) {
            composable(Routes.MAIN) {
                MainScreen(
                    onOpenAnime = { malId ->
                        navController.navigate(Routes.detail(malId)) { launchSingleTop = true }
                    },
                    onPlayEpisode = { malId, title, episode, total ->
                        navController.navigate(Routes.player(malId, episode, title, total)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenProfile = {
                        navController.navigate(Routes.PROFILE) { launchSingleTop = true }
                    },
                    onOpenSettings = {
                        navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                    },
                    onOpenList = { kind, genre ->
                        navController.navigate(Routes.list(kind, genre)) { launchSingleTop = true }
                    },
                    onOpenAuth = {
                        navController.navigate(Routes.AUTH) { launchSingleTop = true }
                    },
                    onOpenChat = {
                        navController.navigate(Routes.chatGlobal()) { launchSingleTop = true }
                    },
                    onOpenHistory = {
                        navController.navigate(Routes.HISTORY) { launchSingleTop = true }
                    },
                    onOpenPremium = {
                        navController.navigate(Routes.PREMIUM) { launchSingleTop = true }
                    },
                )
            }

            composable(Routes.PREMIUM) {
                PremiumScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.AUTH) { launchSingleTop = true } },
                )
            }

            composable(Routes.HISTORY) {
                HistoryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAnime = { malId ->
                        navController.navigate(Routes.detail(malId)) { launchSingleTop = true }
                    },
                    onPlayEpisode = { malId, title, episode, total ->
                        navController.navigate(Routes.player(malId, episode, title, total)) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(
                route = Routes.LIST_PATTERN,
                arguments = listOf(
                    navArgument("kind") { type = NavType.StringType },
                    navArgument("genre") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) {
                ListScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAnime = { malId ->
                        navController.navigate(Routes.detail(malId)) { launchSingleTop = true }
                    },
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAuth = { navController.navigate(Routes.AUTH) { launchSingleTop = true } },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                )
            }

            composable(Routes.MINIGAME) {
                MinigameScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSusunBalok = { navController.navigate(Routes.GAME_SUSUN_BALOK) { launchSingleTop = true } },
                    onOpenCatur = { navController.navigate(Routes.GAME_CATUR) { launchSingleTop = true } },
                    onOpenLudo = { navController.navigate(Routes.GAME_LUDO) { launchSingleTop = true } },
                    onOpenTebakAnime = { navController.navigate(Routes.GAME_TEBAK_ANIME) { launchSingleTop = true } },
                )
            }

            // Semua game kasual Minigame sudah punya layar sendiri.
            composable(Routes.GAME_SUSUN_BALOK) {
                SusunBalokScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.GAME_CATUR) {
                ChessScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.GAME_LUDO) {
                LudoScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.GAME_TEBAK_ANIME) {
                TebakAnimeScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.AUTH) {
                AuthScreen(
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                )
            }

            composable(
                route = Routes.CHAT_PATTERN,
                arguments = listOf(navArgument("room") { type = NavType.StringType }),
            ) {
                ChatScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { navController.navigate(Routes.AUTH) { launchSingleTop = true } },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                )
            }

            composable(
                route = Routes.DETAIL_PATTERN,
                arguments = listOf(navArgument("malId") { type = NavType.IntType }),
            ) {
                DetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAnime = { relatedMalId -> navController.navigate(Routes.detail(relatedMalId)) { launchSingleTop = true } },
                    onPlay = { malId, title, episode, total, manualUrl ->
                        navController.navigate(Routes.player(malId, episode, title, total, manualUrl)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenAuth = { navController.navigate(Routes.AUTH) { launchSingleTop = true } },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                )
            }

            composable(
                route = Routes.PLAYER_PATTERN,
                arguments = listOf(
                    navArgument("malId") { type = NavType.IntType },
                    navArgument("episode") { type = NavType.IntType },
                    navArgument("title") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("total") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                    navArgument("url") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
                enterTransition = { fadeIn(tween(TransitionMs, easing = Ease)) },
                exitTransition = { fadeOut(tween(TransitionMs / 2, easing = Ease)) },
                popEnterTransition = { fadeIn(tween(TransitionMs, easing = Ease)) },
                popExitTransition = { fadeOut(tween(TransitionMs / 2, easing = Ease)) },
            ) {
                PlayerScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSettings = {
                        navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                    },
                    onOpenAuth = {
                        navController.navigate(Routes.AUTH) { launchSingleTop = true }
                    },
                )
            }
        }
    }

    // Notifikasi episode baru diketuk -> buka halaman detail anime tersebut.
    LaunchedEffect(openMalId) {
        if (openMalId != null) {
            navController.navigate(Routes.detail(openMalId)) { launchSingleTop = true }
            onOpenHandled()
        }
    }
}
