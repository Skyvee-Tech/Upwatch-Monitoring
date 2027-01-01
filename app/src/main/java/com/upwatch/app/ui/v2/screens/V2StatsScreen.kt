package com.upwatch.app.ui.v2.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.StatsData
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.V2StatsViewModel
import com.upwatch.app.ui.v2.kit.AccentSegmented
import com.upwatch.app.ui.v2.kit.DonutChart
import com.upwatch.app.ui.v2.kit.HeatmapChart
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.LoadingCrossfade
import com.upwatch.app.ui.v2.kit.RootTopBar
import com.upwatch.app.ui.v2.kit.ScreenTitle
import com.upwatch.app.ui.v2.kit.StatsSkeleton
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2ProgressBar
import com.upwatch.app.ui.v2.kit.formatDurationCompact
import com.upwatch.app.ui.v2.kit.formatMsRounded
import com.upwatch.app.ui.v2.kit.formatPercent1
import com.upwatch.app.ui.v2.kit.formatUptimeShort
import com.upwatch.app.ui.v2.kit.rememberTabContentBottomPadding
import com.upwatch.app.ui.v2.kit.statusColor

private val StatRanges = listOf(MonitorRange.HOURS_24, MonitorRange.DAYS_7, MonitorRange.DAYS_30)

private fun rangePeriodLabel(range: MonitorRange): String = when (range) {
    MonitorRange.DAYS_30 -> "30 hari"
    MonitorRange.DAYS_7 -> "7 hari"
    else -> "24 jam"
}

private fun formatDowntime(ms: Long): String {
    val totalMinutes = ms / 60_000L
    return when {
        totalMinutes < 1 -> "<1 mnt"
        totalMinutes < 60 -> "$totalMinutes menit"
        else -> formatDurationCompact(ms)
    }
}

/** Tab Statistik: ringkasan, distribusi status, uptime per monitor, heatmap kegagalan, dan ranking. */
@Composable
fun V2StatsScreen(
    unreadCount: Int,
    onAdd: () -> Unit,
    onNotifications: () -> Unit,
    viewModel: V2StatsViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
            ScreenTitle("Statistik")
            val selectedRange = StatRanges.indexOf(state.range).coerceAtLeast(0)
            AccentSegmented(
                options = listOf("24J", "7H", "30H"),
                selectedIndex = selectedRange,
                onSelect = { viewModel.setRange(StatRanges[it]) },
            )
            val data = state.data
            LoadingCrossfade(
                loading = state.isLoading && data == null,
                skeleton = { StatsSkeleton() },
            ) {
                when {
                    data == null -> Text(
                        state.error?.let { "Gagal memuat statistik. Coba lagi." } ?: "Statistik belum tersedia.",
                        style = AppText.bodyMd,
                        color = c.onSurfaceMuted,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                    state.isEmpty -> Text(
                        "Belum ada monitor untuk dihitung. Tambahkan monitor terlebih dahulu.",
                        style = AppText.bodyMd,
                        color = c.onSurfaceMuted,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                    else -> StatsContent(data = data, downDurations = state.downDurations, range = state.range)
                }
            }
        }
    }
}

@Composable
private fun StatsContent(data: StatsData, downDurations: Map<Long, Long>, range: MonitorRange) {
    val c = MaterialTheme.upWatchColors
    val summary = data.summary

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatsSummaryCard("Uptime", formatPercent1(summary.overallUptimePercent), Modifier.weight(1f))
            StatsSummaryCard("Insiden", summary.totalIncidents.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatsSummaryCard("Rata-rata", formatMsRounded(summary.averageResponseMs), Modifier.weight(1f))
            StatsSummaryCard(
                "Downtime terlama",
                summary.longestDowntimeMs?.takeIf { it > 0L }?.let { formatDowntime(it) } ?: "-",
                Modifier.weight(1f),
            )
        }
    }

    // Distribusi status (donat + legenda).
    V2Card(padding = PaddingValues(16.dp)) {
        Text("Distribusi Status", style = AppText.titleMd, color = c.onSurface)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutChart(counts = data.statusCounts, modifier = Modifier.size(112.dp))
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                data.statusCounts.forEach { item ->
                    val color = when (item.status) {
                        MonitorDisplayStatus.UP -> c.statusNormal
                        MonitorDisplayStatus.DEGRADED -> c.statusSlow
                        MonitorDisplayStatus.DOWN -> c.statusDown
                        else -> c.statusPaused
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(color),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (item.status) {
                                MonitorDisplayStatus.UP -> "Normal"
                                MonitorDisplayStatus.DEGRADED -> "Lambat"
                                MonitorDisplayStatus.DOWN -> "Down"
                                else -> "Dijeda"
                            },
                            style = AppText.bodyMd,
                            color = c.onSurfaceMuted,
                            modifier = Modifier.weight(1f),
                        )
                        Text(item.count.toString(), style = AppText.monoSm, color = c.onSurface)
                    }
                }
                if (data.statusCounts.isEmpty()) {
                    Text("Belum ada monitor.", style = AppText.bodyMd, color = c.onSurfaceMuted)
                }
            }
        }
    }

    // Uptime per monitor (terendah dulu).
    V2Card(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Uptime per Monitor", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
            Text("Terendah dulu", style = AppText.labelSm, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.height(14.dp))
        if (data.uptimeBars.isEmpty()) {
            Text("Belum ada data uptime pada rentang ini.", style = AppText.bodyMd, color = c.onSurfaceMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                data.uptimeBars.forEach { bar ->
                    val pct = bar.uptimePercent
                    val barColor = when {
                        pct == null -> c.statusPaused
                        pct >= 99.5 -> c.statusNormal
                        pct >= 95.0 -> c.statusSlow
                        else -> c.statusDown
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                bar.monitorName,
                                style = AppText.monoSm,
                                color = c.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                formatUptimeShort(pct),
                                style = AppText.monoSm,
                                color = barColor,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        V2ProgressBar(
                            fraction = ((pct ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f),
                            color = barColor,
                            modifier = Modifier.fillMaxWidth(),
                            height = 8.dp,
                        )
                    }
                }
            }
        }
    }

    // Trafik, GeoIP & Bot/AI: belum ada sumber data tanpa integrasi keamanan terhubung.
    V2Card(padding = PaddingValues(16.dp)) {
        Text("Trafik, GeoIP & Bot/AI", style = AppText.titleMd, color = c.onSurface)
        Spacer(Modifier.height(6.dp))
        Text(
            "Belum ada data trafik. Hubungkan Cloudflare di Integrasi Keamanan untuk melihat analisis trafik.",
            style = AppText.bodyMd,
            color = c.onSurfaceMuted,
        )
    }

    // Heatmap pola kegagalan 7 hari x 24 jam.
    V2Card(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pola Kegagalan (7x24)", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
            Text("30 hari", style = AppText.labelSm, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.height(12.dp))
        HeatmapChart(data = data.heatmap, modifier = Modifier.fillMaxWidth())
        if (data.heatmap.totalFailures == 0) {
            Spacer(Modifier.height(8.dp))
            Text("Belum ada kegagalan tercatat dalam 30 hari terakhir.", style = AppText.labelMd, color = c.onSurfaceMuted)
        }
    }

    // 3 paling lambat.
    V2Card(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("3 Paling Lambat", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
            Text("Rata-rata respons", style = AppText.labelSm, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.height(8.dp))
        if (data.slowestRanking.isEmpty()) {
            Text("Belum ada data respons pada rentang ini.", style = AppText.bodyMd, color = c.onSurfaceMuted)
        } else {
            data.slowestRanking.forEachIndexed { index, item ->
                if (index > 0) V2Divider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${index + 1}", style = AppText.monoSm, color = c.onSurfaceMuted)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        item.monitorName,
                        style = AppText.monoSm,
                        color = c.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        formatMsRounded(item.averageMs),
                        style = AppText.monoMd,
                        color = if (item.averageMs >= 1000.0) c.statusSlow else c.onSurface,
                    )
                }
            }
        }
    }

    // 3 paling sering down.
    V2Card(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("3 Paling Sering Down", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
            Text(rangePeriodLabel(range), style = AppText.labelSm, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.height(8.dp))
        if (data.mostDownRanking.isEmpty()) {
            Text("Tidak ada insiden pada rentang ini.", style = AppText.bodyMd, color = c.onSurfaceMuted)
        } else {
            data.mostDownRanking.forEachIndexed { index, item ->
                if (index > 0) V2Divider()
                val duration = downDurations[item.monitorId] ?: 0L
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${index + 1}", style = AppText.monoSm, color = c.onSurfaceMuted)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        item.monitorName,
                        style = AppText.monoSm,
                        color = c.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "${item.incidentCount}x \u00b7 ${formatDurationCompact(duration)}",
                        style = AppText.monoSm,
                        color = if (index == 0) c.statusDown else c.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsSummaryCard(label: String, value: String, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    V2Card(modifier = modifier, padding = PaddingValues(16.dp)) {
        Text(label, style = AppText.labelMd, color = c.onSurfaceMuted)
        Spacer(Modifier.height(6.dp))
        Text(
            value,
            style = AppText.monoMd.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
            color = c.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
