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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.logic.IntervalOptionsLogic
import com.upwatch.app.domain.logic.SslHealth
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.DeviceKind
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.domain.model.displayStatus
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.V2MonitorDetailViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.ConfirmDialog
import com.upwatch.app.ui.v2.kit.DetailSkeleton
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.InlineStatus
import com.upwatch.app.ui.v2.kit.OutlineBadge
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.RangeTabs
import com.upwatch.app.ui.v2.kit.StatusTimeline
import com.upwatch.app.ui.v2.kit.StatusBadge
import com.upwatch.app.ui.v2.kit.UptimeStrip
import com.upwatch.app.ui.v2.kit.ResponseChart
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2DropdownMenu
import com.upwatch.app.ui.v2.kit.V2MenuItem
import com.upwatch.app.ui.v2.kit.checkFailedSummary
import com.upwatch.app.ui.v2.kit.errorLabel
import com.upwatch.app.ui.v2.kit.formatClock
import com.upwatch.app.ui.v2.kit.formatDurationCompact
import com.upwatch.app.ui.v2.kit.formatMsRounded
import com.upwatch.app.ui.v2.kit.formatOnlineDuration
import com.upwatch.app.ui.v2.kit.formatPercent1
import com.upwatch.app.ui.v2.kit.formatPercentId
import com.upwatch.app.ui.v2.kit.formatResponseCompact
import com.upwatch.app.ui.v2.kit.formatShortDateId
import com.upwatch.app.ui.v2.kit.formatSslDate
import com.upwatch.app.ui.v2.kit.formatUptimeShort
import com.upwatch.app.ui.v2.kit.protocolLabel
import com.upwatch.app.ui.v2.kit.relativeText
import com.upwatch.app.ui.v2.kit.sslStatus
import com.upwatch.app.ui.v2.kit.statusColor
import com.upwatch.app.ui.v2.kit.statusIcon
import com.upwatch.app.ui.v2.rangeAgoLabel
import com.upwatch.app.ui.v2.rangeLongLabel
import com.upwatch.app.ui.v2.rangeShortLabel
import com.upwatch.app.ui.v2.hostOfTarget
import com.upwatch.app.ui.v2.portOfTarget
import java.time.Instant
import java.time.ZoneId

private enum class DetailTemplate { WEBSITE, ROUTER, PC }

private fun templateOf(monitor: Monitor): DetailTemplate = when {
    monitor.type == MonitorType.HTTP -> DetailTemplate.WEBSITE
    monitor.deviceKind == DeviceKind.HOME_DEVICE -> DetailTemplate.PC
    else -> DetailTemplate.ROUTER
}

/** Target ringkas untuk subjudul: tanpa skema, tetap menyertakan path. */
private fun targetShortLabel(target: String): String {
    val stripped = target.substringAfter("://", target).substringBefore('?').substringBefore('#')
    return stripped.ifBlank { target }
}

/**
 * Detail Monitor dengan 3 template (Website/API, Router/Jaringan, PC/Perangkat rumah).
 * Aksi footer "Cek Sekarang"; menu overflow untuk Jeda, Ubah, Hapus.
 */
@Composable
fun V2MonitorDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenDns: (String) -> Unit,
    onOpenTraceroute: (String) -> Unit,
    onOpenGlobal: (String) -> Unit,
    onOpenSecurity: (String) -> Unit,
    onOpenTraffic: (String) -> Unit,
    viewModel: V2MonitorDetailViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val monitor = state.monitor
    var menuOpen by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    Box(Modifier.fillMaxSize()) {
        if (monitor == null) {
            Column(Modifier.fillMaxSize()) {
                BackTopBar(title = "Detail Monitor", onBack = onBack)
                if (state.isLoading) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(top = 8.dp, bottom = 24.dp),
                    ) {
                        DetailSkeleton()
                    }
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Monitor tidak ditemukan.", style = AppText.bodyMd, color = c.onSurfaceMuted)
                    }
                }
            }
        } else {
            val now = System.currentTimeMillis()
            val template = templateOf(monitor)
            val status = monitor.displayStatus()
            val intervalText = "Interval ${IntervalOptionsLogic.shortLabel(monitor.intervalSeconds)}"
            val subtitle = when (template) {
                DetailTemplate.WEBSITE -> "${targetShortLabel(monitor.target)} \u00b7 $intervalText"
                else -> "${monitor.target} \u00b7 TCP \u00b7 $intervalText"
            }
            Column(Modifier.fillMaxSize()) {
                BackTopBar(
                    title = monitor.name,
                    onBack = onBack,
                    subtitle = subtitle,
                    actions = {
                        Box {
                            IconBoxButton(Ic.MoreVert, "Opsi monitor", onClick = { menuOpen = true })
                            V2DropdownMenu(expanded = menuOpen, onDismiss = { menuOpen = false }) {
                                V2MenuItem(
                                    text = if (monitor.isActive) "Jeda" else "Lanjutkan",
                                    icon = if (monitor.isActive) Ic.PauseCircle else Ic.PlayArrow,
                                    onClick = {
                                        menuOpen = false
                                        viewModel.toggleActive()
                                    },
                                )
                                V2MenuItem("Ubah", Ic.Edit, onClick = {
                                    menuOpen = false
                                    onEdit(monitor.id)
                                })
                                V2MenuItem("Hapus", Ic.Delete, onClick = {
                                    menuOpen = false
                                    showDelete = true
                                }, tint = c.statusDown)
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
                    HeroCard(
                        monitor = monitor,
                        state = state,
                        template = template,
                        status = status,
                        now = now,
                        onOpenGlobal = { onOpenGlobal(monitor.target) },
                        onOpenSecurity = { onOpenSecurity(hostOfTarget(monitor.target)) },
                        onOpenTraffic = { onOpenTraffic(hostOfTarget(monitor.target)) },
                    )
                    val selectedRangeIndex = com.upwatch.app.ui.v2.DetailRanges.indexOf(state.range).coerceAtLeast(0)
                    RangeTabs(
                        options = com.upwatch.app.ui.v2.DetailRanges.map { rangeShortLabel(it) },
                        selectedIndex = selectedRangeIndex,
                        onSelect = { viewModel.setRange(com.upwatch.app.ui.v2.DetailRanges[it]) },
                    )
                    when (template) {
                        DetailTemplate.WEBSITE -> WebsiteDetailBody(
                            monitor = monitor,
                            state = state,
                            now = now,
                            onOpenDns = { onOpenDns(hostOfTarget(monitor.target)) },
                            onOpenTraceroute = { onOpenTraceroute(hostOfTarget(monitor.target)) },
                        )
                        DetailTemplate.ROUTER -> RouterDetailBody(
                            monitor = monitor,
                            state = state,
                            onOpenDns = { onOpenDns(hostOfTarget(monitor.target)) },
                            onOpenTraceroute = { onOpenTraceroute(hostOfTarget(monitor.target)) },
                        )
                        DetailTemplate.PC -> PcDetailBody(monitor = monitor, state = state)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface)
                        .navigationBarsPadding(),
                ) {
                    V2Divider()
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        PrimaryButton(
                            text = if (state.isChecking) "Mengecek..." else "Cek Sekarang",
                            onClick = viewModel::checkNow,
                            enabled = !state.isChecking,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (showDelete && monitor != null) {
        ConfirmDialog(
            title = "Hapus monitor?",
            message = "Monitor \"${monitor.name}\" beserta seluruh riwayat pengecekannya akan dihapus permanen. Tindakan ini tidak bisa dibatalkan.",
            confirmText = "Ya, hapus",
            onConfirm = {
                showDelete = false
                viewModel.delete()
            },
            onDismiss = { showDelete = false },
        )
    }
}

@Composable
private fun HeroCard(
    monitor: Monitor,
    state: com.upwatch.app.ui.v2.V2MonitorDetailUiState,
    template: DetailTemplate,
    status: MonitorDisplayStatus,
    now: Long,
    onOpenGlobal: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenTraffic: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val checkedText = monitor.lastCheckedAt?.let { "Dicek ${relativeText(it, now)}" } ?: "Belum dicek"
    V2Card(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (template == DetailTemplate.PC) {
                val label = when (status) {
                    MonitorDisplayStatus.UP -> "Aktif (Online)"
                    MonitorDisplayStatus.DOWN -> "Offline"
                    else -> com.upwatch.app.ui.v2.kit.monitorDisplayLabel(status)
                }
                OutlineBadge(
                    text = label,
                    color = statusColor(status),
                    icon = if (status == MonitorDisplayStatus.DOWN) Ic.Warning else Ic.CheckCircle,
                )
            } else {
                StatusBadge(status)
            }
            Spacer(Modifier.weight(1f))
            Text(checkedText, style = AppText.bodyMd, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.height(12.dp))
        if (template == DetailTemplate.PC) {
            // Durasi online 24 jam ditampilkan besar; uptime persentase di kanan (data nyata dari cek TCP).
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = state.onlineDuration24hMs?.let { formatOnlineDuration(it) } ?: "-",
                    style = AppText.monoMd.copy(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
                    color = c.onSurface,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Aktif hari ini \u00b7 ${formatPercentId(state.uptime24h)}",
                    style = AppText.monoXs,
                    color = c.onSurfaceMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
        } else {
            val heroValue = if (status == MonitorDisplayStatus.UNKNOWN || status == MonitorDisplayStatus.PAUSED) "-" else formatResponseCompact(monitor.lastResponseTimeMs)
            val heroSub = when (template) {
                DetailTemplate.WEBSITE -> when (status) {
                    MonitorDisplayStatus.DOWN -> errorLabel(state.lastErrorName)
                    MonitorDisplayStatus.PAUSED -> "Dijeda"
                    MonitorDisplayStatus.UNKNOWN -> "Belum dicek"
                    else -> {
                        val code = state.lastStatusCode?.let { "HTTP $it" } ?: "HTTP -"
                        val proto = monitor.sslProtocol?.takeIf { it.isNotBlank() }?.let { " \u00b7 ${protocolLabel(it)}" } ?: ""
                        code + proto
                    }
                }
                else -> {
                    val port = portOfTarget(monitor) ?: "-"
                    when (status) {
                        MonitorDisplayStatus.DOWN -> "TCP :$port \u00b7 Gagal"
                        MonitorDisplayStatus.PAUSED -> "Dijeda"
                        MonitorDisplayStatus.UNKNOWN -> "Belum dicek"
                        else -> "TCP :$port \u00b7 Terbuka"
                    }
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = heroValue,
                    style = AppText.monoMd.copy(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
                    color = c.onSurface,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = heroSub,
                    style = AppText.monoSm,
                    color = c.onSurfaceMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (template == DetailTemplate.WEBSITE) {
            Spacer(Modifier.height(12.dp))
            V2Divider()
            QuickHeroRow(Ic.Public, "Cek status global (down untuk semua?)", onOpenGlobal)
            V2Divider()
            QuickHeroRow(Ic.Shield, "Keamanan server (Cloudflare & WAF)", onOpenSecurity)
            V2Divider()
            QuickHeroRow(Ic.Analytics, "Analisis trafik (Negara, Bot & AI)", onOpenTraffic)
        }
    }
}

@Composable
private fun QuickHeroRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            style = AppText.bodyMd,
            color = c.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Icon(Ic.ChevronRight, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun WebsiteDetailBody(
    monitor: Monitor,
    state: com.upwatch.app.ui.v2.V2MonitorDetailUiState,
    now: Long,
    onOpenDns: () -> Unit,
    onOpenTraceroute: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val stats = state.stats

    // Kartu grafik waktu respons + strip 60 pengecekan terakhir.
    V2Card(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Waktu Respons", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
            Text("Ambang ${monitor.slowThresholdMs} ms", style = AppText.labelMd, color = c.statusSlow)
        }
        Spacer(Modifier.height(12.dp))
        ResponseChart(
            series = state.series,
            thresholdMs = monitor.slowThresholdMs,
            modifier = Modifier.fillMaxWidth().height(120.dp),
        )
        Spacer(Modifier.height(12.dp))
        V2Divider()
        Spacer(Modifier.height(10.dp))
        UptimeStrip(series = state.series, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(rangeAgoLabel(state.range), style = AppText.labelSm, color = c.onSurfaceMuted)
            Text("Sekarang", style = AppText.labelSm, color = c.onSurfaceMuted)
        }
    }

    // Grid statistik 2x2 dalam satu kartu bergaris pemisah.
    V2Card(padding = PaddingValues(0.dp)) {
        Row(Modifier.fillMaxWidth()) {
            StatCell(
                label = "Uptime (${rangeShortLabel(state.range)})",
                value = formatPercentId(state.uptimePercent),
                valueColor = c.statusNormal,
                big = true,
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(1.dp).height(74.dp).background(c.outline))
            StatCell(
                label = "Rata-rata",
                value = formatMsRounded(stats?.averageMs),
                big = true,
                modifier = Modifier.weight(1f),
            )
        }
        V2Divider()
        Row(Modifier.fillMaxWidth()) {
            StatCell(
                label = "Min / Maks",
                value = if (stats != null) "${stats.minMs} / ${stats.maxMs} ms" else "-",
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(1.dp).height(64.dp).background(c.outline))
            StatCell(
                label = "Persentil P95",
                value = stats?.let { "${it.p95Ms} ms" } ?: "-",
                modifier = Modifier.weight(1f),
            )
        }
    }

    // Insiden terbaru pada rentang aktif (ditampilkan sebelum sertifikat sesuai desain).
    DetailSectionHeader("Insiden Terbaru", "${state.incidents.size} kejadian")
    V2ListCard {
        if (state.incidents.isEmpty()) {
            Text(
                "Tidak ada insiden pada rentang ini.",
                style = AppText.bodyMd,
                color = c.onSurfaceMuted,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            state.incidents.forEachIndexed { index, incident ->
                if (index > 0) V2Divider()
                IncidentRow(incident)
            }
        }
    }

    // Sertifikat SSL/TLS hanya relevan untuk target HTTPS.
    if (monitor.isHttps) {
        val ssl = sslStatus(monitor, now)
        DetailSectionHeader("Sertifikat SSL/TLS")
        if (ssl == null) {
            V2Card(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(Ic.Lock)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Belum ada data sertifikat", style = AppText.titleMd, color = c.onSurface)
                        Text("Jalankan Cek Sekarang untuk membaca sertifikat.", style = AppText.bodyMd, color = c.onSurfaceMuted)
                    }
                }
            }
        } else {
            val (health, daysLeft, title) = ssl
            val sslColor = when (health) {
                SslHealth.VALID -> c.statusNormal
                SslHealth.EXPIRING -> c.statusSlow
                SslHealth.EXPIRED -> c.statusDown
            }
            val badgeText = when (health) {
                SslHealth.VALID -> "SSL Valid"
                SslHealth.EXPIRING -> "SSL Akan Berakhir"
                SslHealth.EXPIRED -> "SSL Kedaluwarsa"
            }
            val badgeIcon = if (health == SslHealth.VALID) Ic.VerifiedUser else Ic.Warning
            val shortHealth = when (health) {
                SslHealth.VALID -> "Valid"
                SslHealth.EXPIRING -> "Akan berakhir"
                SslHealth.EXPIRED -> "Kedaluwarsa"
            }
            V2Card(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = Ic.Lock, tint = sslColor)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, style = AppText.titleMd, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            monitor.sslIssuer ?: "-",
                            style = AppText.bodyMd,
                            color = c.onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlineBadge(text = badgeText, color = sslColor, icon = badgeIcon)
                }
                Spacer(Modifier.height(12.dp))
                V2Divider()
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    SslField("Berlaku sampai", monitor.sslNotAfter?.let { formatSslDate(it) } ?: "-", Modifier.weight(1f))
                    SslField("Sisa hari", "$daysLeft hari", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    SslField("Penerbit", monitor.sslIssuer ?: "-", Modifier.weight(1f))
                    SslField("Status", "$shortHealth \u00b7 ${protocolLabel(monitor.sslProtocol)}", Modifier.weight(1f))
                }
            }
        }
    }

    // Alat diagnostik (Cek DNS, Traceroute). Cek global, keamanan, & trafik ada di kartu hero.
    DetailSectionHeader("Alat Diagnostik")
    V2ListCard {
        DiagnosticRow(
            icon = Ic.Dns,
            title = "Cek DNS",
            subtitle = "A \u00b7 AAAA \u00b7 CNAME \u00b7 MX \u00b7 TXT via Cloudflare & Google",
            onClick = onOpenDns,
        )
        V2Divider()
        DiagnosticRow(
            icon = Ic.Route,
            title = "Traceroute",
            subtitle = "Jalur paket ke ${hostOfTarget(monitor.target)}",
            badge = "Eksperimental",
            onClick = onOpenTraceroute,
        )
    }

    // Riwayat cek terbaru (4 terakhir).
    DetailSectionHeader("Riwayat Cek Terbaru", "${state.recentChecks.size} terbaru")
    V2ListCard {
        if (state.recentChecks.isEmpty()) {
            Text(
                "Belum ada riwayat pengecekan.",
                style = AppText.bodyMd,
                color = c.onSurfaceMuted,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            state.recentChecks.forEachIndexed { index, result ->
                if (index > 0) V2Divider()
                WebsiteCheckRow(result = result, slowThresholdMs = monitor.slowThresholdMs)
            }
        }
    }
}

@Composable
private fun RouterDetailBody(
    monitor: Monitor,
    state: com.upwatch.app.ui.v2.V2MonitorDetailUiState,
    onOpenDns: () -> Unit,
    onOpenTraceroute: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val stats = state.stats
    val host = hostOfTarget(monitor.target)
    val port = portOfTarget(monitor) ?: "-"

    // Kartu grafik latensi TCP.
    V2Card(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Latensi (TCP)", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
            Text("Ambang ${monitor.slowThresholdMs} ms", style = AppText.labelMd, color = c.statusSlow)
        }
        Spacer(Modifier.height(12.dp))
        ResponseChart(
            series = state.series,
            thresholdMs = monitor.slowThresholdMs,
            modifier = Modifier.fillMaxWidth().height(120.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("00.00", "08.00", "16.00", "Sekarang").forEach { label ->
                Text(label, style = AppText.labelSmNum, color = c.onSurfaceMuted)
            }
        }
    }

    // Statistik 2x2; metrik ICMP (packet loss/jitter/hop) tidak tersedia untuk monitor TCP.
    val failPercent = state.uptimePercent?.let { (100.0 - it).coerceAtLeast(0.0) }
    V2Card(padding = PaddingValues(0.dp)) {
        Row(Modifier.fillMaxWidth()) {
            StatCell(
                label = "Rata-rata (${rangeShortLabel(state.range)})",
                value = formatMsRounded(stats?.averageMs),
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(1.dp).height(76.dp).background(c.outline))
            StatCell(
                label = "Koneksi Gagal",
                value = formatPercent1(failPercent),
                valueColor = if (failPercent != null && failPercent > 0.05) c.statusDown else c.statusNormal,
                modifier = Modifier.weight(1f),
            )
        }
        V2Divider()
        Row(Modifier.fillMaxWidth()) {
            StatCell(
                label = "Min / Maks",
                value = if (stats != null) "${stats.minMs} / ${stats.maxMs} ms" else "-",
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(1.dp).height(64.dp).background(c.outline))
            StatCell(
                label = "Uptime",
                value = formatPercent1(state.uptimePercent),
                valueColor = c.statusNormal,
                modifier = Modifier.weight(1f),
            )
        }
    }
    Text(
        "Monitor TCP mengukur waktu buka koneksi. Packet loss, jitter, dan hop ICMP tidak tersedia.",
        style = AppText.labelSm,
        color = c.onSurfaceMuted,
        modifier = Modifier.padding(horizontal = 4.dp),
    )

    // Info perangkat & jalur.
    DetailSectionHeader("Info Perangkat & Jalur")
    V2ListCard {
        DetailInfoRow("Alamat IP / Gateway", host)
        V2Divider()
        DetailInfoRow("Port TCP", ":$port")
        V2Divider()
        DetailInfoRow("Protokol", "TCP Connect")
        V2Divider()
        DetailInfoRow("Grup", state.groupName ?: "-", mono = false)
        V2Divider()
        DetailInfoRow("Interval", IntervalOptionsLogic.shortLabel(monitor.intervalSeconds))
        V2Divider()
        DetailInfoRow(
            label = "RTT terakhir",
            value = formatResponseCompact(monitor.lastResponseTimeMs),
            valueColor = if (monitor.displayStatus() == MonitorDisplayStatus.UP) c.statusNormal else null,
        )
    }

    DetailSectionHeader("Diagnostik")
    V2ListCard {
        DiagnosticRow(
            icon = Ic.Dns,
            title = "Cek DNS",
            subtitle = "Cek record DNS untuk $host",
            onClick = onOpenDns,
        )
        V2Divider()
        DiagnosticRow(
            icon = Ic.Route,
            title = "Traceroute",
            subtitle = "Lihat jalur paket ke $host",
            badge = "Eksperimental",
            onClick = onOpenTraceroute,
        )
    }

    // Riwayat koneksi terbaru.
    DetailSectionHeader("Riwayat Koneksi", "${state.recentChecks.size} terbaru")
    V2ListCard {
        if (state.recentChecks.isEmpty()) {
            Text(
                "Belum ada riwayat pengecekan.",
                style = AppText.bodyMd,
                color = c.onSurfaceMuted,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            state.recentChecks.forEachIndexed { index, result ->
                if (index > 0) V2Divider()
                val ok = result.isSuccess
                val color = if (ok) c.statusNormal else c.statusDown
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${formatClock(result.timestamp)} WIB", style = AppText.monoSm, color = c.onSurfaceMuted)
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        imageVector = if (ok) Ic.CheckCircle else Ic.Warning,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (ok) "${formatResponseCompact(result.responseTimeMs)} \u00b7 Terbuka" else checkFailedSummary(result),
                        style = AppText.monoSm,
                        color = if (ok) c.onSurface else c.statusDown,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PcDetailBody(
    monitor: Monitor,
    state: com.upwatch.app.ui.v2.V2MonitorDetailUiState,
) {
    val c = MaterialTheme.upWatchColors
    val host = hostOfTarget(monitor.target)
    val port = portOfTarget(monitor) ?: "-"

    // Metrik agent PC belum ada; hanya latensi TCP yang nyata. Kartu tetap ditampilkan jujur.
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PcMetricCard("CPU \u00b7 Suhu", "Tidak tersedia", Modifier.weight(1f))
        PcMetricCard("Memori (RAM)", "Tidak tersedia", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PcMetricCard("Penyimpanan (C:)", "Tidak tersedia", Modifier.weight(1f))
        PcMetricCard(
            "Latensi LAN",
            formatResponseCompact(monitor.lastResponseTimeMs),
            Modifier.weight(1f),
            valueColor = if (monitor.displayStatus() == MonitorDisplayStatus.UP) c.statusNormal else null,
        )
    }
    Text(
        "CPU, suhu, RAM, dan penyimpanan butuh agen UpWatch di PC. Latensi LAN diukur dari koneksi TCP.",
        style = AppText.labelSm,
        color = c.onSurfaceMuted,
        modifier = Modifier.padding(horizontal = 4.dp),
    )

    // Kartu timeline online/offline.
    V2Card(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Aktivitas Online/Offline", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Ic.Schedule, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(rangeLongLabel(state.range), style = AppText.labelSm, color = c.onSurfaceMuted)
            }
        }
        Spacer(Modifier.height(12.dp))
        StatusTimeline(series = state.series, modifier = Modifier.fillMaxWidth(), blocks = 24)
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(rangeAgoLabel(state.range), style = AppText.labelSm, color = c.onSurfaceMuted)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(c.onSurfaceMuted.copy(alpha = 0.45f)),
                )
                Spacer(Modifier.width(4.dp))
                Text("Online", style = AppText.labelSm, color = c.onSurfaceMuted)
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(c.statusDown),
                )
                Spacer(Modifier.width(4.dp))
                Text("Offline", style = AppText.labelSm, color = c.onSurfaceMuted)
            }
            Spacer(Modifier.weight(1f))
            Text("Sekarang", style = AppText.labelSm, color = c.onSurfaceMuted)
        }
    }

    // Info perangkat & jaringan rumah.
    DetailSectionHeader("Info Perangkat & Jaringan")
    V2ListCard {
        DetailInfoRow("Alamat IP Lokal", host)
        V2Divider()
        DetailInfoRow("Port TCP", ":$port")
        V2Divider()
        DetailInfoRow("Grup", state.groupName ?: "-", mono = false)
        V2Divider()
        DetailInfoRow("Interval", IntervalOptionsLogic.shortLabel(monitor.intervalSeconds))
        V2Divider()
        DetailInfoRow("Wake-on-LAN", "Belum tersedia", valueColor = c.onSurfaceMuted)
    }

    // Riwayat daya & status terbaru.
    DetailSectionHeader("Riwayat Daya & Status", "${state.recentChecks.size} terbaru")
    V2ListCard {
        if (state.recentChecks.isEmpty()) {
            Text(
                "Belum ada riwayat pengecekan.",
                style = AppText.bodyMd,
                color = c.onSurfaceMuted,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            state.recentChecks.forEachIndexed { index, result ->
                if (index > 0) V2Divider()
                val ok = result.isSuccess
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(formatClock(result.timestamp), style = AppText.monoSm, color = c.onSurfaceMuted)
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        imageVector = if (ok) Ic.CheckCircle else Ic.Warning,
                        contentDescription = null,
                        tint = if (ok) c.statusNormal else c.statusDown,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (ok) "Online" else "Offline",
                        style = AppText.bodyMd,
                        color = if (ok) c.statusNormal else c.statusDown,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (ok) formatResponseCompact(result.responseTimeMs) else checkFailedSummary(result),
                        style = AppText.monoSm,
                        color = c.onSurfaceMuted,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Komponen kecil khusus layar detail
// ---------------------------------------------------------------------------

@Composable
private fun PcMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    V2Card(modifier = modifier, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Text(label, style = AppText.labelSm, color = c.onSurfaceMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = AppText.monoMd.copy(fontWeight = FontWeight.Bold),
            color = valueColor ?: c.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DetailSectionHeader(title: String, trailing: String? = null) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = AppText.labelMd, color = c.onSurfaceMuted)
        if (trailing != null) {
            Text(trailing, style = AppText.labelSmNum, color = c.onSurfaceMuted)
        }
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
    big: Boolean = false,
) {
    val c = MaterialTheme.upWatchColors
    Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(label, style = AppText.labelSm, color = c.onSurfaceMuted)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = if (big) AppText.monoMd.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold) else AppText.monoMd,
            color = valueColor ?: c.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SslField(label: String, value: String, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    Column(modifier = modifier) {
        Text(label, style = AppText.labelSm, color = c.onSurfaceMuted)
        Spacer(Modifier.height(2.dp))
        Text(value, style = AppText.monoSm, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DiagnosticRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    badge: String? = null,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon = icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = AppText.titleMd, color = c.onSurface, maxLines = 1)
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    OutlineBadge(text = badge, color = c.onSurfaceMuted)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = AppText.bodyMd, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.width(8.dp))
        Icon(Ic.ChevronRight, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    mono: Boolean = true,
    valueColor: Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppText.bodyMd, color = c.onSurfaceMuted, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = if (mono) AppText.monoSm else AppText.bodyMd,
            color = valueColor ?: c.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun IncidentRow(incident: Incident) {
    val c = MaterialTheme.upWatchColors
    val duration = incident.endedAt?.let { (it - incident.startedAt).coerceAtLeast(0L) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Ic.Warning, contentDescription = null, tint = c.statusDown, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    "Down",
                    style = AppText.bodyMd.copy(fontWeight = FontWeight.Medium),
                    color = c.statusDown,
                )
                Spacer(Modifier.width(8.dp))
                Text(errorLabel(incident.reason), style = AppText.titleMd, color = c.onSurface)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${formatShortDateId(incident.startedAt)}, ${formatClock(incident.startedAt)}",
                style = AppText.bodyMd,
                color = c.onSurfaceMuted,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = duration?.let { formatDurationCompact(it) } ?: "Berlangsung",
            style = AppText.monoSm,
            color = c.onSurfaceMuted,
        )
    }
}

@Composable
private fun WebsiteCheckRow(result: CheckResult, slowThresholdMs: Int) {
    val c = MaterialTheme.upWatchColors
    val slow = result.isSuccess && result.responseTimeMs != null && result.responseTimeMs >= slowThresholdMs
    val status = when {
        !result.isSuccess -> MonitorDisplayStatus.DOWN
        slow -> MonitorDisplayStatus.DEGRADED
        else -> MonitorDisplayStatus.UP
    }
    val summary = when {
        !result.isSuccess -> checkFailedSummary(result)
        result.statusCode != null -> "${formatResponseCompact(result.responseTimeMs)} \u00b7 HTTP ${result.statusCode}"
        else -> "${formatResponseCompact(result.responseTimeMs)} \u00b7 Terbuka"
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(formatClock(result.timestamp), style = AppText.monoSm, color = c.onSurfaceMuted)
        Spacer(Modifier.width(12.dp))
        InlineStatus(status = status, iconSize = 14.dp)
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(
            text = summary,
            style = AppText.monoSm,
            color = when (status) {
                MonitorDisplayStatus.DOWN -> c.statusDown
                MonitorDisplayStatus.DEGRADED -> c.statusSlow
                else -> c.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
