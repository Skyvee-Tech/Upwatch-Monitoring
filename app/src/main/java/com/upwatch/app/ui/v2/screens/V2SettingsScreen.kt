package com.upwatch.app.ui.v2.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.BuildConfig
import com.upwatch.app.domain.logic.IntervalOptionsLogic
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.SettingsOptions
import com.upwatch.app.domain.model.ThemeMode
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.UpdateUiState
import com.upwatch.app.ui.v2.V2SettingsUiState
import com.upwatch.app.ui.v2.V2SettingsViewModel
import com.upwatch.app.ui.v2.accentLabel
import com.upwatch.app.ui.v2.kit.Chevron
import com.upwatch.app.ui.v2.kit.ChoicePill
import com.upwatch.app.ui.v2.kit.ConfirmDialog
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.RootTopBar
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.SectionLabel
import com.upwatch.app.ui.v2.kit.SettingRow
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2Switch
import com.upwatch.app.ui.v2.kit.rememberTabContentBottomPadding
import kotlinx.coroutines.launch

/** Callback layar Pengaturan; dipisah supaya konten bisa dipreview tanpa ViewModel. */
internal data class SettingsCallbacks(
    val onTheme: () -> Unit = {},
    val onChannels: () -> Unit = {},
    val onSecurity: () -> Unit = {},
    val onPushEnabled: (Boolean) -> Unit = {},
    val onNotifyDown: (Boolean) -> Unit = {},
    val onNotifyRecovery: (Boolean) -> Unit = {},
    val onNotifySlow: (Boolean) -> Unit = {},
    val onNotifySsl: (Boolean) -> Unit = {},
    val onLiveMode: (Boolean) -> Unit = {},
    val onIntervalClick: () -> Unit = {},
    val onExportClick: () -> Unit = {},
    val onCheckUpdate: () -> Unit = {},
    val onSupport: () -> Unit = {},
    val onAbout: () -> Unit = {},
    val onLanguageDownload: (String) -> Unit = {},
    val onRetentionDays: (Int) -> Unit = {},
    val onOpenBattery: () -> Unit = {},
    val onClearHistory: () -> Unit = {},
    val onSeedDemo: () -> Unit = {},
    val onDeleteDemo: () -> Unit = {},
)

// ---------------------------------------------------------------------------
// Pengaturan (desain Stitch 07/14)
// ---------------------------------------------------------------------------

/** Tab Pengaturan + 4 Flying Card (Interval, Ekspor, Tentang, Pembaruan). */
@Composable
fun V2SettingsScreen(
    unreadCount: Int,
    onAdd: () -> Unit,
    onNotifications: () -> Unit,
    onTheme: () -> Unit,
    onChannels: () -> Unit,
    onSecurity: () -> Unit,
    viewModel: V2SettingsViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var showInterval by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showUpdate by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var manualCheck by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            viewModel.exportTo(uri)
        }
    }

    V2SnackbarEffect(state.message, snackbar, viewModel::messageShown)

    // Buka modal pembaruan otomatis setelah cek manual menemukan versi baru.
    LaunchedEffect(state.updateState) {
        val update = state.updateState
        if (manualCheck) {
            when (update) {
                is UpdateUiState.Available -> {
                    showUpdate = true
                    manualCheck = false
                }
                UpdateUiState.UpToDate -> {
                    snackbar.showSnackbar("Aplikasi sudah versi terbaru")
                    manualCheck = false
                }
                is UpdateUiState.Failed -> {
                    snackbar.showSnackbar(update.message)
                    manualCheck = false
                }
                UpdateUiState.NotConfigured -> {
                    snackbar.showSnackbar("Pemeriksaan pembaruan belum dikonfigurasi")
                    manualCheck = false
                }
                else -> Unit
            }
        }
    }

    val callbacks = SettingsCallbacks(
        onTheme = onTheme,
        onChannels = onChannels,
        onSecurity = onSecurity,
        onPushEnabled = viewModel::setPushEnabled,
        onNotifyDown = viewModel::setNotifyOnDown,
        onNotifyRecovery = viewModel::setNotifyOnRecovery,
        onNotifySlow = viewModel::setNotifyOnSlow,
        onNotifySsl = viewModel::setNotifyOnSsl,
        onLiveMode = viewModel::setLiveModeEnabled,
        onIntervalClick = { showInterval = true },
        onExportClick = {
            viewModel.openExport()
            showExport = true
        },
        onCheckUpdate = {
            val current = state.updateState
            when (current) {
                is UpdateUiState.Available -> showUpdate = true
                UpdateUiState.Checking -> Unit
                else -> {
                    manualCheck = true
                    viewModel.checkUpdate(manual = true)
                }
            }
        },
        onSupport = {
            // WhatsApp number in international format (Indonesian country code 62).
            val waUrl = "https://wa.me/6285641388709?text=" +
                Uri.encode("Halo Skyvee Tech, saya ingin menyampaikan saran/dukungan untuk UpWatch.")
            val opened = runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, waUrl.toUri()))
            }.isSuccess
            if (!opened) {
                scope.launch { snackbar.showSnackbar("Tidak ada aplikasi untuk membuka WhatsApp") }
            }
        },
        onAbout = { showAbout = true },
        onLanguageDownload = { name ->
            scope.launch { snackbar.showSnackbar("Paket bahasa $name belum tersedia di build ini") }
        },
        onRetentionDays = viewModel::setRetentionDays,
        onOpenBattery = { openBatterySettings(context) },
        onClearHistory = { showClearConfirm = true },
        onSeedDemo = { if (!state.isDemoBusy) viewModel.seedDemoData() },
        onDeleteDemo = { if (!state.isDemoBusy) viewModel.deleteDemoData() },
    )

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            RootTopBar(unreadCount = unreadCount, onAdd = onAdd, onNotifications = onNotifications)
            V2SettingsContent(
                state = state,
                callbacks = callbacks,
                modifier = Modifier.weight(1f),
            )
        }
        // Beri ruang untuk pill navigasi melayang agar pesan tidak tertutup.
        SnackbarHost(
            snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = rememberTabContentBottomPadding()),
        )
    }

    if (showInterval) {
        IntervalDefaultModal(
            initialSeconds = settings.defaultIntervalSeconds,
            onDismiss = { showInterval = false },
            onSave = { seconds ->
                viewModel.setDefaultIntervalSeconds(seconds)
                showInterval = false
            },
        )
    }
    if (showExport) {
        ExportDataModal(
            exportState = state.exportState,
            onDismiss = { showExport = false },
            onJson = viewModel::setExportJson,
            onExport = {
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = viewModel.exportMimeType()
                    putExtra(Intent.EXTRA_TITLE, viewModel.exportFileName())
                }
                try {
                    exportLauncher.launch(intent)
                } catch (_: Exception) {
                    viewModel.exportFailed("Tidak ada aplikasi pemilih berkas di perangkat ini")
                }
            },
            onSavedShown = viewModel::exportSavedShown,
        )
    }
    if (showAbout) {
        AboutModal(
            releaseNotes = (state.updateState as? UpdateUiState.Available)?.info?.releaseNotes.orEmpty(),
            onDismiss = { showAbout = false },
        )
    }
    if (showUpdate) {
        val update = state.updateState
        if (update is UpdateUiState.Available) {
            UpdateAvailableModal(
                info = update.info,
                onDismiss = { showUpdate = false },
                onOpenRelease = {
                    if (openBrowser(context, update.info.downloadUrl)) {
                        showUpdate = false
                    } else {
                        scope.launch { snackbar.showSnackbar("Tidak bisa membuka halaman rilis di browser") }
                    }
                },
            )
        }
    }
    if (showClearConfirm) {
        ConfirmDialog(
            title = "Hapus semua riwayat?",
            message = "Semua riwayat pengecekan, insiden, dan statistik akan dihapus permanen. Konfigurasi monitor dan grup tidak ikut terhapus.",
            confirmText = "Ya, hapus",
            onConfirm = {
                showClearConfirm = false
                viewModel.clearHistory()
            },
            onDismiss = { showClearConfirm = false },
        )
    }
}

@Composable
internal fun V2SettingsContent(
    state: V2SettingsUiState,
    callbacks: SettingsCallbacks,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val settings = state.settings
    val bottomPadding = rememberTabContentBottomPadding()
    var languageExpanded by remember { mutableStateOf(true) }
    var advancedExpanded by remember { mutableStateOf(false) }
    val pushOn = settings.notifyOnDown || settings.notifyOnRecovery || settings.notifyOnSlow || settings.notifyOnSsl

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Pengaturan",
            style = AppText.headlineLg,
            color = c.onSurface,
            modifier = Modifier.padding(bottom = 4.dp),
        )

        SectionLabel("Tampilan", Modifier.padding(horizontal = 4.dp))
        V2ListCard {
            SettingRow(
                icon = Ic.Palette,
                title = "Tema & Warna",
                subtitle = themeSummary(settings),
                onClick = callbacks.onTheme,
                trailing = {
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(settings.accentArgb))
                            .border(1.dp, c.outline, RoundedCornerShape(8.dp)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Chevron()
                },
            )
            V2Divider()
            LanguageHeaderRow(
                expanded = languageExpanded,
                onToggle = { languageExpanded = !languageExpanded },
            )
            if (languageExpanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LanguagePackRow(
                        title = "Bahasa Indonesia",
                        meta = "Bawaan sistem \u00b7 Terpasang",
                        selected = true,
                    )
                    LanguagePackRow(
                        title = "English (US)",
                        meta = "1,2 MB \u00b7 Tersedia",
                        selected = false,
                        onDownload = { callbacks.onLanguageDownload("English (US)") },
                    )
                    LanguagePackRow(
                        title = "日本語 (Japanese)",
                        meta = "1,4 MB \u00b7 Tersedia",
                        selected = false,
                        onDownload = { callbacks.onLanguageDownload("Japanese") },
                    )
                }
            }
        }

        SectionLabel("Notifikasi & Pengecekan", Modifier.padding(horizontal = 4.dp))
        V2ListCard {
            IconToggleRow(
                icon = Ic.NotificationsActive,
                title = "Notifikasi Push",
                subtitle = "Saat monitor DOWN atau pulih",
                checked = pushOn,
                onCheckedChange = callbacks.onPushEnabled,
            )
            V2Divider()
            SettingRow(
                icon = Ic.Schedule,
                title = "Interval Default",
                subtitle = IntervalOptionsLogic.displayLabelSeconds(settings.defaultIntervalSeconds),
                onClick = callbacks.onIntervalClick,
            )
            V2Divider()
            SettingRow(
                icon = Ic.Shield,
                title = "Keamanan & WAF",
                subtitle = "Cloudflare, AWS WAF, Sucuri",
                iconTint = c.statusNormal,
                onClick = callbacks.onSecurity,
            )
        }

        SectionLabel("Data & Aplikasi", Modifier.padding(horizontal = 4.dp))
        V2ListCard {
            SettingRow(
                icon = Ic.Download,
                title = "Ekspor Data",
                subtitle = "JSON atau CSV",
                onClick = callbacks.onExportClick,
            )
            V2Divider()
            SettingRow(
                icon = Ic.SystemUpdate,
                title = "Periksa Pembaruan",
                subtitle = updateSubtitle(state.updateState),
                onClick = callbacks.onCheckUpdate,
            )
            V2Divider()
            SettingRow(
                icon = Ic.WhatsApp,
                title = "Saran & Dukungan",
                subtitle = "WhatsApp \u00b7 0856-4138-8709",
                iconTint = c.statusNormal,
                onClick = callbacks.onSupport,
            )
            V2Divider()
            SettingRow(
                icon = Ic.Info,
                title = "Tentang UpWatch",
                subtitle = "Versi ${BuildConfig.VERSION_NAME}",
                onClick = callbacks.onAbout,
            )
        }

        Text(
            "Build by Skyvee Tech",
            style = AppText.labelMd,
            color = c.onSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
        )

        // Fitur lama yang tidak ada di desain 07/14 tetap bisa diakses lewat bagian lanjutan.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { advancedExpanded = !advancedExpanded },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Ic.Tune, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Pengaturan lanjutan", style = AppText.labelMd, color = c.onSurfaceMuted)
            Spacer(Modifier.width(2.dp))
            Icon(
                if (advancedExpanded) Ic.ExpandLess else Ic.ExpandMore,
                contentDescription = null,
                tint = c.onSurfaceMuted,
                modifier = Modifier.size(18.dp),
            )
        }

        if (advancedExpanded) {
            V2ListCard {
                SettingRow(
                    icon = Ic.Send,
                    title = "Saluran Peringatan",
                    subtitle = "Push, Telegram & Webhook",
                    onClick = callbacks.onChannels,
                )
                V2Divider()
                IconToggleRow(Ic.Warning, "Notifikasi DOWN", "Monitor gagal total", settings.notifyOnDown, callbacks.onNotifyDown)
                V2Divider()
                IconToggleRow(Ic.CheckCircle, "Notifikasi Pulih", "Monitor kembali normal", settings.notifyOnRecovery, callbacks.onNotifyRecovery)
                V2Divider()
                IconToggleRow(Ic.Schedule, "Notifikasi Lambat", "Respons melewati batas lambat", settings.notifyOnSlow, callbacks.onNotifySlow)
                V2Divider()
                IconToggleRow(Ic.Lock, "Notifikasi SSL", "Sertifikat hampir kedaluwarsa", settings.notifyOnSsl, callbacks.onNotifySsl)
                V2Divider()
                IconToggleRow(
                    Ic.Sync,
                    "Live mode",
                    "Cek tiap ${settings.liveModeIntervalSec} detik selama aplikasi terbuka",
                    settings.liveModeEnabled,
                    callbacks.onLiveMode,
                )
            }

            V2Card(padding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    IconTile(icon = Ic.BatteryAlert, tint = c.statusSlow)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Biar cek tetap jalan", style = AppText.titleMd, color = c.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Android membatasi pengecekan di latar belakang: interval minimum 15 menit dan bisa meleset saat Doze. Beberapa merek HP (Xiaomi, Oppo, Vivo, Samsung) bisa menghentikan worker. Izinkan UpWatch berjalan di latar belakang agar notifikasi tidak terlewat.",
                            style = AppText.bodyMd,
                            color = c.onSurfaceMuted,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    text = "Buka pengaturan baterai",
                    onClick = callbacks.onOpenBattery,
                    icon = Ic.Settings,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            V2Card(padding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = Ic.History)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Retensi riwayat", style = AppText.titleMd, color = c.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text("Riwayat lebih lama dihapus otomatis", style = AppText.labelMd, color = c.onSurfaceMuted)
                    }
                    Text("${settings.retentionDays} hari", style = AppText.labelMd, color = c.onSurface)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsOptions.RetentionDays.forEach { days ->
                        ChoicePill(
                            text = "$days hari",
                            selected = settings.retentionDays == days,
                            onClick = { callbacks.onRetentionDays(days) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            V2ListCard {
                SettingRow(
                    icon = Ic.Delete,
                    title = "Hapus semua riwayat",
                    subtitle = "Monitor & grup tidak ikut terhapus",
                    titleColor = c.statusDown,
                    iconTint = c.statusDown,
                    onClick = callbacks.onClearHistory,
                )
            }
        }

        if (BuildConfig.DEBUG) {
            SectionLabel("Debug", Modifier.padding(horizontal = 4.dp))
            V2ListCard {
                SettingRow(
                    icon = Ic.AutoFixHigh,
                    title = "Isi data demo",
                    subtitle = "6 monitor contoh, 3 grup, riwayat 7 hari",
                    onClick = callbacks.onSeedDemo,
                )
                V2Divider()
                SettingRow(
                    icon = Ic.DeleteSweep,
                    title = "Hapus data demo",
                    subtitle = "Bersihkan data contoh tanpa menyentuh data asli",
                    onClick = callbacks.onDeleteDemo,
                )
            }
        }
    }
}

@Composable
private fun LanguageHeaderRow(
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(Ic.Translate)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Bahasa & Paket Bahasa", style = AppText.titleMd, color = c.onSurface)
            Spacer(Modifier.height(2.dp))
            Text("Indonesia \u00b7 1 terpasang", style = AppText.labelMd, color = c.onSurfaceMuted)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(c.surfaceContainerHigh)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text("ID", style = AppText.labelSm, color = c.onSurface)
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            if (expanded) Ic.ExpandLess else Ic.ExpandMore,
            contentDescription = if (expanded) "Tutup paket bahasa" else "Buka paket bahasa",
            tint = c.onSurfaceMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun LanguagePackRow(
    title: String,
    meta: String,
    selected: Boolean,
    onDownload: (() -> Unit)? = null,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) c.surfaceContainerHigh else c.background)
            .border(1.dp, if (selected) c.primary else c.outline, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppText.titleMd, color = c.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(meta, style = AppText.labelSm, color = c.onSurfaceMuted)
        }
        if (selected) {
            Icon(Ic.CheckCircle, contentDescription = "Terpasang", tint = c.primary, modifier = Modifier.size(20.dp))
        } else if (onDownload != null) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surfaceContainerHigh)
                    .border(1.dp, c.outline, RoundedCornerShape(12.dp))
                    .clickable(onClick = onDownload)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ic.Download, contentDescription = null, tint = c.onSurface, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Unduh", style = AppText.labelSm, color = c.onSurface)
            }
        }
    }
}

@Composable
private fun IconToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = AppText.titleMd, color = c.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = AppText.labelMd, color = c.onSurfaceMuted)
        }
        V2Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

internal fun themeSummary(settings: AppSettings): String {
    val mode = when (settings.themeMode) {
        ThemeMode.DARK -> if (settings.amoled) "Gelap (AMOLED)" else "Gelap"
        ThemeMode.LIGHT -> "Terang"
        ThemeMode.SYSTEM -> if (settings.amoled) "Sistem (AMOLED)" else "Sistem"
    }
    return "$mode \u00b7 Aksen ${accentLabel(settings.accentArgb)}"
}

private fun updateSubtitle(state: UpdateUiState): String = when (state) {
    UpdateUiState.Idle, UpdateUiState.Checking -> "Memeriksa pembaruan..."
    UpdateUiState.UpToDate -> "Versi terbaru terpasang"
    is UpdateUiState.Available -> "Pembaruan v${state.info.version.removePrefix("v")} tersedia"
    is UpdateUiState.Failed -> "Gagal memeriksa \u00b7 coba lagi"
    UpdateUiState.NotConfigured -> "Pemeriksaan belum dikonfigurasi"
}

private fun openBatterySettings(context: Context) {
    val candidates = listOf(
        Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        Intent(
            AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ),
    )
    for (intent in candidates) {
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
}

private fun openBrowser(context: Context, url: String): Boolean {
    if (url.isBlank()) return false
    return runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }.isSuccess
}

@ThemePreviews
@Composable
private fun SettingsPreview() {
    UpWatchTheme {
        V2SettingsContent(
            state = V2SettingsUiState(
                settings = AppSettings(
                    themeMode = ThemeMode.DARK,
                    amoled = true,
                    notifyOnDown = true,
                    notifyOnRecovery = true,
                    notifyOnSlow = true,
                    notifyOnSsl = true,
                ),
                updateState = UpdateUiState.UpToDate,
            ),
            callbacks = SettingsCallbacks(),
        )
    }
}
