package com.upwatch.app.ui.v2.screens

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.notifications.MonitorNotifier
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.ChannelTestState
import com.upwatch.app.ui.v2.V2ChannelsViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.ConfirmDialog
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.InfoNote
import com.upwatch.app.ui.v2.kit.PartialMaskVisualTransformation
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2Switch
import com.upwatch.app.ui.v2.kit.V2TextField

private const val CHANNEL_PUSH = "push"
private const val CHANNEL_TELEGRAM = "telegram"
private const val CHANNEL_WEBHOOK = "webhook"

/** Layar Saluran Peringatan: push, Telegram Bot, Email/Discord (belum didukung), dan Webhook Kustom. */
@Composable
fun V2ChannelsScreen(
    onBack: () -> Unit,
    viewModel: V2ChannelsViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val snackbar = remember { SnackbarHostState() }
    var permissionGranted by remember { mutableStateOf(notificationsAllowed(context)) }
    var dndAllowed by remember { mutableStateOf(MonitorNotifier.hasDndPolicyAccess(context)) }
    var pendingDndRequest by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf<String?>(null) }

    V2SnackbarEffect(state.message, snackbar, viewModel::messageShown)

    // Cek ulang izin notifikasi & izin Jangan Ganggu tiap layar kembali aktif.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionGranted = notificationsAllowed(context)
                dndAllowed = MonitorNotifier.hasDndPolicyAccess(context)
                viewModel.syncDndPermission()
                if (pendingDndRequest) {
                    pendingDndRequest = false
                    if (dndAllowed) viewModel.setBypassDnd(true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = if (Build.VERSION.SDK_INT >= 33) granted else notificationsAllowed(context)
    }
    val dndLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        dndAllowed = MonitorNotifier.hasDndPolicyAccess(context)
        if (pendingDndRequest) {
            pendingDndRequest = false
            if (dndAllowed) viewModel.setBypassDnd(true)
        }
    }
    val onBypassDndChange: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            viewModel.setBypassDnd(false)
        } else if (dndAllowed) {
            viewModel.setBypassDnd(true)
        } else {
            pendingDndRequest = true
            runCatching { dndLauncher.launch(Intent(AndroidSettings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
                .onFailure { pendingDndRequest = false }
        }
    }

    val askOrOpenSettings = {
        if (!permissionGranted && Build.VERSION.SDK_INT >= 33) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            BackTopBar(title = "Saluran Peringatan", onBack = onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Pilih saluran yang menerima notifikasi saat monitor mengalami gangguan atau kembali normal.",
                    style = AppText.bodyMd,
                    color = c.onSurfaceMuted,
                )

                // --- Push (notifikasi sistem perangkat) ---
                V2Card(padding = PaddingValues(0.dp)) {
                    ChannelHeaderRow(
                        icon = Ic.NotificationsActive,
                        title = "Notifikasi Push",
                        subtitle = if (permissionGranted) "Izin diberikan" else "Izin belum diberikan \u00b7 ketuk untuk mengatur",
                        subtitleColor = if (permissionGranted) c.onSurfaceMuted else c.statusSlow,
                        checked = viewModel.pushEnabled,
                        onCheckedChange = viewModel::setPushEnabled,
                        expanded = expanded == CHANNEL_PUSH,
                        onToggleExpand = { expanded = if (expanded == CHANNEL_PUSH) null else CHANNEL_PUSH },
                    )
                    if (expanded == CHANNEL_PUSH) {
                        V2Divider()
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                "Notifikasi sistem untuk Down, pulih, lambat, dan SSL.",
                                style = AppText.bodyMd,
                                color = c.onSurfaceMuted,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.surfaceContainerHigh)
                                    .border(1.dp, c.outline, RoundedCornerShape(12.dp))
                                    .clickable(onClick = askOrOpenSettings)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (permissionGranted) Ic.CheckCircle else Ic.Warning,
                                    contentDescription = null,
                                    tint = if (permissionGranted) c.statusNormal else c.statusSlow,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (permissionGranted) "Izin diberikan" else "Izin belum diberikan",
                                    style = AppText.labelMd,
                                    color = if (permissionGranted) c.statusNormal else c.statusSlow,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (permissionGranted) "Pengaturan sistem" else "Minta izin",
                                    style = AppText.labelMd,
                                    color = c.onSurfaceMuted,
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(Ic.OpenInNew, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(14.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Tembus Jangan Ganggu", style = AppText.titleMd, color = c.onSurface)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        if (dndAllowed) {
                                            "Suara & pop-up tetap jalan saat mode Prioritas aktif."
                                        } else {
                                            "Butuh izin Akses Jangan Ganggu dari pengaturan sistem."
                                        },
                                        style = AppText.labelSm,
                                        color = c.onSurfaceMuted,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                V2Switch(
                                    checked = settings.bypassDnd && dndAllowed,
                                    onCheckedChange = onBypassDndChange,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Hanya menembus mode Prioritas, bukan Senyap total atau Hanya alarm.",
                                style = AppText.labelSm,
                                color = c.onSurfaceMuted,
                            )
                        }
                    }
                }

                // --- Telegram ---
                V2Card(padding = PaddingValues(0.dp)) {
                    ChannelHeaderRow(
                        icon = Ic.Send,
                        title = "Telegram Bot",
                        subtitle = state.telegramChatId.ifBlank { "Belum diatur" },
                        checked = settings.telegramEnabled,
                        onCheckedChange = viewModel::setTelegramEnabled,
                        expanded = expanded == CHANNEL_TELEGRAM,
                        onToggleExpand = { expanded = if (expanded == CHANNEL_TELEGRAM) null else CHANNEL_TELEGRAM },
                    )
                    if (expanded == CHANNEL_TELEGRAM) {
                        V2Divider()
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ChannelField(
                                label = "Token bot (tersamar)",
                                helper = "Diambil dari @BotFather \u00b7 tidak pernah ikut diekspor",
                                value = state.telegramToken,
                                onValueChange = viewModel::onTelegramTokenChange,
                                placeholder = "123456:ABC...",
                                mono = true,
                                masked = true,
                            )
                            ChannelField(
                                label = "Chat ID",
                                helper = "ID chat atau grup tujuan pesan",
                                value = state.telegramChatId,
                                onValueChange = viewModel::onTelegramChatIdChange,
                                placeholder = "123456789",
                                mono = true,
                                errorText = state.telegramError,
                            )
                            SecondaryButton(
                                text = if (state.telegramTest == ChannelTestState.Sending) "Mengirim..." else "Tes kirim",
                                onClick = viewModel::testTelegram,
                                enabled = state.telegramToken.isNotBlank() &&
                                    state.telegramChatId.isNotBlank() &&
                                    state.telegramTest != ChannelTestState.Sending,
                                icon = Ic.Send,
                            )
                            TestResultRow(state.telegramTest)
                        }
                    }
                }

                // --- Email: belum ada pengirim email di build ini ---
                V2Card(padding = PaddingValues(0.dp)) {
                    ChannelHeaderRow(
                        icon = Ic.Email,
                        title = "Email",
                        subtitle = "Belum didukung di build ini",
                        subtitleColor = c.onSurfaceMuted,
                        checked = false,
                        onCheckedChange = null,
                        expanded = false,
                        onToggleExpand = null,
                    )
                }

                // --- Discord Webhook: belum ada pengirim Discord di build ini ---
                V2Card(padding = PaddingValues(0.dp)) {
                    ChannelHeaderRow(
                        icon = Ic.Forum,
                        title = "Discord Webhook",
                        subtitle = "Belum didukung di build ini",
                        subtitleColor = c.onSurfaceMuted,
                        checked = false,
                        onCheckedChange = null,
                        expanded = false,
                        onToggleExpand = null,
                    )
                }

                // --- Webhook Kustom ---
                V2Card(padding = PaddingValues(0.dp)) {
                    ChannelHeaderRow(
                        icon = Ic.Webhook,
                        title = "Webhook Kustom",
                        subtitle = state.webhookUrl.ifBlank { "Belum diatur" },
                        checked = settings.webhookEnabled,
                        onCheckedChange = viewModel::setWebhookEnabled,
                        expanded = expanded == CHANNEL_WEBHOOK,
                        onToggleExpand = { expanded = if (expanded == CHANNEL_WEBHOOK) null else CHANNEL_WEBHOOK },
                    )
                    if (expanded == CHANNEL_WEBHOOK) {
                        V2Divider()
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("POST JSON ke URL https milikmu.", style = AppText.bodyMd, color = c.onSurfaceMuted)
                            ChannelField(
                                label = "URL Webhook",
                                helper = "http:// hanya diizinkan lewat konfirmasi untuk jaringan lokal",
                                value = state.webhookUrl,
                                onValueChange = viewModel::onWebhookUrlChange,
                                placeholder = "https://contoh.com/webhook",
                                mono = true,
                                errorText = state.webhookError,
                            )
                            ChannelField(
                                label = "Nama header (opsional)",
                                helper = null,
                                value = state.webhookHeaderName,
                                onValueChange = viewModel::onWebhookHeaderNameChange,
                                placeholder = "Authorization",
                                mono = true,
                            )
                            ChannelField(
                                label = "Nilai header (tersamar)",
                                helper = "Disimpan di SecretStore \u00b7 tidak pernah diekspor",
                                value = state.webhookHeaderValue,
                                onValueChange = viewModel::onWebhookHeaderValueChange,
                                placeholder = "Bearer ...",
                                mono = true,
                                masked = true,
                            )
                            SecondaryButton(
                                text = if (state.webhookTest == ChannelTestState.Sending) "Mengirim..." else "Tes kirim",
                                onClick = viewModel::testWebhook,
                                enabled = state.webhookUrl.isNotBlank() &&
                                    state.webhookTest != ChannelTestState.Sending,
                                icon = Ic.Send,
                            )
                            TestResultRow(state.webhookTest)
                        }
                    }
                }

                InfoNote(
                    "Rahasia tersamar dan disimpan aman di perangkat. Pengiriman terjadi saat worker atau cek berjalan di perangkat, jadi notifikasi tidak real-time bila aplikasi dimatikan sistem. Satu event dikirim maksimal sekali per saluran.",
                )
            }

            Column(Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding()) {
                V2Divider()
                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    PrimaryButton(
                        text = "Kirim Peringatan Tes",
                        onClick = viewModel::testAllEnabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    if (state.pendingHttpAction != null) {
        ConfirmDialog(
            title = "Pakai http://?",
            message = "Koneksi http:// tidak terenkripsi dan hanya cocok untuk jaringan lokal tepercaya. Lanjutkan mengirim data ke alamat ini?",
            confirmText = "Lanjutkan",
            dismissText = "Batal",
            destructive = false,
            onConfirm = viewModel::confirmHttp,
            onDismiss = viewModel::cancelHttp,
        )
    }
}

@Composable
private fun ChannelHeaderRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    expanded: Boolean,
    onToggleExpand: (() -> Unit)?,
    subtitleColor: androidx.compose.ui.graphics.Color? = null,
) {
    val c = MaterialTheme.upWatchColors
    val rowModifier = if (onToggleExpand != null) {
        Modifier.fillMaxWidth().clickable(onClick = onToggleExpand)
    } else {
        Modifier.fillMaxWidth()
    }
    Row(
        modifier = rowModifier.padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon = icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = AppText.titleMd, color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    subtitle,
                    style = AppText.monoSm,
                    color = subtitleColor ?: c.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (onToggleExpand != null) {
                    Icon(
                        imageVector = if (expanded) Ic.ExpandLess else Ic.ExpandMore,
                        contentDescription = if (expanded) "Tutup pengaturan" else "Buka pengaturan",
                        tint = c.onSurfaceMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        V2Switch(
            checked = checked,
            onCheckedChange = onCheckedChange ?: {},
            enabled = onCheckedChange != null,
        )
    }
}

@Composable
private fun ChannelField(
    label: String,
    helper: String?,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    mono: Boolean,
    masked: Boolean = false,
    errorText: String? = null,
) {
    val c = MaterialTheme.upWatchColors
    Column {
        Text(label, style = AppText.labelMd, color = c.onSurface)
        if (helper != null) {
            Text(helper, style = AppText.labelSm, color = c.onSurfaceMuted)
        }
        Spacer(Modifier.height(6.dp))
        V2TextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            mono = mono,
            isError = errorText != null,
            keyboardType = KeyboardType.Uri,
            visualTransformation = if (masked) remember { PartialMaskVisualTransformation() } else androidx.compose.ui.text.input.VisualTransformation.None,
        )
        if (errorText != null) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(Ic.Warning, contentDescription = null, tint = c.statusDown, modifier = Modifier.size(14.dp).padding(top = 1.dp))
                Spacer(Modifier.width(4.dp))
                Text(errorText, style = AppText.labelMd, color = c.statusDown)
            }
        }
    }
}

@Composable
private fun TestResultRow(state: ChannelTestState?) {
    if (state !is ChannelTestState.Done) return
    val c = MaterialTheme.upWatchColors
    val color = if (state.ok) c.statusNormal else c.statusDown
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = if (state.ok) Ic.CheckCircle else Ic.Warning,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp).padding(top = 1.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(state.message, style = AppText.labelMd, color = color)
    }
}

private fun notificationsAllowed(context: Context): Boolean {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    val enabled = manager?.areNotificationsEnabled() ?: true
    if (Build.VERSION.SDK_INT >= 33) {
        val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return enabled && granted
    }
    return enabled
}

private fun openNotificationSettings(context: Context) {
    val direct = Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
    }
    if (runCatching { context.startActivity(direct) }.isSuccess) return
    val fallback = Intent(
        AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    )
    runCatching { context.startActivity(fallback) }
}
