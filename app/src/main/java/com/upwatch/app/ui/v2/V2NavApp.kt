package com.upwatch.app.ui.v2

import android.net.Uri
import android.os.Build
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.upwatch.app.domain.model.AppBackgroundOption
import com.upwatch.app.domain.model.SettingsOptions
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.kit.AppBackground
import com.upwatch.app.ui.v2.kit.DockEdgePadding
import com.upwatch.app.ui.v2.kit.DockHeight
import com.upwatch.app.ui.v2.kit.GlassLevel
import com.upwatch.app.ui.v2.kit.GlassSurface
import com.upwatch.app.ui.v2.kit.HazeBackgroundSourceKey
import com.upwatch.app.ui.v2.kit.HazeContentSourceKey
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.LocalGlassBlurStyle
import com.upwatch.app.ui.v2.kit.LocalGlassEffectsEnabled
import com.upwatch.app.ui.v2.kit.LocalHazeState
import com.upwatch.app.ui.v2.kit.LocalReduceEffects
import com.upwatch.app.ui.v2.kit.RootTopBar
import com.upwatch.app.ui.v2.kit.ScrollEdgeBottomStrip
import com.upwatch.app.ui.v2.kit.rememberGlassBlurStyle
import com.upwatch.app.ui.v2.kit.rememberSystemGlassSuppression
import com.upwatch.app.ui.v2.kit.rememberTabContentBottomPadding
import com.upwatch.app.ui.v2.kit.scrollEdgeBlurAvailable
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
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
import com.upwatch.app.ui.v2.screens.UpdateAvailableModal
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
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

private val EnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val ExitEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private const val ENTER_MS = 340
private const val EXIT_MS = 240
private const val SPLASH_FADE_MS = 420

/** Navigasi utama v2: 4 tab dalam pager horizontal + pill kaca melayang, plus rute detail & alat. */
@Composable
fun V2NavApp(
    openMonitorId: Long?,
    onMonitorOpened: () -> Unit,
    backgroundId: String = "plain",
    backgroundUpdatedAt: Long = 0L,
    reduceEffects: Boolean = false,
    navOpacityPercent: Int = SettingsOptions.NAV_OPACITY_MAX,
) {
    val nav = rememberNavController()
    val rootViewModel: V2RootViewModel = hiltViewModel()
    val unreadCount by rootViewModel.unreadCount.collectAsStateWithLifecycle()
    val updateState by rootViewModel.updateState.collectAsStateWithLifecycle()
    val updateDownloadState by rootViewModel.updateDownloadState.collectAsStateWithLifecycle()
    val updatePromptVisible by rootViewModel.updatePromptVisible.collectAsStateWithLifecycle()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val context = LocalContext.current

    LaunchedEffect(openMonitorId) {
        if (openMonitorId != null) {
            nav.navigate("detail/$openMonitorId")
            onMonitorOpened()
        }
    }

    val hazeState = rememberHazeState()
    val glassBlurStyle = rememberGlassBlurStyle()
    val systemGlassSuppressed = rememberSystemGlassSuppression()
    val glassEffectsEnabled = !reduceEffects &&
        !systemGlassSuppressed &&
        backgroundId != AppBackgroundOption.PLAIN.id
    CompositionLocalProvider(
        LocalReduceEffects provides reduceEffects,
        LocalHazeState provides hazeState,
        LocalGlassBlurStyle provides glassBlurStyle,
        LocalGlassEffectsEnabled provides glassEffectsEnabled,
    ) {
        Box(Modifier.fillMaxSize()) {
            // Satu-satunya backdrop source untuk semua permukaan kaca; sibling di belakang konten.
            AppBackground(
                backgroundId = backgroundId,
                modifier = Modifier.fillMaxSize().hazeSource(hazeState, key = HazeBackgroundSourceKey),
                backgroundUpdatedAt = backgroundUpdatedAt,
            )
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()) {
                    NavHost(
                        navController = nav,
                        startDestination = ROUTE_SPLASH,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                            when {
                                reduceEffects -> EnterTransition.None
                                initialState.destination.route == ROUTE_SPLASH &&
                                    targetState.destination.route == ROUTE_TABS ->
                                    fadeIn(tween(SPLASH_FADE_MS, easing = EnterEasing))
                                else -> fadeIn(tween(ENTER_MS - 80, easing = EnterEasing)) +
                                    slideInHorizontally(tween(ENTER_MS, easing = EnterEasing)) { it / 5 }
                            }
                        },
                        exitTransition = {
                            when {
                                reduceEffects -> ExitTransition.None
                                initialState.destination.route == ROUTE_SPLASH &&
                                    targetState.destination.route == ROUTE_TABS ->
                                    fadeOut(tween(SPLASH_FADE_MS, easing = ExitEasing))
                                else -> fadeOut(tween(EXIT_MS, delayMillis = 40, easing = ExitEasing)) +
                                    slideOutHorizontally(tween(ENTER_MS - 40, easing = ExitEasing)) { -it / 10 }
                            }
                        },
                        popEnterTransition = {
                            if (reduceEffects) EnterTransition.None
                            else fadeIn(tween(ENTER_MS - 80, easing = EnterEasing)) +
                                slideInHorizontally(tween(ENTER_MS, easing = EnterEasing)) { -it / 5 }
                        },
                        popExitTransition = {
                            if (reduceEffects) ExitTransition.None
                            else fadeOut(tween(EXIT_MS, delayMillis = 40, easing = ExitEasing)) +
                                slideOutHorizontally(tween(ENTER_MS - 40, easing = ExitEasing)) { it / 8 }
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
                                reduceEffects = reduceEffects,
                                navOpacityPercent = navOpacityPercent,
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
        val availableInfo = (updateState as? UpdateUiState.Available)?.info
        if (updatePromptVisible && availableInfo != null &&
            currentRoute != null && currentRoute != ROUTE_SPLASH
        ) {
            UpdateAvailableModal(
                info = availableInfo,
                downloadState = updateDownloadState,
                onDismiss = rootViewModel::dismissUpdatePrompt,
                onDownload = rootViewModel::downloadUpdate,
                onCancelDownload = rootViewModel::cancelUpdateDownload,
                onInstall = {
                    if (rootViewModel.installUpdate(context) == InstallOutcome.Failed) {
                        Toast.makeText(context, "Tidak bisa membuka pemasang Android", Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
    }
}

@Composable
private fun TabsHost(
    nav: NavHostController,
    unreadCount: Int,
    reduceEffects: Boolean,
    navOpacityPercent: Int,
) {
    val c = MaterialTheme.upWatchColors
    val pagerState = rememberPagerState(pageCount = { Tabs.size })
    val scope = rememberCoroutineScope()
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val hazeState = LocalHazeState.current
    val edgeBlurActive = scrollEdgeBlurAvailable(
        effectsEnabled = LocalGlassEffectsEnabled.current,
        apiLevel = Build.VERSION.SDK_INT,
        hazeAvailable = hazeState != null,
    )
    val bottomEdgeHeight = rememberTabContentBottomPadding() + 24.dp
    val dockOpacity = navOpacityPercent.coerceIn(
        SettingsOptions.NAV_OPACITY_MIN,
        SettingsOptions.NAV_OPACITY_MAX,
    ) / 100f

    Column(Modifier.fillMaxSize()) {
        RootTopBar(
            unreadCount = unreadCount,
            onAdd = { nav.navigate("monitor_add") },
            onNotifications = { nav.navigate(ROUTE_NOTIFICATIONS) },
        )
        Box(Modifier.fillMaxWidth().weight(1f)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (edgeBlurActive && hazeState != null) {
                            Modifier.hazeSource(hazeState, zIndex = 1f, key = HazeContentSourceKey)
                        } else {
                            Modifier
                        },
                    ),
                key = { it },
                beyondViewportPageCount = 1,
            ) { page ->
                when (page) {
                    0 -> V2HomeScreen(
                        onMonitorClick = { nav.navigate("detail/$it") },
                        onOpenGlobal = { nav.navigate(ROUTE_GLOBAL) },
                    )
                    1 -> V2GroupsScreen(
                        onGroupClick = { nav.navigate("group/$it") },
                    )
                    2 -> V2StatsScreen()
                    else -> V2SettingsScreen(
                        onTheme = { nav.navigate(ROUTE_THEME) },
                        onChannels = { nav.navigate(ROUTE_CHANNELS) },
                        onSecurity = { nav.navigate(ROUTE_SECURITY_INTEGRATION) },
                    )
                }
            }
            ScrollEdgeBottomStrip(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(bottomEdgeHeight),
            )
            GlassSurface(
                level = GlassLevel.Glass,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = DockEdgePadding)
                    .fillMaxWidth()
                    .height(DockHeight)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(50),
                        ambientColor = c.onSurface.copy(
                            alpha = (if (c.dark) 0.45f else 0.16f) * dockOpacity,
                        ),
                        spotColor = c.onSurface.copy(
                            alpha = (if (c.dark) 0.45f else 0.16f) * dockOpacity,
                        ),
                    ),
                shape = RoundedCornerShape(50),
                fillAlphaScale = dockOpacity,
            ) {
                // Geser pada pill menggerakkan pager; tap tetap memilih tab.
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .pointerInput(pagerState, reduceEffects, windowWidthPx) {
                            val tracker = VelocityTracker()
                            fun settle(target: Int) {
                                val page = target.coerceIn(0, Tabs.size - 1)
                                scope.launch {
                                    if (reduceEffects) pagerState.scrollToPage(page)
                                    else pagerState.animateScrollToPage(
                                        page,
                                        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                            }
                            detectHorizontalDragGestures(
                                onDragStart = { tracker.resetTracking() },
                                onHorizontalDrag = { change, dragAmount ->
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    // Dock selebar 4 tab: skala delta ke lebar halaman agar kapsul mengikuti jari 1:1.
                                    val dragScale = dockDragScale(
                                        windowWidthPx = windowWidthPx,
                                        tabWidthPx = size.width.toFloat() / Tabs.size,
                                        tabCount = Tabs.size,
                                    )
                                    pagerState.dispatchRawDelta(dockDragDelta(dragAmount, dragScale))
                                    change.consume()
                                },
                                onDragEnd = {
                                    settle(
                                        dockSettleTarget(
                                            velocityX = tracker.calculateVelocity().x,
                                            flingThreshold = 450f * density,
                                            fractionalPage = pagerState.currentPage +
                                                pagerState.currentPageOffsetFraction,
                                        ),
                                    )
                                },
                                onDragCancel = {
                                    settle((pagerState.currentPage + pagerState.currentPageOffsetFraction).roundToInt())
                                },
                            )
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val tabWidth = maxWidth / Tabs.size
                    val selectedPage = pagerState.currentPage
                    // Bubble pemilih ikut posisi geser pager (fraksional) supaya terasa cair.
                    // Warna isi dicampur ke permukaan solid agar kontras teks tidak bergantung foto latar.
                    val selectedPill = c.primary.copy(alpha = 0.26f).compositeOver(c.surfaceContainerHigh)
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                                translationX = tabWidth.toPx() * position
                            }
                            .width(tabWidth)
                            .fillMaxHeight()
                            .padding(2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(selectedPill)
                            .border(1.dp, c.primary.copy(alpha = 0.55f), RoundedCornerShape(50)),
                    )
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Tabs.forEachIndexed { index, tab ->
                            val selected = selectedPage == index
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .clickable(role = Role.Tab) {
                                        scope.launch {
                                            if (reduceEffects) {
                                                pagerState.scrollToPage(index)
                                            } else {
                                                pagerState.animateScrollToPage(
                                                    index,
                                                    animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
                                                )
                                            }
                                        }
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = c.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    tab.label,
                                    style = if (selected) {
                                        AppText.labelSm.copy(fontWeight = FontWeight.SemiBold)
                                    } else {
                                        AppText.labelSm
                                    },
                                    color = c.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Delta pager untuk geser dock: jari ke kanan menggeser kapsul ke kanan (indeks halaman naik). */
internal fun dockDragDelta(dragAmount: Float, dragScale: Float): Float = dragAmount * dragScale

/** Skala delta dock ke lebar halaman penuh agar kapsul mengikuti jari 1:1. */
internal fun dockDragScale(windowWidthPx: Int, tabWidthPx: Float, tabCount: Int): Float =
    if (windowWidthPx > 0 && tabWidthPx > 0f) windowWidthPx / tabWidthPx else tabCount.toFloat()

/** Halaman tujuan setelah jari dilepas: fling mengikuti arah jari, selain itu snap ke halaman terdekat. */
internal fun dockSettleTarget(
    velocityX: Float,
    flingThreshold: Float,
    fractionalPage: Float,
): Int = when {
    velocityX > flingThreshold -> floor(fractionalPage).toInt() + 1
    velocityX < -flingThreshold -> ceil(fractionalPage).toInt() - 1
    else -> fractionalPage.roundToInt()
}
