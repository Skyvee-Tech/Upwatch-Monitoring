package com.upwatch.app.ui.v2.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.logic.SecurityDemo
import com.upwatch.app.domain.model.TrafficKind
import com.upwatch.app.domain.model.TrafficRange
import com.upwatch.app.domain.model.TrafficStreamRow
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.TrafficAnalysisUiState
import com.upwatch.app.ui.v2.V2TrafficAnalysisViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.LegendSwatch
import com.upwatch.app.ui.v2.kit.MicroLabel
import com.upwatch.app.ui.v2.kit.MonoHeadlineLg
import com.upwatch.app.ui.v2.kit.MonoLabel
import com.upwatch.app.ui.v2.kit.MonoTitleLg
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.RangeTabs
import com.upwatch.app.ui.v2.kit.SecuritySectionRow
import com.upwatch.app.ui.v2.kit.SecurityTextLink
import com.upwatch.app.ui.v2.kit.TrafficGlobe
import com.upwatch.app.ui.v2.kit.TrafficLiveChart
import com.upwatch.app.ui.v2.kit.TrafficProportionBar
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.attackLogIcon
import com.upwatch.app.ui.v2.kit.toneColor
import com.upwatch.app.ui.v2.kit.trafficKindColor

/** Analisis Trafik: komposisi pengunjung, monitor langsung, klasifikasi bot/AI, globe & GeoIP. */
@Composable
fun V2TrafficAnalysisScreen(
    host: String,
    onBack: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenLogs: () -> Unit,
    viewModel: V2TrafficAnalysisViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TrafficAnalysisContent(
        state = state,
        host = host,
        onBack = onBack,
        onOpenSecurity = onOpenSecurity,
        onOpenLogs = onOpenLogs,
        onRangeChange = viewModel::setRange,
        onToggleAiBlock = viewModel::toggleAiBlock,
        onMessageShown = viewModel::messageShown,
    )
}

@Composable
private fun TrafficAnalysisContent(
    state: TrafficAnalysisUiState,
    host: String,
    onBack: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenLogs: () -> Unit,
    onRangeChange: (TrafficRange) -> Unit,
    onToggleAiBlock: () -> Unit,
    onMessageShown: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val snackbar = remember { SnackbarHostState() }
    V2SnackbarEffect(state.message, snackbar, onMessageShown)

    val displayHost = host.ifBlank { "server" }
    val stats = if (state.demoActive) SecurityDemo.rangeStats[state.range] else null
    val live = if (state.demoActive) state.live else null

    Box(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.fillMaxSize()) {
            BackTopBar(
                title = "Analisis Trafik",
                onBack = onBack,
                subtitle = "$displayHost \u00b7 GeoIP, Bot & AI",
                titleStyle = AppText.titleMd,
                actions = {
                    IconBoxButton(Ic.Shield, "Keamanan Server", onOpenSecurity)
                },
            )
            if (state.isLoading) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.primary, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    RangeTabs(
                        options = TrafficRange.entries.map { it.label },
                        selectedIndex = state.range.ordinal,
                        onSelect = { onRangeChange(TrafficRange.entries[it]) },
                    )

                    if (stats == null || live == null) {
                        V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                            Text("Belum ada data trafik", style = AppText.titleMd, color = c.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Trafik $displayHost untuk rentang ini belum tercatat. Hubungkan penyedia keamanan di Integrasi Keamanan untuk mulai mengumpulkan data.",
                                style = AppText.bodyMd,
                                color = c.onSurfaceMuted,
                            )
                        }
                    } else {
                        // Kartu utama total permintaan & komposisi pengunjung
                        V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Ic.Analytics, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(16.dp))
                                    Text("Total Permintaan", style = AppText.labelLg, color = c.onSurfaceMuted)
                                }
                                Text("Diperbarui 1 mnt lalu", style = AppText.bodyMd, color = c.onSurfaceMuted)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(stats.total, style = MonoHeadlineLg, color = c.onSurface)
                                Text(
                                    stats.uniqueIps,
                                    style = AppText.monoSm,
                                    color = c.onSurfaceMuted,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            TrafficProportionBar(stats.humanPercent, stats.botPercent, stats.aiPercent)
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth()) {
                                LegendStat("Manusia", c.statusNormal, "${stats.humanPercent}%", Modifier.weight(1f))
                                LegendStat("Bot", c.statusSlow, "${stats.botPercent}%", Modifier.weight(1f))
                                LegendStat("AI Bot", c.statusDown, "${stats.aiPercent}%", Modifier.weight(1f))
                            }
                        }

                        // Monitor langsung
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecuritySectionRow("Monitor Langsung")
                            V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text("${live.rps}", style = MonoTitleLg, color = c.onSurface)
                                        Text(
                                            "req/dtk",
                                            style = AppText.labelSm,
                                            color = c.onSurfaceMuted,
                                            modifier = Modifier.padding(bottom = 3.dp),
                                        )
                                    }
                                    Text(
                                        "${live.activeConnections} koneksi aktif",
                                        style = AppText.monoSm,
                                        color = c.statusNormal,
                                        modifier = Modifier.padding(bottom = 3.dp),
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(c.background)
                                        .border(1.dp, c.outline, RoundedCornerShape(16.dp))
                                        .padding(12.dp),
                                ) {
                                    TrafficLiveChart(live.bars, Modifier.fillMaxWidth())
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(c.background)
                                        .border(1.dp, c.outline, RoundedCornerShape(16.dp))
                                        .height(IntrinsicSize.Min)
                                        .padding(vertical = 8.dp),
                                ) {
                                    TelemetryCell("RATA-RATA", "${live.averageRps}/dtk", c.onSurface, Modifier.weight(1f))
                                    Box(Modifier.width(1.dp).fillMaxHeight().background(c.outline))
                                    TelemetryCell("PUNCAK", "${live.peakRps}/dtk", c.onSurface, Modifier.weight(1f))
                                    Box(Modifier.width(1.dp).fillMaxHeight().background(c.outline))
                                    TelemetryCell("LATENSI", "${live.latencyMs} ms", c.statusNormal, Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(12.dp))
                                V2Divider()
                                live.stream.forEachIndexed { index, row ->
                                    if (index > 0) V2Divider()
                                    StreamRow(row, Modifier.padding(vertical = 8.dp))
                                }
                            }
                        }

                        // Klasifikasi pengunjung
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecuritySectionRow("Klasifikasi Pengunjung")
                            V2ListCard(modifier = Modifier.fillMaxWidth()) {
                                ClassRow(
                                    icon = Ic.Person,
                                    tint = c.statusNormal,
                                    background = c.surfaceContainerHigh,
                                    border = c.outline,
                                    title = "Pengunjung Manusia",
                                    subtitle = "Browser & aplikasi seluler",
                                ) {
                                    Text(stats.humanCount, style = AppText.monoSm, color = c.statusNormal)
                                }
                                V2Divider()
                                ClassRow(
                                    icon = Ic.SmartToy,
                                    tint = c.statusSlow,
                                    background = c.surfaceContainerHigh,
                                    border = c.outline,
                                    title = "Bot & Crawler Web",
                                    subtitle = "Googlebot, Bingbot, skrip",
                                ) {
                                    Text(stats.botCount, style = AppText.monoSm, color = c.statusSlow)
                                }
                                V2Divider()
                                ClassRow(
                                    icon = Ic.Psychology,
                                    tint = c.statusDown,
                                    background = c.errorContainer,
                                    border = c.errorBorder,
                                    title = "AI Scraper & LLM",
                                    subtitle = "GPTBot, ClaudeBot, CCBot",
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(stats.aiCount, style = AppText.monoSm, color = c.statusDown)
                                        if (state.aiBlocked) {
                                            Text("DIBLOKIR", style = MicroLabel, color = c.statusDown)
                                        }
                                    }
                                }
                            }
                        }

                        // Globe sebaran asal pengunjung
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecuritySectionRow("Sebaran Asal Pengunjung") {
                                Text("Global \u00b7 10 negara aktif", style = AppText.labelSm, color = c.onSurfaceMuted)
                            }
                            V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(c.background)
                                        .border(1.dp, c.outline, RoundedCornerShape(16.dp))
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    TrafficGlobe(origins = SecurityDemo.origins)
                                }
                                Spacer(Modifier.height(12.dp))
                                V2Divider()
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    GlobeLegend("Manusia", c.statusNormal)
                                    GlobeLegend("Bot", c.statusSlow)
                                    GlobeLegend("AI", c.statusDown)
                                }
                            }
                        }

                        // Negara asal IP
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecuritySectionRow("Negara Asal IP") {
                                Text("5 teratas", style = AppText.labelSm, color = c.onSurfaceMuted)
                            }
                            V2ListCard(modifier = Modifier.fillMaxWidth()) {
                                SecurityDemo.geoOriginRows.forEachIndexed { index, (code, name, _) ->
                                    if (index > 0) V2Divider()
                                    val value = stats.geoValues.getOrNull(index).orEmpty()
                                    val percent = stats.geoPercents.getOrNull(index) ?: 0
                                    // Warna tile & bar mengikuti Stitch: ID onSurface, SG/DE onSurfaceVariant, US statusSlow, NL+ onSurfaceVariant.
                                    val tileColor = when (index) {
                                        0, 1, 3 -> c.onSurface
                                        2 -> c.statusSlow
                                        else -> c.onSurfaceMuted
                                    }
                                    val barColor = when (index) {
                                        0 -> c.onSurface
                                        2 -> c.statusSlow
                                        else -> c.onSurfaceMuted
                                    }
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(28.dp)
                                                        .height(24.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(c.surfaceContainerHigh)
                                                        .border(1.dp, c.outline, RoundedCornerShape(8.dp)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(code, style = MonoLabel, color = tileColor, maxLines = 1)
                                                }
                                                Text(
                                                    name,
                                                    style = AppText.titleMd,
                                                    color = c.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(value, style = AppText.monoSm, color = c.onSurface, maxLines = 1)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(c.surfaceContainerHigh),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth((percent / 100f).coerceIn(0f, 1f))
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(barColor),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Deteksi pengunjung terbaru
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecuritySectionRow("Deteksi Pengunjung Terbaru") {
                                SecurityTextLink("Lihat Log", onClick = onOpenLogs)
                            }
                            V2ListCard(modifier = Modifier.fillMaxWidth()) {
                                SecurityDemo.recentDetections.forEachIndexed { index, detection ->
                                    if (index > 0) V2Divider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        attackLogIcon(detection.icon),
                                                        contentDescription = null,
                                                        tint = toneColor(detection.tone, c),
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        detection.label,
                                                        style = AppText.bodyMd.copy(fontWeight = FontWeight.Medium),
                                                        color = toneColor(detection.tone, c),
                                                        maxLines = 1,
                                                    )
                                                }
                                                Text(
                                                    detection.agent,
                                                    style = AppText.monoSm,
                                                    color = c.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                detection.origin,
                                                style = AppText.bodyMd,
                                                color = c.onSurfaceMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            detection.timeLabel,
                                            style = AppText.monoSm,
                                            color = c.onSurfaceMuted,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding()) {
                V2Divider()
                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    if (!state.aiBlocked) {
                        PrimaryButton(
                            text = "Blokir Akses AI",
                            onClick = onToggleAiBlock,
                            icon = Ic.Block,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.surfaceContainer)
                                .border(1.dp, c.outline, RoundedCornerShape(12.dp))
                                .clickable(onClick = onToggleAiBlock)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Ic.VerifiedUser, contentDescription = null, tint = c.onSurface, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Akses AI Diblokir \u00b7 Buka Blokir", style = AppText.labelLg, color = c.onSurface)
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

@Composable
private fun LegendStat(label: String, color: Color, percent: String, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            LegendSwatch(color)
            Text(label, style = AppText.labelSm, color = c.onSurfaceMuted, maxLines = 1)
        }
        Text(percent, style = AppText.monoSm, color = c.onSurface)
    }
}

@Composable
private fun TelemetryCell(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MicroLabel, color = c.onSurfaceMuted, maxLines = 1)
        Text(value, style = AppText.monoSm, color = valueColor, maxLines = 1)
    }
}

@Composable
private fun StreamRow(row: TrafficStreamRow, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    val event = row.event
    val kindLabel = when (event.kind) {
        TrafficKind.HUMAN -> "Manusia"
        TrafficKind.BOT -> "Bot"
        TrafficKind.AI -> "AI Bot"
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(kindLabel, style = AppText.labelSm, color = trafficKindColor(event.kind, c), maxLines = 1)
                Text(
                    event.ipLabel,
                    style = AppText.monoSm,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Text(
                event.endpoint,
                style = MonoLabel,
                color = c.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(event.code, style = MonoLabel, color = toneColor(event.codeTone, c))
            Text(row.ageLabel, style = MonoLabel, color = c.onSurfaceMuted)
        }
    }
}

@Composable
private fun ClassRow(
    icon: ImageVector,
    tint: Color,
    background: Color,
    border: Color,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(
            icon = icon,
            tint = tint,
            background = background,
            border = border,
            size = 40.dp,
            iconSize = 20.dp,
            radius = 12.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = AppText.titleMd, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = AppText.bodyMd, color = c.onSurfaceMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

@Composable
private fun GlobeLegend(label: String, color: Color) {
    val c = MaterialTheme.upWatchColors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = AppText.labelSm, color = c.onSurfaceMuted)
    }
}

private fun trafficPreviewState(): TrafficAnalysisUiState = TrafficAnalysisUiState(
    isLoading = false,
    demoActive = true,
    range = TrafficRange.DAY,
    aiBlocked = false,
    live = SecurityDemo.initialLiveSnapshot(),
)

@ThemePreviews
@Composable
private fun TrafficAnalysisPreview() {
    UpWatchTheme {
        TrafficAnalysisContent(
            state = trafficPreviewState(),
            host = "api.example.com",
            onBack = {},
            onOpenSecurity = {},
            onOpenLogs = {},
            onRangeChange = {},
            onToggleAiBlock = {},
            onMessageShown = {},
        )
    }
}
