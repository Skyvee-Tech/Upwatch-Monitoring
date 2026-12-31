package com.upwatch.app.ui.dashboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.R
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.notifications.MonitorNotifier
import com.upwatch.app.ui.components.EmptyState
import com.upwatch.app.ui.components.ErrorState
import com.upwatch.app.ui.components.GlobalStatusBanner
import com.upwatch.app.ui.components.MonitorCard
import com.upwatch.app.ui.components.ShimmerPlaceholder
import com.upwatch.app.ui.components.SummaryStatCard
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.components.rememberNowMillis
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography
import kotlinx.coroutines.launch

/**
 * Layar Dashboard (PRD §10.4-A): banner status global, ringkasan, filter, daftar kartu monitor,
 * pull-to-refresh, FAB tambah, dan swipe jeda/hapus dengan undo.
 * Stateful entry point; preview Android Studio pakai data palsu karena nggak ada graph Hilt.
 */
@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    onAddMonitor: () -> Unit = {},
    onMonitorClick: (Long) -> Unit = {},
) {
    if (LocalInspectionMode.current) {
        DashboardPreviewContent(uiState = PreviewData.contentState, modifier = modifier)
        return
    }
    DashboardRoute(
        onAddMonitor = onAddMonitor,
        onMonitorClick = onMonitorClick,
        modifier = modifier,
    )
}

@Composable
private fun DashboardRoute(
    onAddMonitor: () -> Unit,
    onMonitorClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: DashboardViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingDeletion by viewModel.pendingDeletion.collectAsStateWithLifecycle()
    val isLive by viewModel.isLive.collectAsStateWithLifecycle()
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    val nowMillis = rememberNowMillis()
    val context = LocalContext.current

    var notificationsEnabled by remember { mutableStateOf(MonitorNotifier.areNotificationsEnabled(context)) }
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        // Hasil bisa "ditolak" tapi notifikasi tetap mati karena setting sistem; baca ulang sumbernya.
        notificationsEnabled = MonitorNotifier.areNotificationsEnabled(context)
    }

    // Izin bisa dicabut dari Settings saat app di background; banner ikut menyesuaikan.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsEnabled = MonitorNotifier.areNotificationsEnabled(context)
    }

    // Dialog penjelasan sekali per install (PRD §9.2), sebelum sistem minta izin.
    // onboardingDone dari DataStore (null = belum terbaca) supaya nggak muncul sepintas saat start.
    LaunchedEffect(onboardingDone, notificationsEnabled) {
        if (onboardingDone == false && !notificationsEnabled && Build.VERSION.SDK_INT >= 33) {
            showPermissionDialog = true
            viewModel.markOnboardingDone()
        }
    }

    DashboardScreenContent(
        uiState = uiState,
        pendingDeletion = pendingDeletion,
        isLive = isLive,
        nowMillis = nowMillis,
        showNotificationBanner = !notificationsEnabled,
        onEnableNotifications = {
            if (Build.VERSION.SDK_INT >= 33) {
                showPermissionDialog = true
            } else {
                openNotificationSettings(context)
            }
        },
        onRefresh = viewModel::refreshAll,
        onFilterChange = viewModel::setFilter,
        onAddMonitor = onAddMonitor,
        onMonitorClick = onMonitorClick,
        onPauseMonitor = viewModel::pauseMonitor,
        onResumeMonitor = viewModel::resumeMonitor,
        onDeleteMonitor = viewModel::deleteMonitor,
        onUndoDelete = viewModel::undoDelete,
        modifier = modifier,
    )

    if (showPermissionDialog) {
        NotificationPermissionDialog(
            onConfirm = {
                showPermissionDialog = false
                if (Build.VERSION.SDK_INT >= 33) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openNotificationSettings(context)
                }
            },
            onDismiss = { showPermissionDialog = false },
        )
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    // Beberapa OEM tidak punya halaman ini; jangan sampai tap banner bikin crash.
    runCatching { context.startActivity(intent) }
}

/**
 * Isi dashboard tanpa ViewModel, jadi bisa di-preview & dites per state.
 * Semua aksi naik lewat callback (state hoisting); nggak ada akses repository di sini.
 */
@Composable
fun DashboardScreenContent(
    uiState: DashboardUiState,
    pendingDeletion: PendingDeletion?,
    isLive: Boolean,
    nowMillis: Long,
    onRefresh: () -> Unit,
    onFilterChange: (DashboardFilter) -> Unit,
    onAddMonitor: () -> Unit,
    onMonitorClick: (Long) -> Unit,
    onPauseMonitor: (Long) -> Unit,
    onResumeMonitor: (Long) -> Unit,
    onDeleteMonitor: (Long) -> Unit,
    onUndoDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showNotificationBanner: Boolean = false,
    onEnableNotifications: () -> Unit = {},
) {
    val colors = MaterialTheme.upWatchColors
    val snackbarHostState = remember { SnackbarHostState() }
    var monitorToDelete by remember { mutableStateOf<DashboardMonitorItem?>(null) }
    val deletedMessage = pendingDeletion?.let { stringResource(R.string.snackbar_deleted, it.monitorName) }
    val undoLabel = stringResource(R.string.snackbar_undo)
    val shape = RoundedCornerShape(12.dp)

    // Haptic ringan sekali saat pull-to-refresh selesai (PRD §10.5); state awal tidak memicu.
    val haptic = LocalHapticFeedback.current
    val isRefreshing = (uiState as? DashboardUiState.Content)?.isRefreshing == true
    var wasRefreshing by remember { mutableStateOf(isRefreshing) }
    LaunchedEffect(isRefreshing) {
        if (wasRefreshing && !isRefreshing) {
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
        }
        wasRefreshing = isRefreshing
    }

    // Snackbar undo selama monitor masih bisa dibalikin. Begitu pendingDeletion null (commit/undo),
    // LaunchedEffect dibatalkan dan snackbar ikut hilang.
    LaunchedEffect(pendingDeletion) {
        if (pendingDeletion == null || deletedMessage == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = deletedMessage,
            actionLabel = undoLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Indefinite,
        )
        if (result == SnackbarResult.ActionPerformed) onUndoDelete()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        // Scaffold luar (UpWatchNavApp) sudah pasang inset; jangan dobel padding.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = shape,
                    containerColor = colors.surfaceElevated,
                    contentColor = colors.onSurface,
                    actionColor = colors.onSurface,
                    dismissActionContentColor = colors.onSurfaceMuted,
                )
            }
        },
        floatingActionButton = {
            if (uiState is DashboardUiState.Content) {
                ExtendedFloatingActionButton(
                    onClick = onAddMonitor,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = colors.accent,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = stringResource(R.string.dashboard_add_monitor),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            DashboardTopBar(
                isLive = isLive,
                isRefreshing = (uiState as? DashboardUiState.Content)?.isRefreshing == true,
                onRefresh = onRefresh,
            )
            if (showNotificationBanner) {
                NotificationPermissionBanner(onEnable = onEnableNotifications)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when (uiState) {
                    DashboardUiState.Loading -> DashboardLoadingSkeleton()
                    DashboardUiState.Empty -> EmptyState(
                        title = stringResource(R.string.empty_title),
                        description = stringResource(R.string.empty_body),
                        actionLabel = stringResource(R.string.empty_cta),
                        onAction = onAddMonitor,
                    )

                    is DashboardUiState.Error -> ErrorState(
                        message = uiState.message,
                        onRetry = onRefresh,
                    )

                    is DashboardUiState.Content -> DashboardContent(
                        content = uiState,
                        nowMillis = nowMillis,
                        onRefresh = onRefresh,
                        onFilterChange = onFilterChange,
                        onMonitorClick = onMonitorClick,
                        onPauseMonitor = onPauseMonitor,
                        onResumeMonitor = onResumeMonitor,
                        onRequestDelete = { monitorToDelete = it },
                    )
                }
            }
        }

        monitorToDelete?.let { item ->
            DeleteMonitorDialog(
                item = item,
                onConfirm = {
                    monitorToDelete = null
                    onDeleteMonitor(item.monitor.id)
                },
                onDismiss = { monitorToDelete = null },
            )
        }
    }
}

/** Top bar ringkas: wordmark, badge LIVE cuma saat mode live aktif, dan tombol segarkan. */
@Composable
private fun DashboardTopBar(
    isLive: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
        )
        if (isLive) {
            Spacer(Modifier.width(10.dp))
            LiveIndicator()
        }
        Spacer(Modifier.weight(1f))
        IconButton(
            onClick = onRefresh,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = stringResource(R.string.dashboard_refresh_cd),
                tint = if (isRefreshing) colors.accent else colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun LiveIndicator() {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    // Titik berdenyut pelan; tetap statis di preview / kalau animasi sistem dimatikan.
    val pulseAlpha = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "livePulse")
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = LIVE_PULSE_DURATION_MS, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "livePulseAlpha",
        )
        alpha
    } else {
        1f
    }
    val tint = colors.accent
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(tint.copy(alpha = 0.10f))
            .border(1.dp, tint.copy(alpha = 0.30f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(tint.copy(alpha = pulseAlpha), CircleShape),
        )
        Text(
            text = stringResource(R.string.dashboard_live),
            style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 10.sp, lineHeight = 12.sp),
            fontWeight = FontWeight.Medium,
            color = tint,
        )
    }
}

private const val LIVE_PULSE_DURATION_MS = 900

@Composable
private fun DashboardContent(
    content: DashboardUiState.Content,
    nowMillis: Long,
    onRefresh: () -> Unit,
    onFilterChange: (DashboardFilter) -> Unit,
    onMonitorClick: (Long) -> Unit,
    onPauseMonitor: (Long) -> Unit,
    onResumeMonitor: (Long) -> Unit,
    onRequestDelete: (DashboardMonitorItem) -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = content.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            // Padding bawah lega biar kartu terakhir nggak ketutup FAB.
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "banner") {
                GlobalStatusBanner(summary = content.summary, nowMillis = nowMillis)
            }
            item(key = "summary") {
                SummaryStats(summary = content.summary)
            }
            item(key = "filters") {
                FilterChipsRow(activeFilter = content.activeFilter, onFilterChange = onFilterChange)
            }

            if (content.monitors.isEmpty()) {
                item(key = "filter-empty") {
                    FilterEmptyState(onReset = { onFilterChange(DashboardFilter.ALL) })
                }
            } else {
                items(items = content.monitors, key = { it.monitor.id }) { item ->
                    SwipeableMonitorItem(
                        item = item,
                        nowMillis = nowMillis,
                        onClick = { onMonitorClick(item.monitor.id) },
                        onPauseToggle = {
                            if (item.displayStatus == MonitorDisplayStatus.PAUSED) {
                                onResumeMonitor(item.monitor.id)
                            } else {
                                onPauseMonitor(item.monitor.id)
                            }
                        },
                        onRequestDelete = { onRequestDelete(item) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

/** Grid 2x2 (bukan satu baris 4) supaya label panjang tetap utuh sampai font scale 1,3. */
@Composable
private fun SummaryStats(summary: DashboardSummary) {
    val colors = MaterialTheme.upWatchColors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStatCard(
                label = stringResource(R.string.summary_total),
                value = summary.total,
                modifier = Modifier.weight(1f),
            )
            SummaryStatCard(
                label = stringResource(R.string.summary_up),
                value = summary.up,
                valueColor = colors.up,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStatCard(
                label = stringResource(R.string.summary_down),
                value = summary.down,
                valueColor = colors.down,
                modifier = Modifier.weight(1f),
            )
            SummaryStatCard(
                label = stringResource(R.string.summary_avg_response),
                value = summary.averageResponseMs,
                valueSuffix = stringResource(R.string.unit_ms),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FilterChipsRow(
    activeFilter: DashboardFilter,
    onFilterChange: (DashboardFilter) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = DashboardFilter.entries, key = { it.name }) { filter ->
            FilterChip(
                label = stringResource(filter.labelRes()),
                selected = filter == activeFilter,
                onClick = { onFilterChange(filter) },
            )
        }
    }
}

/** Chip filter custom: pill 48dp (target sentuh aman), state terpilih pakai isian + border aksen. */
@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(percent = 50)
    val borderColor = if (selected) colors.accent.copy(alpha = 0.55f) else colors.outline
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) colors.accent.copy(alpha = 0.14f) else colors.surface)
            .border(1.dp, borderColor, shape)
            .selectable(selected = selected, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onSurface else colors.onSurfaceMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun FilterEmptyState(onReset: () -> Unit) {
    val colors = MaterialTheme.upWatchColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.filter_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
        )
        TextButton(
            onClick = onReset,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.filter_reset),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
            )
        }
    }
}

/**
 * Kartu monitor yang bisa di-swipe: kanan = jeda/lanjutkan (langsung jalan),
 * kiri = hapus (minta konfirmasi dulu). State swipe selalu di-reset biar kartu balik ke tempatnya.
 */
@Composable
private fun SwipeableMonitorItem(
    item: DashboardMonitorItem,
    nowMillis: Long,
    onClick: () -> Unit,
    onPauseToggle: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val swipeState = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    val isPaused = item.displayStatus == MonitorDisplayStatus.PAUSED
    val pauseLabel = stringResource(if (isPaused) R.string.swipe_resume else R.string.swipe_pause)
    val deleteLabel = stringResource(R.string.swipe_delete)
    val shape = RoundedCornerShape(20.dp)

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        onDismiss = { direction ->
            scope.launch { swipeState.reset() }
            when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> onPauseToggle()
                SwipeToDismissBoxValue.EndToStart -> onRequestDelete()
                SwipeToDismissBoxValue.Settled -> Unit
            }
        },
        backgroundContent = {
            val direction = swipeState.dismissDirection
            if (direction != SwipeToDismissBoxValue.Settled) {
                val isDelete = direction == SwipeToDismissBoxValue.EndToStart
                val tint = if (isDelete) colors.down else colors.accent
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(tint.copy(alpha = 0.14f))
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isDelete) Arrangement.End else Arrangement.Start,
                ) {
                    if (isDelete) {
                        Text(
                            text = deleteLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = tint,
                        )
                    } else {
                        Icon(
                            imageVector = if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                            contentDescription = null,
                            tint = tint,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = pauseLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                        )
                    }
                }
            }
        },
    ) {
        MonitorCard(
            item = item,
            nowMillis = nowMillis,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Banner halus saat notifikasi mati/ditolak (PRD §9.2); app tetap jalan normal. */
@Composable
private fun NotificationPermissionBanner(onEnable: () -> Unit) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.NotificationsOff,
            contentDescription = null,
            tint = colors.onSurfaceMuted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.notification_banner),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceMuted,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onEnable,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.notification_banner_action),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
            )
        }
    }
}

/** Dialog penjelasan sebelum sistem minta izin POST_NOTIFICATIONS (PRD §9.2). */
@Composable
private fun NotificationPermissionDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceMuted,
        title = {
            Text(
                text = stringResource(R.string.notification_permission_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.notification_permission_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.notification_permission_confirm),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.notification_permission_later),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceMuted,
                )
            }
        },
    )
}

@Composable
private fun DeleteMonitorDialog(
    item: DashboardMonitorItem,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceMuted,
        title = {
            Text(
                text = stringResource(R.string.delete_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.delete_dialog_body, item.monitor.name),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.down),
            ) {
                Text(stringResource(R.string.delete_dialog_confirm), style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurface),
            ) {
                Text(stringResource(R.string.delete_dialog_cancel), style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

/** Skeleton loading (FR-15): bentuk kasar banner, stat, chip, dan 3 kartu; animasi di Shimmer. */
@Composable
private fun DashboardLoadingSkeleton() {
    val loadingDescription = stringResource(R.string.dashboard_loading_cd)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = loadingDescription },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            shape = RoundedCornerShape(20.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerPlaceholder(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp),
            )
            ShimmerPlaceholder(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerPlaceholder(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp),
            )
            ShimmerPlaceholder(
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(16.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                ShimmerPlaceholder(
                    modifier = Modifier
                        .width(76.dp)
                        .height(48.dp),
                    shape = RoundedCornerShape(percent = 50),
                )
            }
        }
        repeat(3) {
            ShimmerPlaceholder(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(184.dp),
                shape = RoundedCornerShape(20.dp),
            )
        }
    }
}

private fun DashboardFilter.labelRes(): Int = when (this) {
    DashboardFilter.ALL -> R.string.filter_all
    DashboardFilter.DOWN -> R.string.filter_down
    DashboardFilter.SLOW -> R.string.filter_slow
    DashboardFilter.UP -> R.string.filter_up
    DashboardFilter.PAUSED -> R.string.filter_paused
}

@Composable
private fun DashboardPreviewContent(
    uiState: DashboardUiState,
    modifier: Modifier = Modifier,
    pendingDeletion: PendingDeletion? = null,
    showNotificationBanner: Boolean = false,
) {
    UpWatchTheme {
        DashboardScreenContent(
            uiState = uiState,
            pendingDeletion = pendingDeletion,
            isLive = true,
            nowMillis = PreviewData.NOW,
            showNotificationBanner = showNotificationBanner,
            onRefresh = {},
            onFilterChange = {},
            onAddMonitor = {},
            onMonitorClick = {},
            onPauseMonitor = {},
            onResumeMonitor = {},
            onDeleteMonitor = {},
            onUndoDelete = {},
            modifier = modifier,
        )
    }
}

@ThemePreviews
@Composable
private fun DashboardScreenPreview() {
    // LocalInspectionMode bikin DashboardScreen pakai data palsu, bukan hiltViewModel().
    UpWatchTheme { DashboardScreen(modifier = Modifier.fillMaxSize()) }
}

@ThemePreviews
@Composable
private fun DashboardEmptyPreview() {
    DashboardPreviewContent(uiState = PreviewData.emptyState)
}

@ThemePreviews
@Composable
private fun DashboardLoadingPreview() {
    DashboardPreviewContent(uiState = PreviewData.loadingState)
}

@ThemePreviews
@Composable
private fun DashboardErrorPreview() {
    DashboardPreviewContent(uiState = PreviewData.errorState)
}

@ThemePreviews
@Composable
private fun DashboardFilteredEmptyPreview() {
    DashboardPreviewContent(
        uiState = PreviewData.contentState.copy(
            monitors = emptyList(),
            activeFilter = DashboardFilter.UP,
        ),
    )
}

@ThemePreviews
@Composable
private fun DashboardUndoSnackbarPreview() {
    DashboardPreviewContent(
        uiState = PreviewData.contentState,
        pendingDeletion = PendingDeletion(
            monitorId = PreviewData.oldServerItem.monitor.id,
            monitorName = PreviewData.oldServerItem.monitor.name,
        ),
    )
}

@ThemePreviews
@Composable
private fun DashboardNotificationBannerPreview() {
    DashboardPreviewContent(
        uiState = PreviewData.contentState,
        showNotificationBanner = true,
    )
}

@ThemePreviews
@Composable
private fun NotificationPermissionDialogPreview() {
    UpWatchTheme {
        NotificationPermissionDialog(onConfirm = {}, onDismiss = {})
    }
}
