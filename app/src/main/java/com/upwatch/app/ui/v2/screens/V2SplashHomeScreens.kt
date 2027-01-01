package com.upwatch.app.ui.v2.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.BuildConfig
import com.upwatch.app.domain.logic.AlertGrouping
import com.upwatch.app.domain.model.AlertEvent
import com.upwatch.app.domain.model.AlertType
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.AlertSection
import com.upwatch.app.ui.v2.AlertTab
import com.upwatch.app.ui.v2.HomeFilter
import com.upwatch.app.ui.v2.V2HomeUiState
import com.upwatch.app.ui.v2.V2HomeViewModel
import com.upwatch.app.ui.v2.V2NotificationsUiState
import com.upwatch.app.ui.v2.V2NotificationsViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.BrandWordmark
import com.upwatch.app.ui.v2.kit.ConfirmDialog
import com.upwatch.app.ui.v2.kit.FilterPill
import com.upwatch.app.ui.v2.kit.GlassLevel
import com.upwatch.app.ui.v2.kit.HomeSkeleton
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.LoadingCrossfade
import com.upwatch.app.ui.v2.kit.NotificationsSkeleton
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.RootTopBar
import com.upwatch.app.ui.v2.kit.ScreenTitle
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.alertColor
import com.upwatch.app.ui.v2.kit.alertStatusLabel
import com.upwatch.app.ui.v2.kit.formatClock
import com.upwatch.app.ui.v2.kit.glassSurface
import com.upwatch.app.ui.v2.kit.monitorIconForName
import com.upwatch.app.ui.v2.kit.rememberTabContentBottomPadding
import kotlinx.coroutines.delay

/** Layar pembuka: tile logo, wordmark, tagline, lalu versi & kredit di bawah. */
@Composable
fun V2SplashScreen(onFinished: () -> Unit) {
    val c = MaterialTheme.upWatchColors
    LaunchedEffect(Unit) {
        delay(700)
        onFinished()
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surfaceContainer)
                    .border(1.dp, c.outline, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                PulseMark(modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(20.dp))
            BrandWordmark(style = AppText.headlineMd)
            Spacer(Modifier.height(6.dp))
            Text("Pantau website, API, dan server Anda", style = AppText.bodyMd, color = c.onSurfaceMuted)
        }
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Build by Skyvee Tech", style = AppText.labelMd, color = c.onSurfaceMuted)
            Spacer(Modifier.height(4.dp))
            Text("v${BuildConfig.VERSION_NAME}", style = AppText.labelSm, color = c.onSurfaceMuted)
        }
    }
}

/** Logo denyut UpWatch: polyline 7 titik + titik aksen di ujung. */
@Composable
private fun PulseMark(modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    Canvas(modifier = modifier) {
        val scale = size.minDimension / 40f
        val pts = listOf(4f to 22f, 11f to 22f, 15f to 12f, 20f to 28f, 25f to 16f, 29f to 22f, 36f to 22f)
        val path = Path().apply {
            pts.forEachIndexed { index, (x, y) ->
                val px = x * scale
                val py = y * scale
                if (index == 0) moveTo(px, py) else lineTo(px, py)
            }
        }
        drawPath(
            path = path,
            color = c.onSurface,
            style = Stroke(width = 2.5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawCircle(color = c.primary, radius = 2.5f * scale, center = Offset(29f * scale, 22f * scale))
    }
}

/** Tab Home: ringkasan kesehatan, cek link website, filter, daftar monitor, dan banner cek massal. */
@Composable
fun V2HomeScreen(
    unreadCount: Int,
    onAdd: () -> Unit,
    onNotifications: () -> Unit,
    onMonitorClick: (Long) -> Unit,
    onOpenGlobal: () -> Unit,
    viewModel: V2HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        unreadCount = unreadCount,
        onAdd = onAdd,
        onNotifications = onNotifications,
        onMonitorClick = onMonitorClick,
        onOpenGlobal = onOpenGlobal,
        onFilter = viewModel::setFilter,
        onCheckAll = viewModel::checkAll,
    )
}

@Composable
internal fun HomeContent(
    state: V2HomeUiState,
    unreadCount: Int,
    onAdd: () -> Unit,
    onNotifications: () -> Unit,
    onMonitorClick: (Long) -> Unit,
    onOpenGlobal: () -> Unit,
    onFilter: (HomeFilter) -> Unit,
    onCheckAll: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val bottomPadding = rememberTabContentBottomPadding()
    Column(modifier = Modifier.fillMaxSize()) {
        RootTopBar(unreadCount = unreadCount, onAdd = onAdd, onNotifications = onNotifications)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScreenTitle(
                title = "Semua Monitor",
                trailing = state.updatedAt?.let { "Diperbarui ${formatClock(it)}" } ?: "Belum dicek",
            )
            LoadingCrossfade(
                loading = state.isLoading,
                skeleton = { HomeSkeleton() },
            ) {
            if (state.items.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CekLinkWebsiteCard(onClick = onOpenGlobal)
                    Text(
                        "Belum ada monitor. Tambahkan monitor pertama lewat tombol + di kanan atas.",
                        style = AppText.bodyMd,
                        color = c.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp),
                    )
                }
            } else {
                HealthSummaryCard(state = state)
                CekLinkWebsiteCard(onClick = onOpenGlobal)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val counts = mapOf(
                            HomeFilter.ALL to state.total,
                            HomeFilter.PROBLEM to state.problemCount,
                            HomeFilter.UP to state.upCount,
                        )
                        HomeFilter.entries.forEach { filter ->
                            FilterPill(
                                label = filter.label,
                                count = counts[filter] ?: 0,
                                selected = state.filter == filter,
                                onClick = { onFilter(filter) },
                            )
                        }
                    }
                    val visible = state.visibleItems
                    if (visible.isEmpty()) {
                        Text(
                            "Tidak ada monitor dengan status ini.",
                            style = AppText.bodyMd,
                            color = c.onSurfaceMuted,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                    visible.forEach { item ->
                        V2MonitorCard(item = item, onClick = { onMonitorClick(item.monitor.id) })
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            GlassLevel.Glass,
                            shape = RoundedCornerShape(16.dp),
                            tint = c.errorContainer,
                            border = c.errorBorder,
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(
                        icon = Ic.Troubleshoot,
                        tint = c.primary,
                        background = c.surfaceContainer,
                        border = c.errorBorder,
                        size = 40.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Ada yang bermasalah?", style = AppText.titleMd, color = c.onErrorContainer)
                        Spacer(Modifier.height(2.dp))
                        Text("Uji semua endpoint sekarang", style = AppText.bodyMd, color = c.onSurfaceMuted, maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                    PrimaryButton(
                        text = if (state.isChecking) "..." else "Cek",
                        onClick = onCheckAll,
                        enabled = !state.isChecking,
                        height = 40.dp,
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun HealthSummaryCard(state: V2HomeUiState) {
    val c = MaterialTheme.upWatchColors
    V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text("Ringkasan Kesehatan", style = AppText.labelMd, color = c.onSurfaceMuted)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        state.healthPercent?.let { "$it%" } ?: "—",
                        style = AppText.headlineMd,
                        color = c.onSurface,
                    )
                    if (state.problemCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${state.problemCount} perlu perhatian",
                            style = AppText.bodyMd,
                            color = c.statusSlow,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Rata-rata", style = AppText.labelSm, color = c.onSurfaceMuted)
                Spacer(Modifier.height(2.dp))
                Text(
                    state.averageMs?.let { "$it ms" } ?: "—",
                    style = AppText.monoMd,
                    color = c.onSurface,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(c.surfaceContainerHigh),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val total = state.total
            if (total > 0) {
                listOf(
                    state.upCount to c.statusNormal,
                    state.slowCount to c.statusSlow,
                    state.downCount to c.statusDown,
                    state.pausedCount to c.statusPaused,
                ).forEach { (count, color) ->
                    if (count > 0) {
                        Box(Modifier.weight(count.toFloat()).fillMaxSize().background(color))
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            HealthStat("Total", state.total.toString(), c.onSurface, Modifier.weight(1f))
            HealthStat("Normal", state.upCount.toString(), c.statusNormal, Modifier.weight(1f))
            HealthStat("Bermasalah", state.problemCount.toString(), c.primary, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HealthStat(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    Column(modifier = modifier) {
        Text(label, style = AppText.labelSm, color = c.onSurfaceMuted)
        Spacer(Modifier.height(2.dp))
        Text(value, style = AppText.titleMd, color = valueColor)
    }
}

@Composable
private fun CekLinkWebsiteCard(onClick: () -> Unit) {
    val c = MaterialTheme.upWatchColors
    V2Card(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Ic.Public, contentDescription = null, tint = c.onSurface, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Cek Link Website", style = AppText.titleMd, color = c.onSurface)
                Text("Down untuk semua atau hanya Anda?", style = AppText.bodyMd, color = c.onSurfaceMuted)
            }
            Icon(Ic.ChevronRight, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(20.dp))
        }
    }
}

/** Tab Notifikasi: tab Semua/Belum dibaca, peringatan per Hari ini/Sebelumnya, dan tautan saluran. */
@Composable
fun V2NotificationsScreen(
    onBack: () -> Unit,
    onMonitorClick: (Long) -> Unit,
    onChannels: () -> Unit,
    onGlobalCheck: () -> Unit,
    viewModel: V2NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Pesan singkat hanya lewat Toast (pop-up kecil di atas aplikasi), bukan kartu permanen.
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
        viewModel.messageShown()
    }
    NotificationsContent(
        state = state,
        onBack = onBack,
        onMonitorClick = onMonitorClick,
        onChannels = onChannels,
        onGlobalCheck = onGlobalCheck,
        onSelectTab = viewModel::selectTab,
        onMarkAllRead = viewModel::markAllRead,
        onMarkRead = viewModel::markRead,
        onClearHistory = viewModel::clearHistory,
    )
}

@Composable
internal fun NotificationsContent(
    state: V2NotificationsUiState,
    onBack: () -> Unit,
    onMonitorClick: (Long) -> Unit,
    onChannels: () -> Unit,
    onGlobalCheck: () -> Unit,
    onSelectTab: (AlertTab) -> Unit,
    onMarkAllRead: () -> Unit,
    onMarkRead: (AlertEvent) -> Unit,
    onClearHistory: () -> Unit = {},
) {
    val c = MaterialTheme.upWatchColors
    val now = System.currentTimeMillis()
    val unread = state.counts[AlertTab.UNREAD] ?: 0
    var confirmClear by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        BackTopBar(
            title = "Notifikasi",
            onBack = onBack,
            actions = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Tandai dibaca",
                        style = AppText.labelMd,
                        color = if (unread > 0) c.onSurfaceMuted else c.onSurfaceMuted.copy(alpha = 0.45f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = unread > 0, onClick = onMarkAllRead)
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = state.total > 0) { confirmClear = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Ic.DeleteSweep,
                            contentDescription = "Hapus semua riwayat notifikasi",
                            tint = if (state.total > 0) c.onSurfaceMuted else c.onSurfaceMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surfaceContainer)
                    .border(1.dp, c.outline, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AlertTab.entries.forEach { tab ->
                    val selected = state.tab == tab
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) c.onSurface else Color.Transparent)
                            .clickable { onSelectTab(tab) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            tab.label,
                            style = AppText.labelMd,
                            color = if (selected) c.surface else c.onSurfaceMuted,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            (state.counts[tab] ?: 0).toString(),
                            style = AppText.monoSm,
                            color = if (selected) c.surface else c.onSurfaceMuted,
                        )
                    }
                }
            }
            LoadingCrossfade(
                loading = state.isLoading,
                skeleton = { NotificationsSkeleton() },
            ) {
                if (state.sections.isEmpty()) {
                    val unreadTabEmpty = state.tab == AlertTab.UNREAD && state.total > 0
                    NotificationsEmptyCard(
                        title = if (unreadTabEmpty) "Belum ada peringatan baru" else "Belum ada peringatan",
                        subtitle = if (unreadTabEmpty) {
                            "Peringatan yang belum dibaca akan muncul di sini."
                        } else {
                            "Peringatan baru akan muncul di sini saat monitor bermasalah atau pulih."
                        },
                    )
                }
                state.sections.forEach { section ->
                    NotificationsSection(
                        section = section,
                        now = now,
                        onMonitorClick = onMonitorClick,
                        onGlobalCheck = onGlobalCheck,
                        onMarkRead = onMarkRead,
                    )
                }
            }
            V2ListCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onChannels)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(icon = Ic.Tune, size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Saluran Peringatan", style = AppText.titleMd, color = c.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text(state.channelsSummary, style = AppText.labelMd, color = c.onSurfaceMuted)
                    }
                    Icon(Ic.ChevronRight, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    if (confirmClear) {
        ConfirmDialog(
            title = "Hapus semua riwayat notifikasi?",
            message = "Seluruh peringatan di daftar ini akan dihapus. Riwayat cek dan insiden monitor tidak ikut terhapus.",
            confirmText = "Hapus semua",
            dismissText = "Batal",
            destructive = true,
            onConfirm = {
                confirmClear = false
                onClearHistory()
            },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun NotificationsEmptyCard(title: String, subtitle: String) {
    val c = MaterialTheme.upWatchColors
    V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = Ic.DoneAll, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = AppText.titleMd, color = c.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = AppText.bodyMd, color = c.onSurfaceMuted)
            }
        }
    }
}

@Composable
private fun NotificationsSection(
    section: AlertSection,
    now: Long,
    onMonitorClick: (Long) -> Unit,
    onGlobalCheck: () -> Unit,
    onMarkRead: (AlertEvent) -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(section.title, style = AppText.labelMd, color = c.onSurfaceMuted)
            Text(section.summary, style = AppText.labelSm, color = c.onSurfaceMuted)
        }
        section.alerts.forEach { alert ->
            AlertRow(
                alert = alert,
                now = now,
                today = section.title == AlertGrouping.TODAY_TITLE,
                onOpen = {
                    onMarkRead(alert)
                    alert.monitorId?.let(onMonitorClick)
                },
                onGlobalCheck = onGlobalCheck,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlertRow(
    alert: AlertEvent,
    now: Long,
    today: Boolean,
    onOpen: () -> Unit,
    onGlobalCheck: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val accent = alertColor(alert.type)
    val isDown = alert.type == AlertType.DOWN || alert.type == AlertType.SSL_EXPIRED
    val isRecovered = alert.type == AlertType.RECOVERED || alert.type == AlertType.BACK_TO_NORMAL
    val tileIcon = when (alert.type) {
        AlertType.SSL_EXPIRING, AlertType.SSL_EXPIRED -> Ic.Lock
        else -> monitorIconForName(alert.monitorName)
    }
    val statusIcon = when (alert.type) {
        AlertType.DOWN -> Ic.Warning
        AlertType.SLOW -> Ic.Schedule
        AlertType.SSL_EXPIRING, AlertType.SSL_EXPIRED -> Ic.Event
        AlertType.RECOVERED, AlertType.BACK_TO_NORMAL -> Ic.CheckCircle
    }
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surfaceContainer)
            .border(1.dp, if (isDown) c.errorBorder else c.outline, shape),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            IconTile(
                icon = tileIcon,
                tint = when {
                    isDown -> c.statusDown
                    isRecovered -> c.statusNormal
                    else -> c.statusSlow
                },
                background = if (isDown) c.errorContainer else c.surfaceContainerHigh,
                border = if (isDown) c.errorBorder else c.outline,
                size = 44.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        alert.monitorName,
                        style = AppText.monoMd,
                        color = c.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        alertTimeLabel(alert, now, today = today),
                        style = AppText.labelSm,
                        color = c.onSurfaceMuted,
                    )
                    if (!alert.isRead) {
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(999.dp)).background(c.primary))
                    }
                }
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(statusIcon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            alertStatusLabel(alert.type),
                            style = AppText.bodyMd.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                            color = accent,
                        )
                    }
                    Text(
                        alert.message,
                        style = AppText.bodyMd,
                        color = c.onSurfaceMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (alert.type == AlertType.DOWN && alert.monitorId != null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.errorBorder))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onGlobalCheck)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ic.Public, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Cek status global (down untuk semua?)",
                    style = AppText.labelMd,
                    color = c.onSurfaceMuted,
                    modifier = Modifier.weight(1f),
                )
                Icon(Ic.ChevronRight, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun alertTimeLabel(alert: AlertEvent, now: Long, today: Boolean): String =
    if (today) {
        formatClock(alert.timestamp)
    } else {
        AlertGrouping.dateLabel(alert.timestamp, now)
    }

@ThemePreviews
@Composable
private fun HomePreview() {
    UpWatchTheme {
        HomeContent(
            state = V2HomeUiState(isLoading = false, updatedAt = System.currentTimeMillis()),
            unreadCount = 1,
            onAdd = {},
            onNotifications = {},
            onMonitorClick = {},
            onOpenGlobal = {},
            onFilter = {},
            onCheckAll = {},
        )
    }
}

@ThemePreviews
@Composable
private fun NotificationsPreview() {
    UpWatchTheme {
        NotificationsContent(
            state = V2NotificationsUiState(
                isLoading = false,
                counts = mapOf(AlertTab.ALL to 0, AlertTab.UNREAD to 0),
                channelsSummary = "Push & Telegram aktif",
            ),
            onBack = {},
            onMonitorClick = {},
            onChannels = {},
            onGlobalCheck = {},
            onSelectTab = {},
            onMarkAllRead = {},
            onMarkRead = {},
        )
    }
}
