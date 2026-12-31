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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.logic.SecurityDemo
import com.upwatch.app.domain.logic.SecurityLogic
import com.upwatch.app.domain.model.GeoRule
import com.upwatch.app.domain.model.SecurityConfig
import com.upwatch.app.domain.model.SecurityProvider
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.SecurityServerUiState
import com.upwatch.app.ui.v2.V2SecurityServerViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.LegendSwatch
import com.upwatch.app.ui.v2.kit.MonoHeadlineLg
import com.upwatch.app.ui.v2.kit.MonoLabel
import com.upwatch.app.ui.v2.kit.MonoTitleLg
import com.upwatch.app.ui.v2.kit.MonoTitleMd
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecuritySectionRow
import com.upwatch.app.ui.v2.kit.SecurityTextLink
import com.upwatch.app.ui.v2.kit.ThreatActivityChart
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2Switch
import com.upwatch.app.ui.v2.kit.attackLogIcon
import com.upwatch.app.ui.v2.kit.toneColor

/** Keamanan Server: ringkasan mitigasi, metrik, grafik serangan, GeoIP, dan log ringkas. */
@Composable
fun V2SecurityServerScreen(
    host: String,
    onBack: () -> Unit,
    onOpenIntegration: () -> Unit,
    onOpenTraffic: () -> Unit,
    onOpenLogs: () -> Unit,
    viewModel: V2SecurityServerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SecurityServerContent(
        state = state,
        host = host,
        onBack = onBack,
        onOpenIntegration = onOpenIntegration,
        onOpenTraffic = onOpenTraffic,
        onOpenLogs = onOpenLogs,
        onSelectProvider = viewModel::selectProvider,
        onUnderAttack = viewModel::setUnderAttackMode,
        onAiBlock = viewModel::setBlockAiScrapers,
        onCycleGeo = viewModel::cycleGeoRule,
        onPull = viewModel::pullData,
        onMessageShown = viewModel::messageShown,
    )
}

@Composable
private fun SecurityServerContent(
    state: SecurityServerUiState,
    host: String,
    onBack: () -> Unit,
    onOpenIntegration: () -> Unit,
    onOpenTraffic: () -> Unit,
    onOpenLogs: () -> Unit,
    onSelectProvider: (SecurityProvider) -> Unit,
    onUnderAttack: (Boolean) -> Unit,
    onAiBlock: (Boolean) -> Unit,
    onCycleGeo: (String) -> Unit,
    onPull: () -> Unit,
    onMessageShown: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val snackbar = remember { SnackbarHostState() }
    V2SnackbarEffect(state.message, snackbar, onMessageShown)

    val provider = state.config.provider
    val snapshot = if (state.demoActive) SecurityDemo.providerSnapshots[provider] else null
    val displayHost = host.ifBlank { "server" }
    val controlsEnabled = SecurityLogic.canControl(state.config, state.demoActive)
    val connected = if (state.demoActive) {
        snapshot != null &&
            (snapshot.connectionLabel.startsWith("API Terhubung") || snapshot.connectionLabel.contains("aktif"))
    } else {
        provider in state.config.connectedProviders
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            BackTopBar(
                title = "Keamanan Server",
                onBack = onBack,
                subtitle = "$displayHost \u00b7 ${provider.providerSubtitle}",
                titleStyle = AppText.titleMd,
                actions = {
                    IconBoxButton(Ic.Tune, "Pengaturan Keamanan", onOpenIntegration)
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
                    // Penyedia + status koneksi
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.surfaceContainer)
                                .border(1.dp, c.outline, RoundedCornerShape(16.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            SecurityProvider.entries.forEach { item ->
                                val active = item == provider
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) c.onSurface else Color.Transparent)
                                        .clickable { onSelectProvider(item) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        item.displayName,
                                        style = AppText.labelSm,
                                        color = if (active) c.surface else c.onSurfaceMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 2.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = when {
                                    snapshot != null -> snapshot.connectionLabel
                                    connected -> "Terhubung \u00b7 Kredensial tersimpan"
                                    else -> "Belum terhubung"
                                },
                                style = AppText.monoSm,
                                color = if (connected) c.statusNormal else c.onSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = state.lastSyncLabel
                                    ?: if (state.demoActive) "Sinkron 1 mnt lalu" else "Belum terhubung",
                                style = AppText.labelSm,
                                color = c.onSurfaceMuted,
                                maxLines = 1,
                            )
                        }
                    }

                    // Kartu utama perlindungan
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
                                Icon(
                                    Ic.Shield,
                                    contentDescription = null,
                                    tint = if (snapshot != null) c.statusNormal else c.onSurfaceMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    if (snapshot != null) "Terlindungi \u00b7 Mitigasi Aktif" else "Belum Terhubung",
                                    style = AppText.labelLg,
                                    color = if (snapshot != null) c.statusNormal else c.onSurfaceMuted,
                                    maxLines = 1,
                                )
                            }
                            if (snapshot != null) {
                                Text("24J terakhir", style = AppText.labelSm, color = c.onSurfaceMuted)
                            }
                        }
                        if (snapshot != null) {
                            Spacer(Modifier.height(12.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                                    Text(snapshot.blocked24h, style = MonoHeadlineLg, color = c.onSurface)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "ancaman diblokir",
                                        style = AppText.bodyMd,
                                        color = c.onSurfaceMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(bottom = 4.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    snapshot.mitigationRate,
                                    style = AppText.monoSm,
                                    color = c.statusNormal,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Data mitigasi ${provider.displayName} belum tersedia. Lengkapi kredensial di Integrasi Keamanan lalu tarik data.",
                                style = AppText.bodyMd,
                                color = c.onSurfaceMuted,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        V2Divider()
                        Spacer(Modifier.height(12.dp))
                        HeroToggleRow(
                            title = "Mode Under Attack",
                            description = if (state.config.underAttackMode) {
                                "Aktif \u00b7 Tantangan JS diterapkan ke semua IP"
                            } else {
                                "Tantangan JS otomatis saat DDoS"
                            },
                            checked = state.config.underAttackMode,
                            enabled = controlsEnabled,
                            onCheckedChange = onUnderAttack,
                        )
                        Spacer(Modifier.height(12.dp))
                        V2Divider()
                        Spacer(Modifier.height(12.dp))
                        HeroToggleRow(
                            title = "Blokir Akses AI & Scraper",
                            description = if (state.config.blockAiScrapers) {
                                "Aktif \u00b7 GPTBot, ClaudeBot, CCBot diblokir"
                            } else {
                                "Dipantau \u00b7 GPTBot, ClaudeBot, CCBot"
                            },
                            checked = state.config.blockAiScrapers,
                            enabled = controlsEnabled,
                            onCheckedChange = onAiBlock,
                        )
                        if (!controlsEnabled) {
                            Spacer(Modifier.height(12.dp))
                            V2Divider()
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Hubungkan penyedia di Integrasi Keamanan untuk mengaktifkan Under Attack, blokir AI, dan blokir negara.",
                                    style = AppText.bodyMd,
                                    color = c.onSurfaceMuted,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                SecurityTextLink(text = "Integrasi", onClick = onOpenIntegration)
                            }
                        }
                    }

                    if (snapshot != null) {
                        // Metrik 2x2
                        V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                                MetricCell(
                                    label = "Percobaan DDoS",
                                    value = snapshot.ddosValue,
                                    unit = snapshot.ddosUnit,
                                    valueColor = c.statusDown,
                                    large = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(Modifier.width(1.dp).fillMaxHeight().background(c.outline))
                                MetricCell(
                                    label = "Brute-Force Login",
                                    value = snapshot.bruteValue,
                                    unit = snapshot.bruteUnit,
                                    valueColor = c.statusSlow,
                                    large = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            V2Divider()
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                                MetricCell(
                                    label = "WAF / Bot Diblokir",
                                    value = snapshot.wafValue,
                                    unit = snapshot.wafUnit,
                                    valueColor = c.onSurface,
                                    large = false,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(Modifier.width(1.dp).fillMaxHeight().background(c.outline))
                                MetricCell(
                                    label = "Rate Limit",
                                    value = snapshot.rateLimitValue,
                                    unit = snapshot.rateLimitUnit,
                                    valueColor = c.onSurface,
                                    large = false,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // Grafik aktivitas serangan
                        V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Aktivitas Serangan (24J)", style = AppText.titleMd, color = c.onSurface)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        LegendSwatch(c.outline)
                                        Text("Normal", style = AppText.labelSm, color = c.onSurfaceMuted)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        LegendSwatch(c.statusDown)
                                        Text("Diblokir", style = AppText.labelSm, color = c.statusDown)
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            ThreatActivityChart(snapshot.bars, snapshot.spikes, Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                listOf("00.00", "08.00", "16.00", "Sekarang").forEach { label ->
                                    Text(label, style = MonoLabel, color = c.onSurfaceMuted)
                                }
                            }
                        }

                        // Jenis ancaman terdeteksi
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecuritySectionRow("Jenis Ancaman Terdeteksi")
                            V2ListCard(modifier = Modifier.fillMaxWidth()) {
                                VectorRow(
                                    title = "HTTP Flood (DDoS L7)",
                                    subtitle = "/api/v1/search \u00b7 Puncak 12,4 rb req/dtk",
                                    value = snapshot.vectorDdos,
                                    valueColor = c.statusDown,
                                )
                                V2Divider()
                                VectorRow(
                                    title = "Brute-Force Login",
                                    subtitle = "/auth/login & /wp-login.php",
                                    value = snapshot.vectorBrute,
                                    valueColor = c.statusSlow,
                                )
                                V2Divider()
                                VectorRow(
                                    title = "SQLi & Path Traversal",
                                    subtitle = "Aturan OWASP CRS 3.3",
                                    value = snapshot.vectorSqli,
                                    valueColor = c.onSurfaceMuted,
                                )
                                V2Divider()
                                VectorRow(
                                    title = "AI Scraper & LLM",
                                    subtitle = "GPTBot, ClaudeBot \u00b7 62,7 rb req",
                                    value = if (state.config.blockAiScrapers) "Diblokir" else "Dipantau",
                                    valueColor = if (state.config.blockAiScrapers) c.statusDown else c.statusSlow,
                                    onClick = onOpenTraffic,
                                )
                            }
                        }
                    }

                    // Blokir negara (GeoIP)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecuritySectionRow("Blokir Negara (GeoIP)") {
                            SecurityTextLink(
                                text = "${SecurityLogic.restrictedGeoCount(state.config)} dibatasi \u00b7 Peta",
                                onClick = onOpenTraffic,
                            )
                        }
                        V2ListCard(modifier = Modifier.fillMaxWidth()) {
                            SecurityDemo.geoCountries.forEachIndexed { index, country ->
                                if (index > 0) V2Divider()
                                val rule = SecurityLogic.geoRule(state.config, country.code)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            country.title,
                                            style = AppText.titleMd,
                                            color = c.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            country.detail,
                                            style = AppText.monoSm,
                                            color = c.onSurfaceMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    GeoActionButton(
                                        rule = rule,
                                        enabled = controlsEnabled,
                                        onClick = { onCycleGeo(country.code) },
                                    )
                                }
                            }
                        }
                    }

                    // Log serangan & mitigasi
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecuritySectionRow("Log Serangan & Mitigasi") {
                            if (snapshot != null) {
                                SecurityTextLink("Lihat Semua", onClick = onOpenLogs)
                            }
                        }
                        V2ListCard(modifier = Modifier.fillMaxWidth()) {
                            if (snapshot == null) {
                                Text(
                                    "Belum ada log serangan untuk ditampilkan.",
                                    style = AppText.bodyMd,
                                    color = c.onSurfaceMuted,
                                    modifier = Modifier.padding(16.dp),
                                )
                            } else {
                                SecurityDemo.previewLogs.forEachIndexed { index, log ->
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
                                                        attackLogIcon(log.icon),
                                                        contentDescription = null,
                                                        tint = toneColor(log.tone, c),
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        log.label,
                                                        style = AppText.bodyMd.copy(fontWeight = FontWeight.Medium),
                                                        color = toneColor(log.tone, c),
                                                        maxLines = 1,
                                                    )
                                                }
                                                Text(
                                                    log.ip,
                                                    style = AppText.monoSm,
                                                    color = c.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                log.subtitle,
                                                style = AppText.bodyMd,
                                                color = c.onSurfaceMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(log.timeLabel, style = AppText.monoSm, color = c.onSurfaceMuted, maxLines = 1)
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
                    PrimaryButton(
                        text = if (state.syncing) "Menarik data dari ${provider.displayName}..." else "Tarik Data Keamanan",
                        onClick = onPull,
                        enabled = !state.syncing,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

@Composable
private fun HeroToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppText.titleMd, color = if (enabled) c.onSurface else c.onSurfaceMuted)
            Spacer(Modifier.height(2.dp))
            Text(
                description,
                style = AppText.bodyMd,
                color = c.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        V2Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    unit: String,
    valueColor: Color,
    large: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    Column(
        modifier = modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = AppText.labelSm, color = c.onSurfaceMuted, maxLines = 1)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = if (large) MonoTitleLg else MonoTitleMd, color = valueColor)
            Spacer(Modifier.width(4.dp))
            Text(unit, style = AppText.monoSm, color = c.onSurfaceMuted, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@Composable
private fun VectorRow(
    title: String,
    subtitle: String,
    value: String,
    valueColor: Color,
    onClick: (() -> Unit)? = null,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = AppText.titleMd,
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = AppText.monoSm,
                color = c.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(value, style = AppText.monoSm, color = valueColor, maxLines = 1)
    }
}

@Composable
private fun GeoActionButton(rule: GeoRule, enabled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(24.dp)
    val fg = when {
        !enabled -> c.onSurfaceMuted
        rule == GeoRule.BLOCK -> c.statusDown
        rule == GeoRule.CHALLENGE -> c.statusSlow
        else -> c.onSurface
    }
    val bg = when {
        !enabled -> c.surfaceContainer
        rule == GeoRule.BLOCK -> c.errorContainer
        else -> c.surfaceContainerHigh
    }
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (rule == GeoRule.BLOCK && enabled) c.errorBorder else c.outline, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(rule.label, style = AppText.labelSm, color = fg, maxLines = 1)
    }
}

private fun serverPreviewState(): SecurityServerUiState = SecurityServerUiState(
    isLoading = false,
    demoActive = true,
    config = SecurityConfig(
        provider = SecurityProvider.CLOUDFLARE,
        geoRules = SecurityDemo.defaultGeoRules,
    ),
    lastSyncLabel = "Sinkron 1 mnt lalu",
)

@ThemePreviews
@Composable
private fun SecurityServerPreview() {
    UpWatchTheme {
        SecurityServerContent(
            state = serverPreviewState(),
            host = "api.example.com",
            onBack = {},
            onOpenIntegration = {},
            onOpenTraffic = {},
            onOpenLogs = {},
            onSelectProvider = {},
            onUnderAttack = {},
            onAiBlock = {},
            onCycleGeo = {},
            onPull = {},
            onMessageShown = {},
        )
    }
}
