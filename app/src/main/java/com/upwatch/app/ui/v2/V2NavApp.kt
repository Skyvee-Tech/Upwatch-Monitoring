package com.upwatch.app.ui.v2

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.kit.AppBackground
import com.upwatch.app.ui.v2.kit.GlassPill
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.LocalReduceEffects
import com.upwatch.app.ui.v2.kit.glassBackdropSource
import com.upwatch.app.ui.v2.kit.rememberGlassBackdropState
import com.upwatch.app.ui.v2.screens.V2AddEditMonitorScreen
import com.upwatch.app.ui.v2.screens.V2AttackLogScreen
import com.upwatch.app.ui.v2.screens.V2ChannelsScreen
import com.upwatch.app.ui.v2.screens.V2DnsScreen
import com.upwatch.app.ui.v2.screens.V2GlobalScreen
import com.upwatch.app.ui.v2.screens.V2GroupDetailScreen
import com.upwatch.app.ui.v2.screens.V2GroupsScreen
import com.upwatch.app.ui.v2.screens.V2HomeScreen
import com.upwatch.app.ui.v2.screens.V2MonitorDetailScreen
import com.upwatch.app.ui.v2.screens.V2NotificationsScreen
import com.upwatch.app.ui.v2.screens.V2SecurityIntegrationScreen
import com.upwatch.app.ui.v2.screens.V2SecurityServerScreen
import com.upwatch.app.ui.v2.screens.V2SettingsScreen
import com.upwatch.app.ui.v2.screens.V2SplashScreen
import com.upwatch.app.ui.v2.screens.V2StatsScreen
import com.upwatch.app.ui.v2.screens.V2ThemeScreen
import com.upwatch.app.ui.v2.screens.V2TracerouteScreen
import com.upwatch.app.ui.v2.screens.V2TrafficAnalysisScreen
import kotlinx.coroutines.launch

private const val ROUTE_SPLASH = "splash"
private const val ROUTE_TABS = "tabs"
private const val ROUTE_NOTIFICATIONS = "notifications"
private const val ROUTE_THEME = "theme"
private const val ROUTE_CHANNELS = "channels"
private const val ROUTE_GLOBAL = "global?target={target}"
private const val ROUTE_DNS = "dns?host={host}"
private const val ROUTE_TRACEROUTE = "traceroute?host={host}"
private const val ROUTE_SECURITY_INTEGRATION = "integrasi_keamanan"
private const val ROUTE_SECURITY_SERVER = "keamanan_server?host={host}"
private const val ROUTE_TRAFFIC_ANALYSIS = "analisis_trafik?host={host}"
private const val ROUTE_ATTACK_LOG = "log_serangan?host={host}"
private const val ROUTE_GROUP = "group/{groupId}"
private const val ROUTE_DETAIL = "detail/{monitorId}"
private const val ROUTE_MONITOR_ADD = "monitor_add?groupId={groupId}&target={target}&kind={kind}"
private const val ROUTE_MONITOR_EDIT = "monitor_edit/{monitorId}?groupId={groupId}&target={target}&kind={kind}"

private data class TabSpec(val label: String, val icon: ImageVector)

private val Tabs = listOf(
    TabSpec("Home", Ic.Home),
    TabSpec("Grup", Ic.Folder),
    TabSpec("Statistik", Ic.BarChart),
    TabSpec("Pengaturan", Ic.Settings),
)

/** Navigasi utama v2: 4 tab dalam pager horizontal + pill kaca melayang, plus rute detail & alat. */
@Composable
fun V2NavApp(
    openMonitorId: Long?,
    onMonitorOpened: () -> Unit,
    backgroundId: String = "plain",
    reduceEffects: Boolean = false,
) {
    val nav = rememberNavController()
    val rootViewModel: V2RootViewModel = hiltViewModel()
    val unreadCount by rootViewModel.unreadCount.collectAsStateWithLifecycle()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(openMonitorId) {
        if (openMonitorId != null) {
            nav.navigate("detail/$openMonitorId")
            onMonitorOpened()
        }
    }

    CompositionLocalProvider(LocalReduceEffects provides reduceEffects) {
        Box(Modifier.fillMaxSize()) {
            AppBackground(backgroundId = backgroundId)
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()) {
                    NavHost(
                        navController = nav,
                        startDestination = ROUTE_SPLASH,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                            if (reduceEffects) EnterTransition.None
                            else fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 12 }
                        },
                        exitTransition = {
                            if (reduceEffects) ExitTransition.None else fadeOut(tween(160))
                        },
                        popEnterTransition = {
                            if (reduceEffects) EnterTransition.None
                            else fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 12 }
                        },
                        popExitTransition = {
                            if (reduceEffects) ExitTransition.None
                            else fadeOut(tween(180)) +
                                slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 12 }
                        },
                    ) {
                        composable(ROUTE_SPLASH) {
                            V2SplashScreen(onFinished = {
                                nav.navigate(ROUTE_TABS) {
                                    popUpTo(ROUTE_SPLASH) { inclusive = true }
                                    launchSingleTop = true
                                }
                            })
                        }
                        composable(ROUTE_TABS) {
                            TabsHost(
                                nav = nav,
                                unreadCount = unreadCount,
                                backgroundId = backgroundId,
                                reduceEffects = reduceEffects,
                            )
                        }
                        composable(ROUTE_NOTIFICATIONS) {
                            V2NotificationsScreen(
                                onBack = { nav.popBackStack() },
                                onMonitorClick = { nav.navigate("detail/$it") },
                                onChannels = { nav.navigate(ROUTE_CHANNELS) },
                                onGlobalCheck = { nav.navigate(ROUTE_GLOBAL) },
                            )
                        }
                        composable(
                            route = ROUTE_GROUP,
                            arguments = listOf(navArgument("groupId") { type = NavType.LongType }),
                        ) {
                            V2GroupDetailScreen(
                                onBack = { nav.popBackStack() },
                                onAddMonitor = { groupId -> nav.navigate("monitor_add?groupId=$groupId") },
                                onMonitorClick = { nav.navigate("detail/$it") },
                            )
                        }
                        composable(
                            route = ROUTE_DETAIL,
                            arguments = listOf(navArgument("monitorId") { type = NavType.LongType }),
                        ) { entry ->
                            val monitorId = entry.arguments?.getLong("monitorId") ?: return@composable
                            V2MonitorDetailScreen(
                                onBack = { nav.popBackStack() },
                                onEdit = { nav.navigate("monitor_edit/$it") },
                                onOpenDns = { host -> nav.navigate("dns?host=${Uri.encode(host)}") },
                                onOpenTraceroute = { host -> nav.navigate("traceroute?host=${Uri.encode(host)}") },
                                onOpenGlobal = { target -> nav.navigate("global?target=${Uri.encode(target)}") },
                                onOpenSecurity = { host -> nav.navigate("keamanan_server?host=${Uri.encode(host)}") },
                                onOpenTraffic = { host -> nav.navigate("analisis_trafik?host=${Uri.encode(host)}") },
                            )
                        }
                        composable(
                            route = ROUTE_MONITOR_ADD,
                            arguments = listOf(
                                navArgument("groupId") { type = NavType.LongType; defaultValue = -1L },
                                navArgument("target") { type = NavType.StringType; defaultValue = "" },
                                navArgument("kind") { type = NavType.StringType; defaultValue = "" },
                            ),
                        ) {
                            V2AddEditMonitorScreen(
                                onBack = { nav.popBackStack() },
                                onSaved = { nav.popBackStack() },
                            )
                        }
                        composable(
                            route = ROUTE_MONITOR_EDIT,
                            arguments = listOf(
                                navArgument("monitorId") { type = NavType.LongType },
                                navArgument("groupId") { type = NavType.LongType; defaultValue = -1L },
                                navArgument("target") { type = NavType.StringType; defaultValue = "" },
                                navArgument("kind") { type = NavType.StringType; defaultValue = "" },
                            ),
                        ) {
                            V2AddEditMonitorScreen(
                                onBack = { nav.popBackStack() },
                                onSaved = { nav.popBackStack() },
                            )
                        }
                        composable(ROUTE_THEME) {
                            V2ThemeScreen(onBack = { nav.popBackStack() })
                        }
                        composable(ROUTE_CHANNELS) {
                            V2ChannelsScreen(onBack = { nav.popBackStack() })
                        }
                        composable(
                            route = ROUTE_DNS,
                            arguments = listOf(navArgument("host") { type = NavType.StringType; defaultValue = "" }),
                        ) {
                            V2DnsScreen(onBack = { nav.popBackStack() })
                        }
                        composable(
                            route = ROUTE_TRACEROUTE,
                            arguments = listOf(navArgument("host") { type = NavType.StringType; defaultValue = "" }),
                        ) {
                            V2TracerouteScreen(onBack = { nav.popBackStack() })
                        }
                        composable(
                            route = ROUTE_GLOBAL,
                            arguments = listOf(navArgument("target") { type = NavType.StringType; defaultValue = "" }),
                        ) {
                            V2GlobalScreen(
                                onBack = { nav.popBackStack() },
                                onMonitorAdd = { url -> nav.navigate("monitor_add?target=${Uri.encode(url)}") },
                            )
                        }
                        composable(ROUTE_SECURITY_INTEGRATION) {
                            V2SecurityIntegrationScreen(onBack = { nav.popBackStack() })
                        }
                        composable(
                            route = ROUTE_SECURITY_SERVER,
                            arguments = listOf(navArgument("host") { type = NavType.StringType; defaultValue = "" }),
                        ) { entry ->
                            val host = entry.arguments?.getString("host").orEmpty()
                            V2SecurityServerScreen(
                                host = host,
                                onBack = { nav.popBackStack() },
                                onOpenIntegration = { nav.navigate(ROUTE_SECURITY_INTEGRATION) },
                                onOpenTraffic = { nav.navigate("analisis_trafik?host=${Uri.encode(host)}") },
                                onOpenLogs = { nav.navigate("log_serangan?host=${Uri.encode(host)}") },
                            )
                        }
                        composable(
                            route = ROUTE_TRAFFIC_ANALYSIS,
                            arguments = listOf(navArgument("host") { type = NavType.StringType; defaultValue = "" }),
                        ) { entry ->
                            val host = entry.arguments?.getString("host").orEmpty()
                            V2TrafficAnalysisScreen(
                                host = host,
                                onBack = { nav.popBackStack() },
                                onOpenSecurity = { nav.navigate("keamanan_server?host=${Uri.encode(host)}") },
                                onOpenLogs = { nav.navigate("log_serangan?host=${Uri.encode(host)}") },
                            )
                        }
                        composable(
                            route = ROUTE_ATTACK_LOG,
                            arguments = listOf(navArgument("host") { type = NavType.StringType; defaultValue = "" }),
                        ) { entry ->
                            val host = entry.arguments?.getString("host").orEmpty()
                            V2AttackLogScreen(
                                host = host,
                                onBack = { nav.popBackStack() },
                                onOpenIntegration = { nav.navigate(ROUTE_SECURITY_INTEGRATION) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabsHost(
    nav: NavHostController,
    unreadCount: Int,
    backgroundId: String,
    reduceEffects: Boolean,
) {
    val c = MaterialTheme.upWatchColors
    val backdrop = rememberGlassBackdropState()
    val pagerState = rememberPagerState(pageCount = { Tabs.size })
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().glassBackdropSource(backdrop)) {
            AppBackground(backgroundId = backgroundId)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { it },
            ) { page ->
                when (page) {
                    0 -> V2HomeScreen(
                        unreadCount = unreadCount,
                        onAdd = { nav.navigate("monitor_add") },
                        onNotifications = { nav.navigate(ROUTE_NOTIFICATIONS) },
                        onMonitorClick = { nav.navigate("detail/$it") },
                        onOpenGlobal = { nav.navigate(ROUTE_GLOBAL) },
                    )
                    1 -> V2GroupsScreen(
                        unreadCount = unreadCount,
                        onAddMonitor = { nav.navigate("monitor_add") },
                        onNotifications = { nav.navigate(ROUTE_NOTIFICATIONS) },
                        onGroupClick = { nav.navigate("group/$it") },
                    )
                    2 -> V2StatsScreen(
                        unreadCount = unreadCount,
                        onAdd = { nav.navigate("monitor_add") },
                        onNotifications = { nav.navigate(ROUTE_NOTIFICATIONS) },
                    )
                    else -> V2SettingsScreen(
                        unreadCount = unreadCount,
                        onAdd = { nav.navigate("monitor_add") },
                        onNotifications = { nav.navigate(ROUTE_NOTIFICATIONS) },
                        onTheme = { nav.navigate(ROUTE_THEME) },
                        onChannels = { nav.navigate(ROUTE_CHANNELS) },
                        onSecurity = { nav.navigate(ROUTE_SECURITY_INTEGRATION) },
                    )
                }
            }
        }
        GlassPill(
            backdrop = backdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .fillMaxWidth()
                .height(64.dp),
            contentPadding = 6.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tabs.forEachIndexed { index, tab ->
                    val selected = pagerState.currentPage == index
                    val tint = if (selected) c.primary else c.onSurfaceMuted
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) c.primary.copy(alpha = if (c.dark) 0.20f else 0.12f)
                                else Color.Transparent,
                            )
                            .clickable(role = Role.Tab) {
                                scope.launch {
                                    if (reduceEffects) {
                                        pagerState.scrollToPage(index)
                                    } else {
                                        pagerState.animateScrollToPage(index)
                                    }
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(tab.label, style = AppText.labelSm, color = tint)
                    }
                }
            }
        }
    }
}
