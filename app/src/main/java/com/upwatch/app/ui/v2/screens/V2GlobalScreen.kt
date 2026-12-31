package com.upwatch.app.ui.v2.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.logic.GlobalProbe
import com.upwatch.app.domain.logic.GlobalVerdict
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.V2GlobalViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2TextField
import com.upwatch.app.ui.v2.kit.errorLabel
import com.upwatch.app.ui.v2.kit.formatMsRounded
import com.upwatch.app.ui.v2.kit.formatResponseCompact
import java.util.Locale

private val GlobalPresets = listOf("blog.example.org", "shop.example.id", "toko.example.id", "api.example.com")

private const val GLOBAL_UNAVAILABLE_DESC =
    "Layanan probe publik sedang tidak dapat dihubungi atau kena batas. Coba lagi beberapa saat lagi; pemantauan lokal tetap berjalan."
private const val REGION_UNAVAILABLE_DESC =
    "Data lokasi belum bisa diambil. Periksa koneksi internet atau coba lagi nanti."

private data class Geo(val code: String, val region: String)

/** Nama negara dari check-host.net -> kode ISO 2 huruf + kawasan tampilan. */
private val CountryGeo: Map<String, Geo> = mapOf(
    "austria" to Geo("AT", "Eropa"),
    "azerbaijan" to Geo("AZ", "Asia Barat"),
    "bulgaria" to Geo("BG", "Eropa"),
    "brazil" to Geo("BR", "Amerika Selatan"),
    "canada" to Geo("CA", "Amerika Utara"),
    "switzerland" to Geo("CH", "Eropa"),
    "germany" to Geo("DE", "Eropa"),
    "spain" to Geo("ES", "Eropa"),
    "france" to Geo("FR", "Eropa"),
    "uk" to Geo("GB", "Eropa"),
    "united kingdom" to Geo("GB", "Eropa"),
    "hong kong" to Geo("HK", "Asia Timur"),
    "hungary" to Geo("HU", "Eropa"),
    "indonesia" to Geo("ID", "Asia Tenggara"),
    "israel" to Geo("IL", "Asia Barat"),
    "india" to Geo("IN", "Asia Selatan"),
    "iran" to Geo("IR", "Asia Barat"),
    "italy" to Geo("IT", "Eropa"),
    "japan" to Geo("JP", "Asia Timur"),
    "kazakhstan" to Geo("KZ", "Asia Tengah"),
    "moldova" to Geo("MD", "Eropa"),
    "netherlands" to Geo("NL", "Eropa"),
    "poland" to Geo("PL", "Eropa"),
    "portugal" to Geo("PT", "Eropa"),
    "romania" to Geo("RO", "Eropa"),
    "serbia" to Geo("RS", "Eropa"),
    "russia" to Geo("RU", "Eropa"),
    "sweden" to Geo("SE", "Eropa"),
    "singapore" to Geo("SG", "Asia Tenggara"),
    "slovenia" to Geo("SI", "Eropa"),
    "turkey" to Geo("TR", "Asia Barat"),
    "ukraine" to Geo("UA", "Eropa"),
    "usa" to Geo("US", "Amerika Utara"),
    "united states" to Geo("US", "Amerika Utara"),
    "vietnam" to Geo("VN", "Asia Tenggara"),
    "thailand" to Geo("TH", "Asia Tenggara"),
    "malaysia" to Geo("MY", "Asia Tenggara"),
    "philippines" to Geo("PH", "Asia Tenggara"),
    "china" to Geo("CN", "Asia Timur"),
    "south korea" to Geo("KR", "Asia Timur"),
    "taiwan" to Geo("TW", "Asia Timur"),
    "australia" to Geo("AU", "Oseania"),
    "new zealand" to Geo("NZ", "Oseania"),
    "mexico" to Geo("MX", "Amerika Utara"),
    "argentina" to Geo("AR", "Amerika Selatan"),
    "south africa" to Geo("ZA", "Afrika"),
    "finland" to Geo("FI", "Eropa"),
    "norway" to Geo("NO", "Eropa"),
    "denmark" to Geo("DK", "Eropa"),
    "ireland" to Geo("IE", "Eropa"),
    "belgium" to Geo("BE", "Eropa"),
    "czechia" to Geo("CZ", "Eropa"),
    "greece" to Geo("GR", "Eropa"),
    "saudi arabia" to Geo("SA", "Asia Barat"),
    "united arab emirates" to Geo("AE", "Asia Barat"),
    "pakistan" to Geo("PK", "Asia Selatan"),
    "bangladesh" to Geo("BD", "Asia Selatan"),
)

private fun geoOf(country: String): Geo {
    val key = country.trim()
    if (key.isEmpty()) return Geo("??", "Lainnya")
    CountryGeo[key.lowercase(Locale.US)]?.let { return it }
    if (key.length == 2 && key.all(Char::isLetter)) return Geo(key.uppercase(Locale.US), "Lainnya")
    return Geo(key, "Lainnya")
}

private fun hostOnly(raw: String): String {
    val t = raw.trim().lowercase(Locale.US)
    val noScheme = t.substringAfter("://", t)
    return noScheme.substringBefore('/').substringBefore('?').substringBefore('#')
}

private fun probeStatusText(probe: GlobalProbe): String {
    val raw = probe.statusLabel?.trim().orEmpty()
    if (raw.startsWith("HTTP ", ignoreCase = true)) {
        return raw.substring(5).trim().ifEmpty { if (probe.success) "OK" else "Gagal" }
    }
    if (probe.success) return raw.ifEmpty { "OK" }
    val lower = raw.lowercase(Locale.US)
    return when {
        "timeout" in lower || "timed out" in lower -> "Timeout"
        "ssl" in lower || "certificate" in lower -> "SSL"
        "refused" in lower -> "Ditolak"
        "resolve" in lower || "address" in lower || "dns" in lower || "name" in lower -> "DNS"
        raw.isNotEmpty() && raw.length <= 10 -> raw
        else -> "Gagal"
    }
}

private fun verdictBadge(verdict: GlobalVerdict, local: CheckResult?, probes: List<GlobalProbe>): String {
    val total = probes.size
    val failed = probes.count { !it.success }
    return when (verdict) {
        GlobalVerdict.DOWN_FOR_EVERYONE ->
            local?.statusCode?.let { "HTTP $it" } ?: "Lokal ${errorLabel(local?.errorType)}"
        GlobalVerdict.REGIONAL -> "$failed dari $total gagal"
        GlobalVerdict.LOCAL_NETWORK -> "Lokal Gagal"
        GlobalVerdict.NORMAL -> local?.statusCode?.let { "HTTP $it" } ?: "Normal"
        GlobalVerdict.NO_DATA -> "Tidak tersedia"
    }
}

private fun verdictIcon(verdict: GlobalVerdict): ImageVector = when (verdict) {
    GlobalVerdict.DOWN_FOR_EVERYONE -> Ic.Warning
    GlobalVerdict.REGIONAL -> Ic.Public
    GlobalVerdict.LOCAL_NETWORK -> Ic.Schedule
    GlobalVerdict.NORMAL -> Ic.CheckCircle
    GlobalVerdict.NO_DATA -> Ic.CloudOff
}

/** Layar Cek Status Website: cek lokal + probe global, verdict, perbandingan, dan daftar lokasi. */
@Composable
fun V2GlobalScreen(
    onBack: () -> Unit,
    onMonitorAdd: (String) -> Unit,
    viewModel: V2GlobalViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(c.background)) {
        BackTopBar(
            title = "Cek Status Website",
            onBack = onBack,
            subtitle = "Down untuk semua atau hanya Anda",
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                V2TextField(
                    value = state.input,
                    onValueChange = viewModel::onInputChange,
                    modifier = Modifier.weight(1f),
                    placeholder = "https://contoh.com",
                    mono = true,
                    isError = state.inputError != null,
                    keyboardType = KeyboardType.Uri,
                    leadingIcon = Ic.Language,
                )
                Spacer(Modifier.width(8.dp))
                CheckActionButton(enabled = !state.isRunning, onClick = viewModel::check)
            }
            if (state.inputError != null) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Ic.Warning,
                        contentDescription = null,
                        tint = c.statusDown,
                        modifier = Modifier.size(16.dp).padding(top = 1.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(state.inputError!!, style = AppText.bodyMd, color = c.statusDown)
                }
            }

            val activeHost = if (state.isRunning || !state.hasResult) {
                hostOnly(state.input)
            } else {
                hostOnly(state.checkedUrl ?: state.input)
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GlobalPresets.forEach { host ->
                    PresetChip(
                        text = host,
                        selected = host == activeHost,
                        onClick = { viewModel.selectPreset("https://$host") },
                    )
                }
            }

            when {
                state.isRunning -> V2Card(padding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = c.primary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Mengecek dari perangkat Anda dan lokasi global...",
                            style = AppText.bodyMd,
                            color = c.onSurfaceMuted,
                        )
                    }
                }
                state.hasResult -> {
                    val verdict = state.verdict
                    val local = state.localResult
                    val probes = state.probes
                    val probesError = state.probesError
                    if (probesError != null || verdict == null) {
                        UnavailableVerdictCard(sourceName = viewModel.sourceName)
                        V2Card(padding = PaddingValues(16.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Ic.CloudOff,
                                    contentDescription = null,
                                    tint = c.onSurfaceMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(REGION_UNAVAILABLE_DESC, style = AppText.bodyMd, color = c.onSurfaceMuted)
                            }
                        }
                    } else {
                        VerdictCard(
                            verdict = verdict,
                            local = local,
                            probes = probes,
                            summary = state.summary,
                            sourceName = viewModel.sourceName,
                        )
                        ComparisonRow(
                            local = local,
                            probes = probes,
                            averageLatencyMs = state.averageLatencyMs,
                        )
                        if (probes.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Lokasi Pengecekan Global",
                                    style = AppText.labelMd,
                                    color = c.onSurfaceMuted,
                                    modifier = Modifier.weight(1f),
                                )
                                Text("Baru saja", style = AppText.labelSm, color = c.onSurfaceMuted)
                            }
                            V2ListCard {
                                probes.forEachIndexed { index, probe ->
                                    if (index > 0) V2Divider()
                                    ProbeRow(probe)
                                }
                            }
                        }
                    }
                    Text(
                        "Sumber: ${viewModel.sourceName} \u00b7 Data probe publik bisa tertunda beberapa detik.",
                        style = AppText.labelSm,
                        color = c.onSurfaceMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }

        if (state.hasResult && !state.isRunning) {
            val targetUrl = state.checkedUrl ?: state.input
            Column(Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding()) {
                V2Divider()
                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    SecondaryButton(
                        text = "Pantau di Daftar Monitor",
                        onClick = { onMonitorAdd(targetUrl) },
                        icon = Ic.Add,
                        enabled = targetUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckActionButton(enabled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.upWatchColors
    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) c.onSurface else c.onSurface.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("Cek", style = AppText.labelMd, color = c.surface)
    }
}

@Composable
private fun PresetChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(shape)
            .background(if (selected) c.onSurface else c.surfaceContainer)
            .then(if (selected) Modifier else Modifier.border(1.dp, c.outline, shape))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = AppText.monoSm,
            color = if (selected) c.surface else c.onSurfaceMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun VerdictCard(
    verdict: GlobalVerdict,
    local: CheckResult?,
    probes: List<GlobalProbe>,
    summary: String,
    sourceName: String,
) {
    val c = MaterialTheme.upWatchColors
    val downForEveryone = verdict == GlobalVerdict.DOWN_FOR_EVERYONE
    val accent = when (verdict) {
        GlobalVerdict.DOWN_FOR_EVERYONE -> c.statusDown
        GlobalVerdict.REGIONAL, GlobalVerdict.LOCAL_NETWORK -> c.statusSlow
        GlobalVerdict.NORMAL -> c.statusNormal
        GlobalVerdict.NO_DATA -> c.onSurfaceMuted
    }
    V2Card(
        background = if (downForEveryone) c.errorContainer else c.surfaceContainer,
        border = if (downForEveryone) c.errorBorder else c.outline,
        padding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = verdictIcon(verdict),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.padding(top = 2.dp).size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(verdict.title, style = AppText.titleLg, color = c.onSurface, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(
                text = verdictBadge(verdict, local, probes),
                style = AppText.monoSm,
                color = accent,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(summary, style = AppText.bodyMd, color = c.onSurfaceMuted)
        Spacer(Modifier.height(6.dp))
        Text("Sumber: $sourceName", style = AppText.labelSm, color = c.onSurfaceMuted)
    }
}

@Composable
private fun UnavailableVerdictCard(sourceName: String) {
    val c = MaterialTheme.upWatchColors
    V2Card(padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Tidak tersedia",
                style = AppText.monoSm,
                color = c.onSurfaceMuted,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Sumber: $sourceName",
                style = AppText.labelSm,
                color = c.onSurfaceMuted,
                textAlign = TextAlign.End,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Ic.CloudOff,
                contentDescription = null,
                tint = c.onSurfaceMuted,
                modifier = Modifier.padding(top = 2.dp).size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Cek status global sedang tidak tersedia", style = AppText.titleLg, color = c.onSurface)
        }
        Spacer(Modifier.height(4.dp))
        Text(GLOBAL_UNAVAILABLE_DESC, style = AppText.bodyMd, color = c.onSurfaceMuted)
    }
}

@Composable
private fun ComparisonRow(local: CheckResult?, probes: List<GlobalProbe>, averageLatencyMs: Double?) {
    val c = MaterialTheme.upWatchColors
    val total = probes.size
    val successCount = probes.count { it.success }
    val failed = total - successCount
    val globalStatus: Triple<ImageVector, String, Color> = when {
        total == 0 -> Triple(Ic.CloudOff, "-", c.onSurfaceMuted)
        failed == 0 -> Triple(Ic.CheckCircle, "$successCount/$total Normal", c.statusNormal)
        successCount == 0 -> Triple(Ic.Warning, "$failed/$total Down", c.statusDown)
        else -> Triple(Ic.Warning, "$failed/$total Down", c.statusSlow)
    }
    val localOk = local?.isSuccess
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ComparisonCard(
            title = "Perangkat Anda",
            icon = Ic.Smartphone,
            statusIcon = if (localOk == null) null else if (localOk) Ic.CheckCircle else Ic.Warning,
            statusLabel = when {
                local == null -> "-"
                localOk == true -> "Normal"
                else -> "Down"
            },
            statusColor = when (localOk) {
                true -> c.statusNormal
                false -> c.statusDown
                null -> c.onSurfaceMuted
            },
            metricLabel = "Respons",
            metricValue = when {
                local == null -> "-"
                localOk == true -> formatResponseCompact(local.responseTimeMs)
                else -> errorLabel(local.errorType)
            },
            modifier = Modifier.weight(1f),
        )
        ComparisonCard(
            title = "Server Global",
            icon = Ic.Public,
            statusIcon = globalStatus.first,
            statusLabel = globalStatus.second,
            statusColor = globalStatus.third,
            metricLabel = "Rata-rata",
            metricValue = averageLatencyMs?.let { formatMsRounded(it) } ?: "-",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ComparisonCard(
    title: String,
    icon: ImageVector,
    statusIcon: ImageVector?,
    statusLabel: String,
    statusColor: Color,
    metricLabel: String,
    metricValue: String,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    V2Card(modifier = modifier, padding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = AppText.labelSm,
                color = c.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(4.dp))
            Icon(icon, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (statusIcon != null) {
                Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                statusLabel,
                style = AppText.titleMd,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(metricLabel, style = AppText.labelSm, color = c.onSurfaceMuted, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(4.dp))
            Text(
                metricValue,
                style = AppText.monoSm,
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun ProbeRow(probe: GlobalProbe) {
    val c = MaterialTheme.upWatchColors
    val geo = geoOf(probe.country)
    val statusColor = if (probe.success) c.statusNormal else c.statusDown
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "${probe.city} (${geo.code})",
                style = AppText.bodyMd,
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(1.dp))
            Text(geo.region, style = AppText.labelSm, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.width(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (probe.success) Ic.CheckCircle else Ic.Warning,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                probeStatusText(probe),
                style = AppText.monoSm,
                color = statusColor,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            probe.latencyMs?.let { formatMsRounded(it) } ?: "-",
            style = AppText.monoSm,
            color = c.onSurfaceMuted,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(48.dp),
        )
    }
}
