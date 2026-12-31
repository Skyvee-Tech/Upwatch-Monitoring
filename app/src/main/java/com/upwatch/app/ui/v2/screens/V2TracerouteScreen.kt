package com.upwatch.app.ui.v2.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.data.remote.TracerouteHop
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.TracerouteErrorKind
import com.upwatch.app.ui.v2.V2TracerouteViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.OutlineBadge
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.Ic
import java.util.Locale

private val TracerouteLocale: Locale = Locale.forLanguageTag("id-ID")

private fun formatHopRtt(rttMs: Double?): String {
    if (rttMs == null) return "* * *"
    val rounded = Math.round(rttMs * 10.0) / 10.0
    return if (rounded == rounded.toLong().toDouble()) "${rounded.toLong()} ms"
    else String.format(TracerouteLocale, "%.1f ms", rounded)
}

private fun hopNoteLabel(note: String): String = when (note) {
    "Time to live exceeded" -> "Router \u00b7 TTL terlampaui"
    "Destination Host Unreachable" -> "Host tidak terjangkau"
    "Destination Net Unreachable" -> "Jaringan tidak terjangkau"
    "Destination Port Unreachable" -> "Port tidak terjangkau"
    "Unreachable" -> "Tidak terjangkau"
    "Timeout" -> "Tidak ada balasan"
    else -> note
}

/** Layar Traceroute eksperimental: ringkasan progres + daftar hop, tombol Batalkan / Jalankan Ulang. */
@Composable
fun V2TracerouteScreen(
    onBack: () -> Unit,
    viewModel: V2TracerouteViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val subtitle = when {
        state.isDone && state.error == null && state.hops.isNotEmpty() -> "${state.host} \u00b7 ${state.hops.size} Hop"
        state.isDone -> state.host
        else -> "${state.host} \u00b7 ${state.hops.size} Hop"
    }

    Box(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.fillMaxSize()) {
            BackTopBar(title = "Traceroute", onBack = onBack, subtitle = subtitle)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {

                when {
                    state.error == TracerouteErrorKind.UNSUPPORTED -> V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            IconTile(icon = Ic.WifiOff)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Perangkat ini belum mendukung traceroute", style = AppText.titleMd, color = c.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Biner ping sistem tidak dapat dijalankan atau outputnya tidak dikenali. Tautan traceroute disembunyikan di layar lain.",
                                    style = AppText.bodyMd,
                                    color = c.onSurfaceMuted,
                                )
                            }
                        }
                    }
                    state.error != null -> V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(icon = Ic.Warning, tint = c.statusDown)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    state.errorMessage ?: "Traceroute gagal dijalankan. Coba lagi.",
                                    style = AppText.titleMd,
                                    color = c.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text("Jalankan ulang untuk mencoba lagi.", style = AppText.bodyMd, color = c.onSurfaceMuted)
                            }
                        }
                    }
                    state.isRunning -> V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.surfaceContainerHigh)
                                    .border(1.dp, c.outline, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = c.primary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Menelusuri jalur...", style = AppText.titleMd, color = c.onSurface)
                                Spacer(Modifier.height(2.dp))
                                Text("Hop ${state.hops.size} dari ${state.maxHops}", style = AppText.bodyMd, color = c.onSurfaceMuted)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Proses berjalan berurutan per TTL. Tekan Batalkan untuk menghentikan.",
                            style = AppText.labelMd,
                            color = c.onSurfaceMuted,
                        )
                    }
                    state.isDone -> {
                        val timeouts = state.hops.count { it.timedOut }
                        val reached = state.hops.any { it.reachedTarget }
                        val elapsed = String.format(TracerouteLocale, "%.1f", state.elapsedMs / 1000.0)
                        val lastHop = state.hops.size
                        if (reached) {
                            V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconTile(icon = Ic.Route, tint = c.statusNormal)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Tujuan tercapai di Hop $lastHop", style = AppText.titleMd, color = c.onSurface)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            "$timeouts hop tanpa balasan \u00b7 selesai dalam $elapsed dtk",
                                            style = AppText.bodyMd,
                                            color = c.onSurfaceMuted,
                                        )
                                    }
                                    OutlineBadge(text = "OK", color = c.statusNormal, icon = Ic.CheckCircle)
                                }
                            }
                        } else {
                            V2Card(
                                background = c.errorContainer,
                                border = c.errorBorder,
                                padding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (lastHop > 0) "Putus di Hop $lastHop" else "Traceroute tidak mendapat balasan",
                                            style = AppText.titleMd,
                                            color = c.onSurface,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            "Tujuan tidak merespons ICMP \u00b7 selesai dalam $elapsed dtk",
                                            style = AppText.bodyMd,
                                            color = c.onSurfaceMuted,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlineBadge(text = "TIMEOUT", color = c.statusDown)
                                }
                            }
                        }
                    }
                }

                if (state.isDone && state.error == null && state.hops.isNotEmpty()) {
                    // Parameter yang benar-benar terukur dari proses traceroute (MTU tidak diukur).
                    val elapsed = String.format(TracerouteLocale, "%.1f", state.elapsedMs / 1000.0)
                    Text(
                        "Parameter Jalur",
                        style = AppText.labelMd,
                        color = c.onSurfaceMuted,
                    )
                    V2ListCard {
                        TracerouteParamRow("Jumlah Hop", "${state.hops.size} hop")
                        V2Divider()
                        TracerouteParamRow("Total Waktu Uji", "$elapsed dtk")
                        V2Divider()
                        TracerouteParamRow("Protokol", "ICMP Echo")
                    }
                }

                if (state.error == null && (state.hops.isNotEmpty() || state.isRunning)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Jalur Paket",
                            style = AppText.labelMd,
                            color = c.onSurfaceMuted,
                            modifier = Modifier.weight(1f),
                        )
                        Text("Maks ${state.maxHops} hop", style = AppText.labelSm, color = c.onSurfaceMuted)
                    }
                    val breakIndex = if (state.isDone && state.hops.none { it.reachedTarget }) state.hops.lastIndex else -1
                    V2ListCard {
                        if (state.hops.isEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(color = c.primary, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Menunggu balasan hop pertama...", style = AppText.bodyMd, color = c.onSurfaceMuted)
                            }
                        } else {
                            state.hops.forEachIndexed { index, hop ->
                                if (index > 0) V2Divider()
                                HopRow(hop, isBreak = index == breakIndex)
                            }
                        }
                    }
                    Text(
                        "Hasil bergantung pada ROM dan jaringan. Satu percobaan ulang per hop; * berarti tidak ada balasan.",
                        style = AppText.labelSm,
                        color = c.onSurfaceMuted,
                    )
                }
            }

            if (state.error != TracerouteErrorKind.UNSUPPORTED) {
                Column(
                    modifier = Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding(),
                ) {
                    V2Divider()
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        if (state.isRunning) {
                            SecondaryButton(
                                text = "Batalkan",
                                onClick = viewModel::cancel,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            PrimaryButton(
                                text = "Jalankan Ulang Traceroute",
                                onClick = viewModel::retry,
                                icon = Ic.Refresh,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TracerouteParamRow(label: String, value: String) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = AppText.bodyMd, color = c.onSurfaceMuted, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, style = AppText.monoSm, color = c.onSurface)
    }
}

@Composable
private fun HopRow(hop: TracerouteHop, isBreak: Boolean = false) {
    val c = MaterialTheme.upWatchColors
    val address = hop.address
    val sub = when {
        hop.reachedTarget -> if (hop.rttMs == null) "Tujuan \u00b7 tidak merespons" else "Tujuan"
        address == null -> "Tidak ada balasan"
        hop.note != null -> hopNoteLabel(hop.note)
        else -> "Hop ${hop.ttl}"
    }
    val rttColor = when {
        hop.rttMs == null -> c.statusDown
        hop.rttMs < 80.0 -> c.statusNormal
        else -> c.statusSlow
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isBreak) c.errorContainer else androidx.compose.ui.graphics.Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(c.surfaceContainerHigh)
                .border(1.dp, c.outline, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(hop.ttl.toString(), style = AppText.monoXs, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = address ?: "* * *",
                style = AppText.monoSm,
                color = if (address != null) c.onSurface else c.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(sub, style = AppText.labelSm, color = c.onSurfaceMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = formatHopRtt(hop.rttMs),
            style = AppText.monoSm,
            color = if (hop.rttMs != null) rttColor else c.statusDown,
        )
    }
}
