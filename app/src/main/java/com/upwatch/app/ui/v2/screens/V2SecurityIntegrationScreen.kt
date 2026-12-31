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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.logic.SecurityDemo
import com.upwatch.app.domain.model.IpRuleAction
import com.upwatch.app.domain.model.SecurityProvider
import com.upwatch.app.domain.model.SecurityTone
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.SecurityIntegrationUiState
import com.upwatch.app.ui.v2.SecuritySavePhase
import com.upwatch.app.ui.v2.V2SecurityIntegrationViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.PartialMaskVisualTransformation
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecuritySectionRow
import com.upwatch.app.ui.v2.kit.SecuritySmallButton
import com.upwatch.app.ui.v2.kit.ToggleRow
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2TextField
import com.upwatch.app.ui.v2.kit.toneColor

/** Integrasi Keamanan (WAF): pilih penyedia, kredensial API, toggle mitigasi, aturan IP manual. */
@Composable
fun V2SecurityIntegrationScreen(
    onBack: () -> Unit,
    viewModel: V2SecurityIntegrationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SecurityIntegrationContent(
        state = state,
        onBack = onBack,
        onSelectProvider = viewModel::selectProvider,
        onZoneChange = viewModel::updateZone,
        onTokenChange = viewModel::updateToken,
        onTest = viewModel::testConnection,
        onDdosAlert = viewModel::setDdosAlert,
        onBruteForceAlert = viewModel::setBruteForceAlert,
        onUnderAttack = viewModel::setUnderAttackMode,
        onAiBlock = viewModel::setBlockAiScrapers,
        onSelectIpAction = viewModel::selectIpAction,
        onIpInput = viewModel::onIpInputChange,
        onAddIp = viewModel::addIpRule,
        onRemoveIp = viewModel::removeIpRule,
        onSave = viewModel::save,
        onMessageShown = viewModel::messageShown,
    )
}

@Composable
private fun SecurityIntegrationContent(
    state: SecurityIntegrationUiState,
    onBack: () -> Unit,
    onSelectProvider: (SecurityProvider) -> Unit,
    onZoneChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onTest: () -> Unit,
    onDdosAlert: (Boolean) -> Unit,
    onBruteForceAlert: (Boolean) -> Unit,
    onUnderAttack: (Boolean) -> Unit,
    onAiBlock: (Boolean) -> Unit,
    onSelectIpAction: (IpRuleAction) -> Unit,
    onIpInput: (String) -> Unit,
    onAddIp: () -> Unit,
    onRemoveIp: (String) -> Unit,
    onSave: () -> Unit,
    onMessageShown: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val snackbar = remember { SnackbarHostState() }
    V2SnackbarEffect(state.message, snackbar, onMessageShown)

    val provider = state.provider
    val status = state.statuses[provider].orEmpty()
    val statusTone = state.statusTones[provider] ?: SecurityTone.NEUTRAL
    val saveLabel = when (state.savePhase) {
        SecuritySavePhase.IDLE -> "Simpan Konfigurasi"
        SecuritySavePhase.SAVING -> "Menyimpan..."
        SecuritySavePhase.SAVED -> "Konfigurasi Tersimpan"
    }
    val saveEnabled = state.savePhase == SecuritySavePhase.IDLE && state.testing == null

    Box(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.fillMaxSize()) {
            BackTopBar(
                title = "Integrasi Keamanan",
                onBack = onBack,
                subtitle = "API Cloudflare, WAF & Peringatan",
                titleStyle = AppText.titleMd,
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
                    // Penyedia keamanan
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecuritySectionRow("Penyedia Keamanan")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecurityProvider.entries.chunked(2).forEach { rowProviders ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowProviders.forEach { item ->
                                        ProviderCard(
                                            provider = item,
                                            selected = item == provider,
                                            status = providerCardStatus(item, state.statuses[item].orEmpty(), state.demoActive),
                                            tone = if (state.demoActive && item != SecurityProvider.CLOUDFLARE && item != SecurityProvider.AWS_WAF) {
                                                SecurityTone.NEUTRAL
                                            } else {
                                                state.statusTones[item] ?: SecurityTone.NEUTRAL
                                            },
                                            onClick = { onSelectProvider(item) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Kredensial API
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecuritySectionRow("Kredensial API")
                        V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(provider.zoneLabel, style = AppText.labelMd, color = c.onSurface)
                                    V2TextField(
                                        value = state.zones[provider].orEmpty(),
                                        onValueChange = onZoneChange,
                                        mono = true,
                                        placeholder = provider.zonePlaceholder,
                                        enabled = state.savePhase == SecuritySavePhase.IDLE,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(provider.tokenLabel, style = AppText.labelMd, color = c.onSurface)
                                    V2TextField(
                                        value = state.tokens[provider].orEmpty(),
                                        onValueChange = onTokenChange,
                                        mono = true,
                                        placeholder = provider.tokenPlaceholder,
                                        enabled = state.savePhase == SecuritySavePhase.IDLE,
                                        visualTransformation = remember { PartialMaskVisualTransformation() },
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = status,
                                        style = AppText.monoSm,
                                        color = toneColor(statusTone, c),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    SecuritySmallButton(
                                        text = "Uji Koneksi",
                                        onClick = onTest,
                                        enabled = state.testing == null && state.savePhase == SecuritySavePhase.IDLE,
                                    )
                                }
                            }
                        }
                    }

                    // Peringatan & mitigasi otomatis
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecuritySectionRow("Peringatan & Mitigasi Otomatis")
                        V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                            ToggleRow(
                                title = "Peringatan Serangan DDoS",
                                subtitle = "Picu jika > 5.000 req/mnt",
                                checked = state.ddosAlert,
                                onCheckedChange = onDdosAlert,
                            )
                            V2Divider()
                            ToggleRow(
                                title = "Peringatan Brute-Force",
                                subtitle = "Picu jika > 20 gagal login/mnt",
                                checked = state.bruteForceAlert,
                                onCheckedChange = onBruteForceAlert,
                            )
                            V2Divider()
                            ToggleRow(
                                title = "Auto Under Attack Mode",
                                subtitle = "Aktifkan tantangan JS otomatis",
                                checked = state.underAttackMode,
                                onCheckedChange = onUnderAttack,
                            )
                            V2Divider()
                            ToggleRow(
                                title = "Blokir Akses AI & Scraper",
                                subtitle = "Blokir GPTBot, ClaudeBot, CCBot (WAF)",
                                checked = state.blockAiScrapers,
                                onCheckedChange = onAiBlock,
                            )
                        }
                    }

                    // Aturan IP manual & allowlist
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecuritySectionRow("Aturan IP Manual & Allowlist") {
                            Text(
                                "${state.ipRules.size} aturan",
                                style = AppText.labelSm,
                                color = c.onSurfaceMuted,
                                maxLines = 1,
                            )
                        }
                        V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                IpActionSegment(
                                    selected = state.ipAction,
                                    enabled = state.savePhase == SecuritySavePhase.IDLE,
                                    onSelect = onSelectIpAction,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        V2TextField(
                                            value = state.ipInput,
                                            onValueChange = onIpInput,
                                            mono = true,
                                            isError = state.ipError != null,
                                            placeholder = if (state.ipAction == IpRuleAction.BLOCK) {
                                                "Contoh: 185.220.101.0/24"
                                            } else {
                                                "Contoh: 103.149.70.0/24"
                                            },
                                            enabled = state.savePhase == SecuritySavePhase.IDLE,
                                            modifier = Modifier.weight(1f),
                                        )
                                        SecuritySmallButton(
                                            text = "Tambah",
                                            onClick = onAddIp,
                                            enabled = state.savePhase == SecuritySavePhase.IDLE,
                                        )
                                    }
                                    if (state.ipError != null) {
                                        Text(
                                            state.ipError,
                                            style = AppText.labelMd,
                                            color = c.statusDown,
                                            modifier = Modifier.padding(start = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                        V2ListCard(modifier = Modifier.fillMaxWidth()) {
                            if (state.ipRules.isEmpty()) {
                                Text(
                                    "Belum ada aturan IP.",
                                    style = AppText.bodyMd,
                                    color = c.onSurfaceMuted,
                                    modifier = Modifier.padding(16.dp),
                                )
                            } else {
                                state.ipRules.forEachIndexed { index, rule ->
                                    if (index > 0) V2Divider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    rule.action.ruleLabel,
                                                    style = AppText.labelSm,
                                                    color = if (rule.action == IpRuleAction.BLOCK) c.statusDown else c.statusNormal,
                                                    maxLines = 1,
                                                )
                                                Text(
                                                    rule.cidr,
                                                    style = AppText.monoSm,
                                                    color = c.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                rule.note,
                                                style = AppText.bodyMd,
                                                color = c.onSurfaceMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onRemoveIp(rule.cidr) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Ic.Close,
                                                contentDescription = "Hapus aturan ${rule.cidr}",
                                                tint = c.onSurfaceMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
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
                        text = saveLabel,
                        onClick = onSave,
                        enabled = saveEnabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/** Label kartu penyedia saat demo mengikuti Stitch (terpisah dari status lengkap di kartu kredensial). */
private fun providerCardStatus(provider: SecurityProvider, fullStatus: String, demoActive: Boolean): String =
    if (demoActive) {
        when (provider) {
            SecurityProvider.CLOUDFLARE, SecurityProvider.AWS_WAF -> "Terhubung"
            SecurityProvider.SUCURI -> "Siap pakai"
            SecurityProvider.FAIL2BAN -> "Agen SSH"
        }
    } else {
        fullStatus.substringBefore(" \u00b7 ")
    }

@Composable
private fun ProviderCard(
    provider: SecurityProvider,
    selected: Boolean,
    status: String,
    tone: SecurityTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(c.surfaceContainer)
            .border(1.dp, if (selected) c.onSurface else c.outline, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                provider.displayName,
                style = AppText.titleMd,
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                status,
                style = AppText.labelSm,
                color = if (tone == SecurityTone.NEUTRAL) c.onSurfaceMuted else toneColor(tone, c),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            if (selected) Ic.CheckCircle else Ic.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) c.onSurface else c.onSurfaceMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun IpActionSegment(
    selected: IpRuleAction,
    enabled: Boolean,
    onSelect: (IpRuleAction) -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.background)
            .border(1.dp, c.outline, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IpRuleAction.entries.forEach { action ->
            val active = action == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) c.onSurface else Color.Transparent)
                    .clickable(enabled = enabled) { onSelect(action) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (action == IpRuleAction.BLOCK) "Blokir IP" else "Allowlist",
                    style = AppText.labelSm,
                    color = if (active) c.surface else c.onSurfaceMuted,
                )
            }
        }
    }
}

private fun integrationPreviewState(): SecurityIntegrationUiState {
    val credentials = SecurityProvider.entries.associateWith { SecurityDemo.demoCredentials(it) }
    return SecurityIntegrationUiState(
        isLoading = false,
        demoActive = true,
        provider = SecurityProvider.CLOUDFLARE,
        zones = credentials.mapValues { it.value.zoneValue },
        tokens = credentials.mapValues { it.value.tokenValue },
        statuses = credentials.mapValues { it.value.statusLabel },
        statusTones = credentials.mapValues { (_, value) ->
            if (value.statusLabel.startsWith("Terhubung") || value.statusLabel.contains("aktif")) {
                SecurityTone.NORMAL
            } else {
                SecurityTone.NEUTRAL
            }
        },
        ddosAlert = true,
        bruteForceAlert = true,
        ipRules = SecurityDemo.seededIpRules,
        geoRules = SecurityDemo.defaultGeoRules,
    )
}

@ThemePreviews
@Composable
private fun SecurityIntegrationPreview() {
    UpWatchTheme {
        SecurityIntegrationContent(
            state = integrationPreviewState(),
            onBack = {},
            onSelectProvider = {},
            onZoneChange = {},
            onTokenChange = {},
            onTest = {},
            onDdosAlert = {},
            onBruteForceAlert = {},
            onUnderAttack = {},
            onAiBlock = {},
            onSelectIpAction = {},
            onIpInput = {},
            onAddIp = {},
            onRemoveIp = {},
            onSave = {},
            onMessageShown = {},
        )
    }
}
