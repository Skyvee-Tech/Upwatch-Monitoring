package com.upwatch.app.ui.monitor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.R
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.ui.components.RangeSelector
import com.upwatch.app.ui.components.SectionHeader
import com.upwatch.app.ui.components.ShimmerPlaceholder
import com.upwatch.app.ui.components.rememberNowMillis
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.upWatchColors

/**
 * Layar Detail monitor (PRD §10.4-C): header, range, grafik respons, uptime bar, statistik,
 * insiden, dan riwayat 50 check. Stateful entry point; preview pakai data palsu tanpa Hilt.
 */
@Composable
fun MonitorDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        MonitorDetailScreenContent(
            uiState = PreviewData.incidentDetailState,
            onBack = {},
            onEdit = {},
            onCheckNow = {},
            onRangeSelect = {},
            onToggleActive = {},
            onDelete = {},
            nowMillis = PreviewData.NOW,
            modifier = modifier,
        )
        return
    }

    val viewModel: MonitorDetailViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Muat ulang diam-diam saat kembali dari form Ubah atau app kembali ke depan.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(uiState.deleted) {
        if (uiState.deleted) onDeleted()
    }

    MonitorDetailScreenContent(
        uiState = uiState,
        onBack = onBack,
        onEdit = onEdit,
        onCheckNow = viewModel::checkNow,
        onRangeSelect = viewModel::setRange,
        onToggleActive = viewModel::toggleActive,
        onDelete = viewModel::delete,
        modifier = modifier,
    )
}

/** Isi layar tanpa ViewModel; semua aksi naik lewat callback supaya tiap state bisa di-preview. */
@Composable
internal fun MonitorDetailScreenContent(
    uiState: MonitorDetailUiState,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onCheckNow: () -> Unit,
    onRangeSelect: (MonitorRange) -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    nowMillis: Long = rememberNowMillis(),
) {
    val colors = MaterialTheme.upWatchColors
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val monitor = uiState.monitor
    val haptic = LocalHapticFeedback.current

    // Haptic ringan sekali per cek manual yang selesai (PRD §10.5); putaran ulang state nggak memicu.
    var handledCompletions by remember { mutableIntStateOf(uiState.checkCompletedCount) }
    LaunchedEffect(uiState.checkCompletedCount) {
        if (uiState.checkCompletedCount > handledCompletions) {
            handledCompletions = uiState.checkCompletedCount
            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
        }
    }

    var handledOffline by remember { mutableIntStateOf(uiState.offlineSkippedCount) }
    val offlineMessage = stringResource(R.string.detail_offline_skipped)
    LaunchedEffect(uiState.offlineSkippedCount) {
        if (uiState.offlineSkippedCount > handledOffline) {
            handledOffline = uiState.offlineSkippedCount
            snackbarHostState.showSnackbar(offlineMessage)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            DetailTopBar(
                title = monitor?.name,
                isActive = monitor?.isActive,
                onBack = onBack,
                onToggleActive = onToggleActive,
                onEdit = { monitor?.let { onEdit(it.id) } },
                onRequestDelete = { showDeleteDialog = true },
            )
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = colors.surfaceElevated,
                    contentColor = colors.onSurface,
                    actionColor = colors.onSurface,
                    dismissActionContentColor = colors.onSurfaceMuted,
                )
            }
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> DetailLoadingSkeleton(Modifier.padding(innerPadding))
            uiState.notFound || monitor == null -> DetailNotFound(
                onBack = onBack,
                modifier = Modifier.padding(innerPadding),
            )

            else -> DetailContent(
                uiState = uiState,
                nowMillis = nowMillis,
                onCheckNow = onCheckNow,
                onRangeSelect = onRangeSelect,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    if (showDeleteDialog && monitor != null) {
        DeleteDetailDialog(
            monitorName = monitor.name,
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
private fun DetailTopBar(
    title: String?,
    isActive: Boolean?,
    onBack: () -> Unit,
    onToggleActive: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.detail_back_cd),
                tint = colors.onSurface,
            )
        }
        Text(
            text = title.orEmpty(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp),
        )
        if (isActive != null) {
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.detail_menu_cd),
                        tint = colors.onSurfaceMuted,
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = colors.surfaceElevated,
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(
                                    if (isActive) R.string.swipe_pause else R.string.swipe_resume,
                                ),
                                color = colors.onSurface,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleActive()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.detail_menu_edit),
                                color = colors.onSurface,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.swipe_delete),
                                color = colors.down,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRequestDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailContent(
    uiState: MonitorDetailUiState,
    nowMillis: Long,
    onCheckNow: () -> Unit,
    onRangeSelect: (MonitorRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val monitor = uiState.monitor ?: return
    val colors = MaterialTheme.upWatchColors
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            DetailHeaderCard(
                monitor = monitor,
                nowMillis = nowMillis,
                isChecking = uiState.isChecking,
                onCheckNow = onCheckNow,
            )
        }
        item(key = "range") {
            RangeSelector(selected = uiState.range, onSelect = onRangeSelect)
        }
        item(key = "chart") {
            DetailChartCard(
                monitor = monitor,
                series = uiState.series,
                range = uiState.range,
                stats = uiState.stats,
            )
        }
        item(key = "uptime") {
            DetailUptimeCard(
                series = uiState.series,
                uptimePercent = uiState.uptimePercent,
                incidentCount = uiState.incidents.size,
                range = uiState.range,
            )
        }
        item(key = "stats") {
            DetailStatsGrid(uptimePercent = uiState.uptimePercent, stats = uiState.stats)
        }
        item(key = "incidents") {
            DetailIncidentsSection(incidents = uiState.incidents, nowMillis = nowMillis)
        }
        item(key = "history-header") {
            SectionHeader(title = stringResource(R.string.detail_history_title))
        }
        if (uiState.recentChecks.isEmpty()) {
            item(key = "history-empty") {
                Text(
                    text = stringResource(R.string.detail_history_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                )
            }
        } else {
            itemsIndexed(
                items = uiState.recentChecks,
                key = { index, check -> "check-$index-${check.timestamp}" },
            ) { _, check ->
                CheckHistoryRow(check = check, slowThresholdMs = monitor.slowThresholdMs)
            }
        }
    }
}

@Composable
private fun DetailNotFound(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.upWatchColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.down.copy(alpha = 0.10f))
                    .border(1.dp, colors.down.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = colors.down,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.addedit_load_failed_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.addedit_load_failed_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
            ) {
                Text(stringResource(R.string.detail_back_to_list))
            }
        }
    }
}

@Composable
private fun DetailLoadingSkeleton(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.detail_loading_cd)
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            shape = RoundedCornerShape(20.dp),
        )
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
        )
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            shape = RoundedCornerShape(16.dp),
        )
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            shape = RoundedCornerShape(16.dp),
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
        ShimmerPlaceholder(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(16.dp),
        )
    }
}

@Composable
private fun DeleteDetailDialog(
    monitorName: String,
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
                text = stringResource(R.string.delete_dialog_body, monitorName),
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
