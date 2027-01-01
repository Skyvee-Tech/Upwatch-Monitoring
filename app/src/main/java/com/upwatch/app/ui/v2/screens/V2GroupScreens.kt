package com.upwatch.app.ui.v2.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.model.DeviceKind
import com.upwatch.app.domain.model.Group
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.GroupCardItem
import com.upwatch.app.ui.v2.HomeMonitorItem
import com.upwatch.app.ui.v2.V2GroupDetailUiState
import com.upwatch.app.ui.v2.V2GroupDetailViewModel
import com.upwatch.app.ui.v2.V2GroupsUiState
import com.upwatch.app.ui.v2.V2GroupsViewModel
import com.upwatch.app.ui.v2.hostOfTarget
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.Chevron
import com.upwatch.app.ui.v2.kit.ConfirmDialog
import com.upwatch.app.ui.v2.kit.DetailSkeleton
import com.upwatch.app.ui.v2.kit.GlassLevel
import com.upwatch.app.ui.v2.kit.GroupsSkeleton
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.LoadingCrossfade
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.MonitorStatusLine
import com.upwatch.app.ui.v2.kit.ModalHeader
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.RootTopBar
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2DropdownMenu
import com.upwatch.app.ui.v2.kit.V2MenuItem
import com.upwatch.app.ui.v2.kit.V2Modal
import com.upwatch.app.ui.v2.kit.V2TextField
import com.upwatch.app.ui.v2.kit.formatUptimeShort
import com.upwatch.app.ui.v2.kit.glassSurface
import com.upwatch.app.ui.v2.kit.groupIcon
import com.upwatch.app.ui.v2.kit.lastCheckSummary
import com.upwatch.app.ui.v2.kit.MonitorIconTile
import com.upwatch.app.ui.v2.kit.monitorIcon
import com.upwatch.app.ui.v2.kit.rememberTabContentBottomPadding

internal val GroupIconChoices: List<Pair<String, ImageVector>> = listOf(
    "folder" to Ic.Folder,
    "language" to Ic.Language,
    "code" to Ic.Code,
    "dns" to Ic.Dns,
    "storage" to Ic.Storage,
    "lan" to Ic.Lan,
    "devices" to Ic.Devices,
    "person" to Ic.Person,
    "computer" to Ic.Computer,
)

/** Tab Grup: grid 2 kolom, kartu PC penuh, tambah grup, dan banner cek massal. */
@Composable
fun V2GroupsScreen(
    unreadCount: Int,
    onAddMonitor: () -> Unit,
    onNotifications: () -> Unit,
    onGroupClick: (Long) -> Unit,
    viewModel: V2GroupsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    Box(Modifier.fillMaxSize()) {
        GroupsContent(
            state = state,
            unreadCount = unreadCount,
            onAddMonitor = onAddMonitor,
            onNotifications = onNotifications,
            onGroupClick = onGroupClick,
            onAddGroup = { showAddDialog = true },
            onCheckAll = viewModel::checkAll,
        )
        // Beri ruang untuk pill navigasi melayang agar pesan tidak tertutup.
        SnackbarHost(
            snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = rememberTabContentBottomPadding()),
        )
    }
    if (showAddDialog) {
        GroupEditModal(
            title = "Tambah grup",
            subtitle = "Kelompokkan monitor sejenis",
            initialName = "",
            initialIconKey = "folder",
            onDismiss = { showAddDialog = false },
            onSave = { name, icon ->
                viewModel.addGroup(name, icon)
                showAddDialog = false
            },
        )
    }
}

@Composable
internal fun GroupsContent(
    state: V2GroupsUiState,
    unreadCount: Int,
    onAddMonitor: () -> Unit,
    onNotifications: () -> Unit,
    onGroupClick: (Long) -> Unit,
    onAddGroup: () -> Unit,
    onCheckAll: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val bottomPadding = rememberTabContentBottomPadding()
    Column(Modifier.fillMaxSize()) {
        RootTopBar(unreadCount = unreadCount, onAdd = onAddMonitor, onNotifications = onNotifications)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Grup", style = AppText.headlineLg, color = c.onSurface)
            LoadingCrossfade(
                loading = state.isLoading,
                skeleton = { GroupsSkeleton() },
            ) {
                val regular = state.cards.filterNot { it.isPcGroup }
                val pcGroups = state.cards.filter { it.isPcGroup }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    var index = 0
                    while (index < regular.size) {
                        val left = regular[index]
                        val right = regular.getOrNull(index + 1)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GroupTileCard(
                                item = left,
                                onClick = { onGroupClick(left.group.id) },
                                modifier = Modifier.weight(1f),
                            )
                            if (right != null) {
                                GroupTileCard(
                                    item = right,
                                    onClick = { onGroupClick(right.group.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        index += 2
                    }
                    pcGroups.forEach { item ->
                        PcGroupCard(item = item, onClick = { onGroupClick(item.group.id) })
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onAddGroup)
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Ic.Add, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tambah grup", style = AppText.labelMd, color = c.onSurfaceMuted)
                    }
                }
                if (state.problemMonitors > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassSurface(
                                GlassLevel.Glass,
                                shape = RoundedCornerShape(18.dp),
                                tint = c.errorContainer,
                                border = c.errorBorder,
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        IconTile(
                            icon = Ic.Troubleshoot,
                            tint = c.primary,
                            background = c.surfaceContainer,
                            border = c.errorBorder,
                            size = 44.dp,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Ada yang terasa bermasalah?", style = AppText.titleMd, color = c.onErrorContainer)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Jalankan pengecekan ke semua monitor sekarang",
                                style = AppText.bodyMd,
                                color = c.onSurfaceMuted,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                PrimaryButton(
                                    text = if (state.isChecking && state.checkingGroupId == null) "Mengecek..." else "Cek Sekarang",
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
    }
}

@Composable
private fun GroupTileCard(item: GroupCardItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    V2Card(modifier = modifier, radius = 16.dp, padding = PaddingValues(12.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = groupIcon(item.group.iconKey), size = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.group.name,
                    style = AppText.titleMd,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${item.monitorCount} ${if (item.usesDeviceUnit) "Perangkat" else "Monitor"}",
                    style = AppText.labelMd,
                    color = c.onSurfaceMuted,
                    maxLines = 1,
                )
            }
            Icon(Ic.ChevronRight, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun PcGroupCard(item: GroupCardItem, onClick: () -> Unit) {
    val c = MaterialTheme.upWatchColors
    V2Card(radius = 16.dp, padding = PaddingValues(14.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = groupIcon(item.group.iconKey), size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.group.name, style = AppText.titleMd, color = c.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${item.monitorCount} Perangkat \u00b7 LAN & Wake-on-LAN",
                    style = AppText.bodyMd,
                    color = c.onSurfaceMuted,
                )
            }
            Icon(Ic.ChevronRight, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
        }
    }
}

/** Modal ubah nama + ikon grup (dipakai tambah & ubah grup). */
@Composable
internal fun GroupEditModal(
    title: String,
    subtitle: String,
    initialName: String,
    initialIconKey: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    var name by remember { mutableStateOf(initialName) }
    var iconKey by remember { mutableStateOf(initialIconKey) }
    V2Modal(onDismissRequest = onDismiss) {
        ModalHeader(icon = Ic.Folder, title = title, subtitle = subtitle, onClose = onDismiss)
        Spacer(Modifier.height(16.dp))
        Text("Nama grup", style = AppText.labelMd, color = c.onSurfaceMuted)
        Spacer(Modifier.height(6.dp))
        V2TextField(value = name, onValueChange = { name = it.take(30) }, placeholder = "Nama grup")
        Spacer(Modifier.height(14.dp))
        Text("Ikon", style = AppText.labelMd, color = c.onSurfaceMuted)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GroupIconChoices.forEach { (key, icon) ->
                val selected = key == iconKey
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) c.primary else c.surfaceContainerHigh)
                        .border(1.dp, if (selected) c.primary else c.outline, RoundedCornerShape(12.dp))
                        .clickable { iconKey = key },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = if (selected) c.onPrimary else c.onSurfaceMuted, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Batal", onClick = onDismiss, modifier = Modifier.weight(1f))
            PrimaryButton(
                "Simpan",
                onClick = { onSave(name.trim(), iconKey) },
                enabled = name.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Detail grup (3 varian: Website, Jaringan & Router, PC & Laptop Rumah). */
@Composable
fun V2GroupDetailScreen(
    onBack: () -> Unit,
    onAddMonitor: (groupId: Long) -> Unit,
    onMonitorClick: (Long) -> Unit,
    viewModel: V2GroupDetailViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showEdit by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }
    Box(Modifier.fillMaxSize()) {
        GroupDetailContent(
            state = state,
            onBack = onBack,
            onAddMonitor = { onAddMonitor(state.group?.id ?: -1L) },
            onMonitorClick = onMonitorClick,
            onEdit = { showEdit = true },
            onDelete = { showDelete = true },
        )
    }
    if (showEdit && state.group != null) {
        GroupEditModal(
            title = "Ubah nama & ikon",
            subtitle = state.group!!.name,
            initialName = state.group!!.name,
            initialIconKey = state.group!!.iconKey,
            onDismiss = { showEdit = false },
            onSave = { name, icon ->
                viewModel.updateGroup(name, icon)
                showEdit = false
            },
        )
    }
    if (showDelete && state.group != null) {
        ConfirmDialog(
            title = "Hapus grup?",
            message = "Grup \"${state.group!!.name}\" akan dihapus. Monitor di dalamnya tidak ikut terhapus dan bisa dipindahkan ke grup lain.",
            confirmText = "Ya, hapus",
            onConfirm = {
                showDelete = false
                viewModel.deleteGroup()
            },
            onDismiss = { showDelete = false },
        )
    }
}

private enum class GroupTemplate { WEBSITE, NETWORK, PC }

@Composable
internal fun GroupDetailContent(
    state: V2GroupDetailUiState,
    onBack: () -> Unit,
    onAddMonitor: () -> Unit,
    onMonitorClick: (Long) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val group = state.group
    val template = when {
        state.isPcGroup -> GroupTemplate.PC
        state.isNetworkGroup -> GroupTemplate.NETWORK
        else -> GroupTemplate.WEBSITE
    }
    val searchPlaceholder = when (template) {
        GroupTemplate.WEBSITE -> "Cari monitor di ${group?.name.orEmpty()}..."
        GroupTemplate.NETWORK -> "Cari router, switch, atau alamat IP..."
        GroupTemplate.PC -> "Cari PC, laptop, atau alamat IP lokal..."
    }
    var query by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        BackTopBar(
            title = group?.name ?: "Detail Grup",
            subtitle = group?.let { state.subtitle },
            onBack = onBack,
            actions = {
                IconBoxButton(Ic.Add, "Tambah monitor", onClick = onAddMonitor)
            },
        )
        if (state.isLoading) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 24.dp),
            ) {
                DetailSkeleton()
            }
        } else if (group == null) {
            Text(
                "Grup tidak ditemukan.",
                style = AppText.bodyMd,
                color = c.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(32.dp),
            )
        } else {
            val visible = state.items.filter {
                query.isBlank() ||
                    it.monitor.name.contains(query, ignoreCase = true) ||
                    it.monitor.target.contains(query, ignoreCase = true)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                V2TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = searchPlaceholder,
                    leadingIcon = Ic.Search,
                    minHeight = 44.dp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupStatBox(
                        label = if (template == GroupTemplate.PC) "Online" else "Normal",
                        value = state.normalCount,
                        color = c.statusNormal,
                        modifier = Modifier.weight(1f),
                    )
                    GroupStatBox(
                        label = "Lambat",
                        value = state.slowCount,
                        color = c.statusSlow,
                        modifier = Modifier.weight(1f),
                    )
                    GroupStatBox(
                        label = if (template == GroupTemplate.PC) "Offline" else "Down",
                        value = state.downCount,
                        color = c.statusDown,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (template != GroupTemplate.WEBSITE) {
                    val avg = state.averageResponseMs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surfaceContainer)
                            .border(1.dp, c.outline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (template == GroupTemplate.PC) "LAN / VPN" else "Rata-rata respons",
                            style = AppText.labelMd,
                            color = c.onSurfaceMuted,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            when {
                                avg == null -> "Belum ada data"
                                template == GroupTemplate.PC -> "Terhubung \u00b7 $avg ms"
                                else -> "$avg ms"
                            },
                            style = AppText.monoSm,
                            color = if (avg == null) c.onSurfaceMuted else c.statusNormal,
                        )
                    }
                }
                if (state.pausedCount > 0) {
                    Text(
                        "${state.pausedCount} monitor dijeda dan tidak ikut dicek.",
                        style = AppText.labelMd,
                        color = c.onSurfaceMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
                if (visible.isEmpty()) {
                    Text(
                        if (state.items.isEmpty()) "Belum ada monitor di grup ini. Tambahkan lewat tombol + di kanan atas."
                        else "Tidak ada monitor yang cocok dengan pencarian.",
                        style = AppText.bodyMd,
                        color = c.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp),
                    )
                } else {
                    visible.forEach { item ->
                        GroupMonitorCard(
                            item = item,
                            template = template,
                            onClick = { onMonitorClick(item.monitor.id) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Ubah grup",
                        style = AppText.labelMd,
                        color = c.onSurfaceMuted,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onEdit).padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                    Text("\u00b7", style = AppText.labelMd, color = c.onSurfaceMuted)
                    Text(
                        "Hapus grup",
                        style = AppText.labelMd,
                        color = c.statusDown,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onDelete).padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupStatBox(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    V2Card(modifier = modifier, radius = 16.dp, padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Column {
            Text(label, style = AppText.labelMd, color = c.onSurfaceMuted)
            Spacer(Modifier.height(2.dp))
            Text(value.toString(), style = AppText.titleLg, color = color)
        }
    }
}

@Composable
private fun GroupMonitorCard(
    item: HomeMonitorItem,
    template: GroupTemplate,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val monitor = item.monitor
    val isDown = item.status == MonitorDisplayStatus.DOWN
    val isPc = template == GroupTemplate.PC
    val icon = if (isPc) Ic.Computer else monitorIcon(monitor)
    V2Card(
        modifier = Modifier.fillMaxWidth(),
        background = if (isDown) c.errorContainer else c.surfaceContainer,
        border = if (isDown) c.errorBorder else c.outline,
        radius = 18.dp,
        padding = PaddingValues(14.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonitorIconTile(
                monitor = monitor,
                icon = icon,
                tint = if (isDown) c.statusDown else c.onSurfaceMuted,
                background = if (isDown) c.errorContainer else c.surfaceContainerHigh,
                border = if (isDown) c.errorBorder else c.outline,
                size = 44.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    monitor.name,
                    style = if (template == GroupTemplate.WEBSITE) AppText.monoMd else AppText.titleMd,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (template != GroupTemplate.WEBSITE) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (isPc) "${hostOfTarget(monitor.target)} \u00b7 LAN" else hostOfTarget(monitor.target),
                        style = AppText.monoSm,
                        color = c.onSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonitorStatusLine(
                        status = item.status,
                        summary = lastCheckSummary(monitor, item.lastErrorName),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(formatUptimeShort(item.uptime24h), style = AppText.monoSm, color = c.onSurface)
            Spacer(Modifier.width(6.dp))
            Icon(Ic.ChevronRight, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@ThemePreviews
@Composable
private fun GroupsPreview() {
    UpWatchTheme {
        GroupsContent(
            state = V2GroupsUiState(
                isLoading = false,
                cards = listOf(
                    GroupCardItem(Group(id = 1, name = "Website", iconKey = "language"), 12, 1, 1, 0),
                    GroupCardItem(Group(id = 2, name = "API", iconKey = "code"), 8, 0, 0, 0),
                    GroupCardItem(Group(id = 3, name = "PC & Laptop Rumah", iconKey = "computer"), 3, 0, 0, 0, isPcGroup = true, usesDeviceUnit = true),
                ),
                totalMonitors = 23,
                problemMonitors = 1,
            ),
            unreadCount = 0,
            onAddMonitor = {},
            onNotifications = {},
            onGroupClick = {},
            onAddGroup = {},
            onCheckAll = {},
        )
    }
}

@ThemePreviews
@Composable
private fun GroupDetailPreview() {
    val monitor = Monitor(
        id = 1,
        name = "api.example.com",
        type = MonitorType.HTTP,
        target = "https://api.example.com/health",
        currentStatus = com.upwatch.app.domain.model.MonitorStatus.UP,
        lastResponseTimeMs = 142,
        lastCheckedAt = System.currentTimeMillis(),
    )
    UpWatchTheme {
        GroupDetailContent(
            state = V2GroupDetailUiState(
                isLoading = false,
                group = Group(id = 1, name = "Website", iconKey = "language"),
                items = listOf(
                    HomeMonitorItem(monitor, MonitorDisplayStatus.UP, 99.9, emptyList()),
                ),
            ),
            onBack = {},
            onAddMonitor = {},
            onMonitorClick = {},
            onEdit = {},
            onDelete = {},
        )
    }
}
