package com.upwatch.app.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.dashboard.DashboardScreen
import com.upwatch.app.ui.monitor.AddEditMonitorScreen
import com.upwatch.app.ui.monitor.MonitorDetailScreen
import com.upwatch.app.ui.settings.SettingsScreen
import com.upwatch.app.ui.stats.StatsScreen
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme

private const val MONITOR_ID_ARG = "monitorId"
private const val SCREEN_TRANSITION_MS = 220

/** Route form monitor; id -1 berarti tambah baru, id lain berarti ubah. */
internal const val MONITOR_FORM_ROUTE = "monitor/{$MONITOR_ID_ARG}"

internal fun monitorFormRoute(monitorId: Long = -1L): String = "monitor/$monitorId"

/** Route Detail monitor; dipisah dari route form supaya keduanya nggak bentrok. */
internal const val MONITOR_DETAIL_ROUTE = "detail/{$MONITOR_ID_ARG}"

internal fun monitorDetailRoute(monitorId: Long): String = "detail/$monitorId"

/**
 * Rangka utama app: Scaffold + bottom bar 3 tab + NavHost.
 * Form Tambah/Ubah dan Detail tampil di atas tab tanpa bottom bar (Fase 6-7).
 * [openMonitorId] diisi dari intent notifikasi; setelah dibuka, pemanggil mereset ke null.
 */
@Composable
fun UpWatchNavApp(
    modifier: Modifier = Modifier,
    openMonitorId: Long? = null,
    onMonitorOpened: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isFormRoute = currentRoute == MONITOR_FORM_ROUTE
    val isDetailRoute = currentRoute == MONITOR_DETAIL_ROUTE
    // Fade singkat ≤300 ms (PRD §10.5); mati total saat animasi sistem dimatikan.
    val animationsEnabled = rememberAnimationsEnabled()
    val enterTransition = if (animationsEnabled) {
        fadeIn(tween(SCREEN_TRANSITION_MS))
    } else {
        EnterTransition.None
    }
    val exitTransition = if (animationsEnabled) {
        fadeOut(tween(SCREEN_TRANSITION_MS))
    } else {
        ExitTransition.None
    }

    LaunchedEffect(openMonitorId) {
        val id = openMonitorId ?: return@LaunchedEffect
        navController.navigate(monitorDetailRoute(id)) { launchSingleTop = true }
        onMonitorOpened()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!isFormRoute && !isDetailRoute) {
                UpWatchBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { destination ->
                        // Pola standar tab: simpan state tab lain dan jangan numpuk back stack.
                        navController.navigate(destination.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.DASHBOARD.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { enterTransition },
            exitTransition = { exitTransition },
            popEnterTransition = { enterTransition },
            popExitTransition = { exitTransition },
        ) {
            composable(TopLevelDestination.DASHBOARD.route) {
                DashboardScreen(
                    onAddMonitor = { navController.navigate(monitorFormRoute()) },
                    onMonitorClick = { id -> navController.navigate(monitorDetailRoute(id)) },
                )
            }
            composable(TopLevelDestination.STATS.route) {
                StatsScreen(onAddMonitor = { navController.navigate(monitorFormRoute()) })
            }
            composable(TopLevelDestination.SETTINGS.route) { SettingsScreen() }
            composable(
                route = MONITOR_DETAIL_ROUTE,
                arguments = listOf(
                    navArgument(MONITOR_ID_ARG) { type = NavType.LongType },
                ),
            ) {
                MonitorDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(monitorFormRoute(id)) },
                    onDeleted = { navController.popBackStack() },
                )
            }
            composable(
                route = MONITOR_FORM_ROUTE,
                arguments = listOf(
                    navArgument(MONITOR_ID_ARG) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) {
                AddEditMonitorScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun UpWatchNavAppPreview() {
    UpWatchTheme { UpWatchNavApp() }
}
