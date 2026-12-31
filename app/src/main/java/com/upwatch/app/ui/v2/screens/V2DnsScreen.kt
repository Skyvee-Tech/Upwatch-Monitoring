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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.data.remote.DnsResolverResult
import com.upwatch.app.domain.logic.DnsResolverConfig
import com.upwatch.app.domain.logic.DnsResolverLogic
import com.upwatch.app.domain.logic.DohParser
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.V2DnsUiState
import com.upwatch.app.ui.v2.V2DnsViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2TextField

// Tipe record yang tampil di layar mengikuti desain; NS tetap didukung parser untuk pemanggil lain.
private val DnsScreenTypes = listOf("A", "AAAA", "CNAME", "MX", "TXT")

/** Layar Cek DNS: record A/AAAA/CNAME/MX/TXT via DoH, kartu kesepakatan, dan daftar resolver publik. */
@Composable
fun V2DnsScreen(
    onBack: () -> Unit,
    viewModel: V2DnsViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        BackTopBar(
            title = "Cek DNS",
            onBack = onBack,
            subtitle = if (state.queriedHost != null) {
                "${state.queriedHost} \u00b7 Record ${state.queriedType}"
            } else {
                null
            },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            V2TextField(
                value = state.input,
                onValueChange = viewModel::onInputChange,
                placeholder = "contoh.com",
                mono = true,
                isError = state.inputError != null,
                keyboardType = KeyboardType.Uri,
                leadingIcon = Ic.Dns,
            )
            if (state.inputError != null) {
                DnsErrorRow(state.inputError!!)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                DnsScreenTypes.forEach { type ->
                    val selected = state.type == type
                    val shape = RoundedCornerShape(999.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(shape)
                            .background(if (selected) c.primary else c.surfaceContainer)
                            .then(if (selected) Modifier else Modifier.border(1.dp, c.outline, shape))
                            .clickable { viewModel.onTypeSelect(type) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = type,
                            style = AppText.monoSm,
                            color = if (selected) c.onPrimary else c.onSurfaceMuted,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${state.resolvers.size} resolver aktif",
                    style = AppText.labelMd,
                    color = c.onSurfaceMuted,
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    text = if (state.showResolverManager) "Tutup" else "Kelola Resolver",
                    onClick = viewModel::toggleResolverManager,
                    icon = Ic.Tune,
                    height = 48.dp,
                )
            }
            if (state.showResolverManager) {
                ResolverManagerCard(
                    state = state,
                    onToggle = viewModel::toggleResolver,
                    onRemoveCustom = viewModel::removeCustomResolver,
                    onNameChange = viewModel::onCustomNameChange,
                    onAddressChange = viewModel::onCustomAddressChange,
                    onEndpointChange = viewModel::onCustomEndpointChange,
                    onTestAndAdd = viewModel::testAndAddCustomResolver,
                )
            }

            when {
                state.isLoading -> Box(
                    Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = c.primary, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                }
                state.queryError != null -> DnsErrorRow(state.queryError!!)
                state.results.isNotEmpty() -> {
                    DnsAgreementCard(results = state.results, type = state.queriedType)
                    Text(
                        "Hasil per Resolver",
                        style = AppText.labelMd,
                        color = c.onSurfaceMuted,
                    )
                    V2ListCard {
                        state.results.forEachIndexed { index, result ->
                            if (index > 0) V2Divider()
                            ResolverBody(result = result, type = state.queriedType)
                        }
                    }
                }
            }

            Text(
                "Hasil tidak disimpan. Timeout 8 detik per resolver.",
                style = AppText.labelSm,
                color = c.onSurfaceMuted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        Column(Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding()) {
            V2Divider()
            Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                PrimaryButton(
                    text = if (state.isLoading) "Mengecek..." else "Jalankan Cek DNS",
                    onClick = viewModel::check,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ResolverManagerCard(
    state: V2DnsUiState,
    onToggle: (DnsResolverConfig) -> Unit,
    onRemoveCustom: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onEndpointChange: (String) -> Unit,
    onTestAndAdd: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    V2Card(padding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Provider Resolver", style = AppText.titleMd, color = c.onSurface)
            DnsResolverLogic.presetsBySelection(state.resolvers).forEach { (preset, active) ->
                ResolverToggleRow(preset = preset, active = active, onClick = { onToggle(preset) })
            }
            val custom = state.resolvers.filter { !it.builtIn }
            if (custom.isNotEmpty()) {
                V2Divider()
                Text("Resolver Manual", style = AppText.titleMd, color = c.onSurface)
                custom.forEach { resolver ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(resolver.name, style = AppText.labelLg, color = c.onSurface)
                            Text(resolver.endpoint, style = AppText.monoSm, color = c.onSurfaceMuted)
                        }
                        IconBoxButton(
                            icon = Ic.Delete,
                            contentDescription = "Hapus ${resolver.name}",
                            onClick = { onRemoveCustom(resolver.id) },
                            size = 48.dp,
                        )
                    }
                }
            }
            state.resolverMessage?.let {
                Text(it, style = AppText.labelSm, color = c.statusSlow)
            }
            V2Divider()
            Text("Tambah Resolver Manual", style = AppText.titleMd, color = c.onSurface)
            Text(
                "Endpoint DoH JSON (Accept: application/dns-json). Diuji dulu sebelum disimpan.",
                style = AppText.labelSm,
                color = c.onSurfaceMuted,
            )
            V2TextField(
                value = state.customName,
                onValueChange = onNameChange,
                placeholder = "Nama resolver",
                enabled = !state.isTestingCustom,
            )
            V2TextField(
                value = state.customAddress,
                onValueChange = onAddressChange,
                placeholder = "Alamat IP (opsional)",
                mono = true,
                enabled = !state.isTestingCustom,
            )
            V2TextField(
                value = state.customEndpoint,
                onValueChange = onEndpointChange,
                placeholder = "https://resolver.domain/dns-query",
                mono = true,
                isError = state.customError != null,
                keyboardType = KeyboardType.Uri,
                enabled = !state.isTestingCustom,
            )
            state.customError?.let { DnsErrorRow(it) }
            SecondaryButton(
                text = if (state.isTestingCustom) "Menguji..." else "Uji & Simpan",
                onClick = onTestAndAdd,
                enabled = !state.isTestingCustom,
                icon = Ic.Add,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
            )
        }
    }
}

@Composable
private fun ResolverToggleRow(
    preset: DnsResolverConfig,
    active: Boolean,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(preset.name, style = AppText.labelLg, color = c.onSurface)
            Text(preset.address, style = AppText.monoSm, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            if (active) "Aktif" else "Mati",
            style = AppText.labelMd,
            color = if (active) c.statusNormal else c.onSurfaceMuted,
        )
    }
}

@Composable
private fun DnsErrorRow(text: String) {
    val c = MaterialTheme.upWatchColors
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = Ic.Warning,
            contentDescription = null,
            tint = c.statusDown,
            modifier = Modifier.size(16.dp).padding(top = 1.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(text, style = AppText.bodyMd, color = c.statusDown)
    }
}

@Composable
private fun DnsAgreementCard(results: List<DnsResolverResult>, type: String) {
    val c = MaterialTheme.upWatchColors
    val ok = results.filter { it.response != null }
    val base = ok.firstOrNull()?.response
    if (base != null) {
        val synced = ok.count { result ->
            val response = result.response
            response != null && !DohParser.resultsDiffer(base, response, type)
        }
        val differ = synced < ok.size
        val color = if (differ) c.statusSlow else c.statusNormal
        val title = "$synced / ${results.size} Resolver Sinkron"
        val isIp = type == "A" || type == "AAAA"
        val subtitle = if (differ) {
            "Sebagian server mengembalikan ${if (isIp) "IP" else "data"} berbeda"
        } else {
            "Semua server mengembalikan ${if (isIp) "IP" else "data"} yang sama"
        }
        val ttl = ok.mapNotNull { it.response?.minTtlSeconds(type) }.minOrNull()
        V2Card(padding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = AppText.titleMd, color = c.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, style = AppText.labelMd, color = c.onSurfaceMuted)
                }
                if (ttl != null) {
                    Spacer(Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (differ) Ic.Warning else Ic.CheckCircle,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("TTL ${ttl}s", style = AppText.monoSm, color = c.onSurface)
                    }
                }
            }
        }
    } else {
        val okCount = results.count { it.success }
        val title = if (okCount == 0) "Semua resolver gagal dihubungi" else "$okCount dari ${results.size} resolver berhasil"
        V2Card(padding = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = AppText.titleMd, color = c.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text("Periksa detail resolver di bawah.", style = AppText.labelMd, color = c.onSurfaceMuted)
                }
            }
        }
    }
}

@Composable
private fun ResolverBody(result: DnsResolverResult, type: String) {
    val c = MaterialTheme.upWatchColors
    val response = result.response
    val rightStatus = when {
        response == null -> "Gagal"
        response.dnssecAuthenticated -> "DNSSEC OK"
        response.isNxDomain -> "NXDOMAIN"
        else -> "Terjawab"
    }
    val rightColor = when {
        response == null -> c.statusDown
        response.dnssecAuthenticated -> c.statusNormal
        response.isNxDomain -> c.statusSlow
        else -> c.onSurfaceMuted
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(result.resolverName, style = AppText.titleMd, color = c.onSurface)
                Spacer(Modifier.width(6.dp))
                Text(result.resolverAddress, style = AppText.monoSm, color = c.onSurfaceMuted)
            }
            Spacer(Modifier.height(4.dp))
            if (response == null) {
                Text(
                    result.error ?: "Gagal menghubungi resolver",
                    style = AppText.monoSm,
                    color = c.statusDown,
                )
            } else {
                val records = response.recordsOf(type)
                when {
                    response.isNxDomain -> Text(
                        "Domain tidak ditemukan",
                        style = AppText.monoSm,
                        color = c.onSurfaceMuted,
                    )
                    records.isNotEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        records.forEach { record ->
                            Text(record.data, style = AppText.monoSm, color = c.onSurface)
                        }
                    }
                    response.isNoError -> Text(
                        "Tidak ada record $type",
                        style = AppText.monoSm,
                        color = c.onSurfaceMuted,
                    )
                    else -> Text(
                        DohParser.statusLabel(response.status),
                        style = AppText.monoSm,
                        color = c.statusSlow,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "${result.elapsedMs} ms",
                style = AppText.monoSm,
                color = if (response == null) c.statusDown else c.statusNormal,
                textAlign = TextAlign.End,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                rightStatus,
                style = AppText.labelSm,
                color = rightColor,
                textAlign = TextAlign.End,
            )
        }
    }
}
