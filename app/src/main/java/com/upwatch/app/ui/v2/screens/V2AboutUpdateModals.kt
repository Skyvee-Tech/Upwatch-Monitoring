package com.upwatch.app.ui.v2.screens

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.upwatch.app.BuildConfig
import com.upwatch.app.data.remote.UpdateInfo
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.kit.BrandWordmark
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2Modal
import com.upwatch.app.ui.v2.UpdateDownloadState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")

private enum class AboutSubpage { NONE, RELEASE_NOTES, PRIVACY }

// ---------------------------------------------------------------------------
// Flying Card: Tentang UpWatch (desain Stitch 31/35)
// ---------------------------------------------------------------------------

@Composable
internal fun AboutModal(
    releaseNotes: List<String>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lastUpdate = remember(context) { formatLastUpdateLabel(context) }
    V2Modal(onDismissRequest = onDismiss) {
        AboutModalCard(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            lastUpdateLabel = lastUpdate,
            releaseNotes = releaseNotes,
            onDismiss = onDismiss,
        )
    }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
internal fun AboutModalCard(
    versionName: String,
    versionCode: Int,
    lastUpdateLabel: String,
    releaseNotes: List<String>,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    var subpage by remember { mutableStateOf(AboutSubpage.NONE) }

    Column(Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState())) {
        when (subpage) {
            AboutSubpage.NONE -> AboutMainContent(
                versionName = versionName,
                versionCode = versionCode,
                lastUpdateLabel = lastUpdateLabel,
                onDismiss = onDismiss,
                onReleaseNotes = { subpage = AboutSubpage.RELEASE_NOTES },
                onPrivacy = { subpage = AboutSubpage.PRIVACY },
            )
            AboutSubpage.RELEASE_NOTES -> AboutSubpageContent(
                title = "Catatan Rilis",
                onBack = { subpage = AboutSubpage.NONE },
                onDismiss = onDismiss,
            ) {
                Text(
                    "Versi $versionName ($versionCode) \u00b7 Diperbarui $lastUpdateLabel",
                    style = AppText.monoSm,
                    color = c.onSurfaceMuted,
                )
                Spacer(Modifier.height(12.dp))
                AboutPanel {
                    if (releaseNotes.isEmpty()) {
                        Text("Belum ada catatan rilis yang diambil.", style = AppText.titleMd, color = c.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Gunakan \"Periksa Pembaruan\" di Pengaturan untuk mengambil catatan rilis terbaru dari halaman rilis.",
                            style = AppText.bodyMd,
                            color = c.onSurfaceMuted,
                        )
                    } else {
                        Text("CATATAN RILIS TERBARU", style = AppText.labelSm, color = c.onSurfaceMuted)
                        Spacer(Modifier.height(8.dp))
                        releaseNotes.forEachIndexed { index, note ->
                            if (index > 0) Spacer(Modifier.height(8.dp))
                            Text("\u2022 $note", style = AppText.bodyMd, color = c.onSurface)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                AboutPanel {
                    Text("KEMAMPUAN BUILD INI", style = AppText.labelSm, color = c.onSurfaceMuted)
                    Spacer(Modifier.height(8.dp))
                    AboutBullet("Cek HTTP & TCP, diagnostik DNS, dan traceroute eksperimental.")
                    AboutBullet("Keamanan & WAF via Cloudflare dengan token terenkripsi di perangkat.")
                    AboutBullet("Ekspor JSON/CSV 30 hari lewat pemilih berkas sistem.")
                    AboutBullet("Tema Gelap, AMOLED, Terang, dan aksen kustom.")
                }
            }
            AboutSubpage.PRIVACY -> AboutSubpageContent(
                title = "Privasi",
                onBack = { subpage = AboutSubpage.NONE },
                onDismiss = onDismiss,
            ) {
                AboutPanel {
                    Text("DATA DI PERANGKAT", style = AppText.labelSm, color = c.onSurfaceMuted)
                    Spacer(Modifier.height(8.dp))
                    AboutBullet("Monitor, riwayat cek, insiden, dan pengaturan tersimpan di perangkat ini.")
                    AboutBullet("UpWatch tidak memiliki akun, server pusat, atau analitik.")
                    AboutBullet("Token saluran dan token Cloudflare disimpan terenkripsi di Android Keystore.")
                }
                Spacer(Modifier.height(12.dp))
                AboutPanel {
                    Text("KONEKSI KELUAR", style = AppText.labelSm, color = c.onSurfaceMuted)
                    Spacer(Modifier.height(8.dp))
                    AboutBullet("Hanya saat mengecek monitor/DNS/SSL, mengirim tes peringatan, atau memeriksa pembaruan ke GitHub.")
                    AboutBullet("Ekspor data hanya ditulis ke lokasi yang Anda pilih lewat pemilih berkas sistem; rahasia tidak ikut diekspor.")
                }
            }
        }
    }
}

@Composable
private fun AboutMainContent(
    versionName: String,
    versionCode: Int,
    lastUpdateLabel: String,
    onDismiss: () -> Unit,
    onReleaseNotes: () -> Unit,
    onPrivacy: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(Ic.MonitorHeart, tint = c.onSurface, size = 44.dp, iconSize = 24.dp, radius = 16.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            BrandWordmark(style = AppText.titleLg)
            Text(
                "v$versionName \u00b7 Build $versionCode",
                style = AppText.monoSm,
                color = c.onSurfaceMuted,
            )
        }
        IconBoxButton(
            Ic.Close,
            "Tutup",
            onDismiss,
            containerColor = c.surfaceContainerHigh,
            borderColor = c.outline,
            tint = c.onSurfaceMuted,
            size = 36.dp,
        )
    }
    Spacer(Modifier.height(12.dp))
    Text(
        "Pemantau uptime, latensi, SSL/TLS, dan DNS ringan untuk layanan web maupun jaringan lokal.",
        style = AppText.bodyMd,
        color = c.onSurfaceMuted,
    )
    Spacer(Modifier.height(12.dp))
    V2Divider()
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AboutInfoCell("Pengembang", "Skyvee Tech", Modifier.weight(1f))
        AboutInfoCell("Lisensi", "MIT \u00b7 Open Source", Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AboutInfoCell("Mesin Cek", "HTTP \u00b7 TCP \u00b7 DNS", Modifier.weight(1f), mono = true)
        AboutInfoCell("Pembaruan", lastUpdateLabel, Modifier.weight(1f), mono = true)
    }
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SecondaryButton(
            text = "Catatan Rilis",
            onClick = onReleaseNotes,
            icon = Ic.Article,
            modifier = Modifier.weight(1f),
        )
        SecondaryButton(
            text = "Privasi",
            onClick = onPrivacy,
            icon = Ic.Shield,
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(8.dp))
    PrimaryButton("Tutup", onDismiss, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun AboutInfoCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
) {
    val c = MaterialTheme.upWatchColors
    Column(modifier) {
        Text(
            label.uppercase(IndonesianLocale),
            style = AppText.labelSm,
            color = c.onSurfaceMuted,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            style = if (mono) AppText.monoSm else AppText.bodyMd,
            color = c.onSurface,
        )
    }
}

@Composable
private fun AboutSubpageContent(
    title: String,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBoxButton(
            Ic.ArrowBack,
            "Kembali",
            onBack,
            containerColor = c.surfaceContainerHigh,
            borderColor = c.outline,
            tint = c.onSurface,
            size = 36.dp,
        )
        Spacer(Modifier.width(12.dp))
        Text(title, style = AppText.titleLg, color = c.onSurface, modifier = Modifier.weight(1f))
        IconBoxButton(
            Ic.Close,
            "Tutup",
            onDismiss,
            containerColor = c.surfaceContainerHigh,
            borderColor = c.outline,
            tint = c.onSurfaceMuted,
            size = 36.dp,
        )
    }
    Spacer(Modifier.height(12.dp))
    content()
    Spacer(Modifier.height(12.dp))
    PrimaryButton("Kembali", onBack, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun AboutPanel(content: @Composable () -> Unit) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.background)
            .padding(12.dp),
    ) {
        content()
    }
}

@Composable
private fun AboutBullet(text: String) {
    val c = MaterialTheme.upWatchColors
    Row(modifier = Modifier.padding(bottom = 6.dp)) {
        Text("\u2022", style = AppText.bodyMd, color = c.onSurfaceMuted)
        Spacer(Modifier.width(8.dp))
        Text(text, style = AppText.bodyMd, color = c.onSurfaceMuted)
    }
}

@Suppress("DEPRECATION")
private fun formatLastUpdateLabel(context: Context): String = runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    SimpleDateFormat("d MMM yyyy", IndonesianLocale).format(Date(info.lastUpdateTime))
}.getOrDefault("\u2014")

// ---------------------------------------------------------------------------
// Flying Card: Pembaruan Aplikasi (desain Stitch 34/38)
// ---------------------------------------------------------------------------

@Composable
internal fun UpdateAvailableModal(
    info: UpdateInfo,
    downloadState: UpdateDownloadState,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val downloading = downloadState is UpdateDownloadState.Downloading
    V2Modal(onDismissRequest = { if (!downloading) onDismiss() }) {
        UpdateAvailableCard(
            info = info,
            downloadState = downloadState,
            onDismiss = onDismiss,
            onDownload = onDownload,
            onCancelDownload = onCancelDownload,
            onInstall = onInstall,
        )
    }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
internal fun UpdateAvailableCard(
    info: UpdateInfo,
    downloadState: UpdateDownloadState,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    val version = info.version.removePrefix("v").removePrefix("V")
    val sizeLabel = formatUpdateSize(info.sizeBytes)
    val meta = listOfNotNull("v$version", sizeLabel).joinToString(" \u00b7 ")
    val downloading = downloadState is UpdateDownloadState.Downloading

    Column(Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Ic.SystemUpdate, tint = c.primary, size = 44.dp, iconSize = 22.dp, radius = 16.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pembaruan Tersedia", style = AppText.titleLg, color = c.onSurface)
                    Spacer(Modifier.width(8.dp))
                    NewBadge()
                }
                Text(meta, style = AppText.monoSm, color = c.onSurfaceMuted)
            }
            if (!downloading) {
                IconBoxButton(
                    Ic.Close,
                    "Tutup",
                    onDismiss,
                    containerColor = c.surfaceContainerHigh,
                    borderColor = c.outline,
                    tint = c.onSurfaceMuted,
                    size = 36.dp,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (info.releaseNotes.isEmpty()) {
                "Versi $version sudah siap diunduh dan dipasang langsung dari aplikasi."
            } else {
                "Versi terbaru UpWatch sudah siap diunduh. Ringkasan perubahan dari halaman rilis ada di bawah."
            },
            style = AppText.bodyMd,
            color = c.onSurfaceMuted,
        )
        Spacer(Modifier.height(12.dp))
        val panelShape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(panelShape)
                .background(c.background)
                .padding(12.dp),
        ) {
            Text(
                "Yang Baru di v$version".uppercase(IndonesianLocale),
                style = AppText.labelSm,
                color = c.onSurfaceMuted,
            )
            if (info.releaseNotes.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Catatan rilis tidak tersedia.",
                    style = AppText.bodyMd,
                    color = c.onSurfaceMuted,
                )
            } else {
                val icons = listOf(Ic.Dns, Ic.Schedule, Ic.Bolt, Ic.Tune)
                val colors = listOf(c.statusNormal, c.primary, c.statusSlow, c.onSurfaceMuted)
                info.releaseNotes.forEachIndexed { index, note ->
                    Spacer(Modifier.height(if (index == 0) 8.dp else 10.dp))
                    V2Divider()
                    Spacer(Modifier.height(10.dp))
                    val (title, description) = splitReleaseNote(note)
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            icons[index % icons.size],
                            contentDescription = null,
                            tint = colors[index % colors.size],
                            modifier = Modifier.size(18.dp).padding(top = 1.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = AppText.titleMd, color = c.onSurface)
                            if (description != null) {
                                Spacer(Modifier.height(2.dp))
                                Text(description, style = AppText.bodyMd, color = c.onSurfaceMuted)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        when (downloadState) {
            is UpdateDownloadState.Downloading -> UpdateDownloadProgress(downloadState)
            is UpdateDownloadState.Done -> Text(
                "Unduhan selesai. Tekan Instal Sekarang; jika diminta, izinkan pemasangan dari sumber ini lalu kembali ke UpWatch.",
                style = AppText.labelSm,
                color = c.onSurfaceMuted,
            )
            is UpdateDownloadState.Failed -> Text(
                "${downloadState.message}. Periksa koneksi lalu coba lagi.",
                style = AppText.labelSm,
                color = c.statusDown,
            )
            UpdateDownloadState.Idle -> Text(
                "Pembaruan diunduh di dalam aplikasi lalu dipasang lewat pemasang Android.",
                style = AppText.labelSm,
                color = c.onSurfaceMuted,
            )
        }
        Spacer(Modifier.height(14.dp))
        when (downloadState) {
            is UpdateDownloadState.Downloading -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Batalkan", onClick = onCancelDownload, modifier = Modifier.weight(1f))
                PrimaryButton(
                    "Mengunduh",
                    onClick = {},
                    enabled = false,
                    icon = Ic.Download,
                    modifier = Modifier.weight(1f),
                )
            }
            is UpdateDownloadState.Done -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Tutup", onClick = onDismiss, modifier = Modifier.weight(1f))
                PrimaryButton(
                    "Instal Sekarang",
                    onClick = onInstall,
                    icon = Ic.SystemUpdate,
                    modifier = Modifier.weight(1f),
                )
            }
            is UpdateDownloadState.Failed -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Nanti Saja", onClick = onDismiss, modifier = Modifier.weight(1f))
                PrimaryButton(
                    "Coba Lagi",
                    onClick = onDownload,
                    icon = Ic.Refresh,
                    modifier = Modifier.weight(1f),
                )
            }
            UpdateDownloadState.Idle -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Nanti Saja", onClick = onDismiss, modifier = Modifier.weight(1f))
                PrimaryButton(
                    "Unduh",
                    onClick = onDownload,
                    icon = Ic.Download,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun UpdateDownloadProgress(state: UpdateDownloadState.Downloading) {
    val c = MaterialTheme.upWatchColors
    val fraction = state.fraction
    val percent = ((fraction ?: 0f) * 100f).roundToInt()
    val downloaded = formatUpdateSize(state.downloadedBytes) ?: "0 KB"
    val total = formatUpdateSize(state.totalBytes) ?: "\u2014"
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Mengunduh pembaruan...", style = AppText.labelMd, color = c.onSurface)
            Text("$percent%", style = AppText.monoSm, color = c.onSurface)
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(c.outline.copy(alpha = 0.3f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth((fraction ?: 0f).coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(c.primary),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("$downloaded / $total", style = AppText.monoSm, color = c.onSurfaceMuted)
    }
}

@Composable
private fun NewBadge() {
    val c = MaterialTheme.upWatchColors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(c.errorContainer)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text("Baru", style = AppText.labelSm, color = c.primary)
    }
}

private fun splitReleaseNote(note: String): Pair<String, String?> {
    val colon = note.indexOf(": ")
    val dash = note.indexOf(" - ")
    val idx = listOf(colon, dash).filter { it > 0 }.minOrNull() ?: return note.trim() to null
    val sepLen = if (idx == colon) 2 else 3
    val title = note.substring(0, idx).trim()
    val desc = note.substring(idx + sepLen).trim()
    return if (title.isEmpty()) note.trim() to null else title to desc.takeIf { it.isNotEmpty() }
}

private fun formatUpdateSize(sizeBytes: Long?): String? {
    if (sizeBytes == null || sizeBytes <= 0L) return null
    return if (sizeBytes >= 1_000_000L) {
        String.format(IndonesianLocale, "%.1f MB", sizeBytes / 1_000_000.0)
    } else {
        "${(sizeBytes / 1024L).coerceAtLeast(1L)} KB"
    }
}

@ThemePreviews
@Composable
private fun AboutModalPreview() {
    UpWatchTheme {
        Box(Modifier.background(MaterialTheme.upWatchColors.background).padding(16.dp)) {
            AboutModalCard(
                versionName = "1.2.0",
                versionCode = 120,
                lastUpdateLabel = "28 Des 2026",
                releaseNotes = emptyList(),
                onDismiss = {},
            )
        }
    }
}

@ThemePreviews
@Composable
private fun UpdateModalPreview() {
    UpWatchTheme {
        Box(Modifier.background(MaterialTheme.upWatchColors.background).padding(16.dp)) {
            UpdateAvailableCard(
                info = UpdateInfo(
                    version = "1.3.0",
                    releaseNotes = listOf(
                        "Cek DNS & Resolusi: Uji propagasi A, AAAA, CNAME, dan MX via Cloudflare, Google, serta Quad9.",
                        "Interval Cek Kustom: Atur frekuensi pengecekan dalam detik, menit, atau jam beserta estimasi harian.",
                        "Optimasi Baterai AMOLED: Sinkronisasi latar belakang lebih hemat daya hingga 18% di perangkat mobile.",
                    ),
                    downloadUrl = "https://example.com/releases/v1.3.0",
                    sizeBytes = 14_200_000L,
                    apkUrl = "https://example.com/app-release.apk",
                ),
                downloadState = UpdateDownloadState.Downloading(
                    downloadedBytes = 5_680_000L,
                    totalBytes = 14_200_000L,
                ),
                onDismiss = {},
                onDownload = {},
                onCancelDownload = {},
                onInstall = {},
            )
        }
    }
}
