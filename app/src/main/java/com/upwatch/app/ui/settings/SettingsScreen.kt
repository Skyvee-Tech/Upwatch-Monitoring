package com.upwatch.app.ui.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.BuildConfig
import com.upwatch.app.R
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.SettingsOptions
import com.upwatch.app.domain.model.ThemeMode
import com.upwatch.app.notifications.MonitorNotifier
import com.upwatch.app.ui.components.SectionHeader
import com.upwatch.app.ui.monitor.ChoiceChip
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors

/**
 * Layar Pengaturan penuh (PRD §10.4-E): Tampilan, Pengecekan, Notifikasi, Data,
 * Debug (hanya BuildConfig.DEBUG), dan Tentang. Semua perubahan langsung tersimpan ke DataStore.
 */
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) {
        SettingsPreviewContent(modifier = modifier)
        return
    }
    SettingsRoute(modifier = modifier)
}

@Composable
private fun SettingsRoute(modifier: Modifier) {
    val viewModel: SettingsViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var notificationsEnabled by remember { mutableStateOf(MonitorNotifier.areNotificationsEnabled(context)) }

    // Izin bisa berubah dari pengaturan sistem; segarkan status tiap layar kembali tampil.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsEnabled = MonitorNotifier.areNotificationsEnabled(context)
    }

    SettingsScreenContent(
        uiState = uiState,
        notificationsEnabled = notificationsEnabled,
        versionName = BuildConfig.VERSION_NAME,
        showDebugTools = BuildConfig.DEBUG,
        onThemeModeChange = viewModel::setThemeMode,
        onDefaultIntervalChange = viewModel::setDefaultIntervalMinutes,
        onLiveModeEnabledChange = viewModel::setLiveModeEnabled,
        onLiveModeIntervalChange = viewModel::setLiveModeIntervalSec,
        onNotifyOnDownChange = viewModel::setNotifyOnDown,
        onNotifyOnRecoveryChange = viewModel::setNotifyOnRecovery,
        onNotifyOnSlowChange = viewModel::setNotifyOnSlow,
        onRetentionDaysChange = viewModel::setRetentionDays,
        onClearHistory = viewModel::clearHistory,
        onSeedDemoData = viewModel::seedDemoData,
        onDeleteDemoData = viewModel::deleteDemoData,
        onOpenNotificationSettings = { openNotificationSettings(context) },
        onOpenBatterySettings = { openBatterySettings(context) },
        onMessageShown = viewModel::messageShown,
        modifier = modifier,
    )
}

private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    // Beberapa OEM nggak punya halaman ini; jangan sampai tap tombol bikin crash.
    runCatching { context.startActivity(intent) }
}

private fun openBatterySettings(context: Context) {
    // Nggak butuh izin khusus; tetap dijaga kalau OEM menghilangkan layar Settings ini.
    runCatching {
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }
}

/** Isi Pengaturan tanpa ViewModel/context supaya bisa di-preview dan dites per state. */
@Composable
internal fun SettingsScreenContent(
    uiState: SettingsUiState,
    notificationsEnabled: Boolean,
    versionName: String,
    showDebugTools: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDefaultIntervalChange: (Int) -> Unit,
    onLiveModeEnabledChange: (Boolean) -> Unit,
    onLiveModeIntervalChange: (Int) -> Unit,
    onNotifyOnDownChange: (Boolean) -> Unit,
    onNotifyOnRecoveryChange: (Boolean) -> Unit,
    onNotifyOnSlowChange: (Boolean) -> Unit,
    onRetentionDaysChange: (Int) -> Unit,
    onClearHistory: () -> Unit,
    onSeedDemoData: () -> Unit,
    onDeleteDemoData: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val settings = uiState.settings
    val snackbarHostState = remember { SnackbarHostState() }
    var showClearHistoryDialog by rememberSaveable { mutableStateOf(false) }

    val messageText = when (val message = uiState.message) {
        null -> null
        SettingsMessage.Error -> stringResource(R.string.settings_message_error)
        SettingsMessage.HistoryCleared -> stringResource(R.string.settings_message_history_cleared)
        is SettingsMessage.DemoSeeded -> stringResource(R.string.settings_message_demo_seeded, message.monitorCount)
        is SettingsMessage.DemoDeleted -> stringResource(R.string.settings_message_demo_deleted, message.monitorCount)
    }
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        // Scaffold luar (UpWatchNavApp) sudah pasang inset; jangan dobel padding.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = colors.surfaceElevated,
                    contentColor = colors.onSurface,
                    dismissActionContentColor = colors.onSurfaceMuted,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                )
            }

            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                SettingsCard {
                    CardLabel(stringResource(R.string.settings_theme_label))
                    SettingsSegmentedRow(
                        options = ThemeMode.entries,
                        selected = settings.themeMode,
                        label = { mode -> stringResource(mode.labelRes()) },
                        onSelect = onThemeModeChange,
                    )
                    Text(
                        text = stringResource(R.string.settings_theme_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_checking)) {
                SettingsCard {
                    CardLabel(stringResource(R.string.settings_default_interval_label))
                    OptionGrid(
                        options = SettingsOptions.DefaultIntervalMinutes,
                        selected = settings.defaultIntervalMinutes,
                        label = { minutes -> stringResource(R.string.settings_interval_minutes, minutes) },
                        onSelect = onDefaultIntervalChange,
                    )
                    Text(
                        text = stringResource(R.string.settings_default_interval_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted,
                    )
                    HorizontalDivider(color = colors.outline)
                    ToggleRow(
                        title = stringResource(R.string.settings_live_mode_title),
                        description = stringResource(R.string.settings_live_mode_body),
                        checked = settings.liveModeEnabled,
                        onCheckedChange = onLiveModeEnabledChange,
                    )
                    if (settings.liveModeEnabled) {
                        CardLabel(stringResource(R.string.settings_live_interval_label))
                        OptionGrid(
                            options = SettingsOptions.LiveModeIntervalSec,
                            selected = settings.liveModeIntervalSec,
                            label = { seconds ->
                                stringResource(R.string.settings_live_interval_seconds, seconds)
                            },
                            onSelect = onLiveModeIntervalChange,
                        )
                    }
                }
                BatteryOptimizationCard(onOpenBatterySettings = onOpenBatterySettings)
            }

            SettingsSection(title = stringResource(R.string.settings_section_notifications)) {
                SettingsCard {
                    ToggleRow(
                        title = stringResource(R.string.settings_notify_down_title),
                        description = stringResource(R.string.settings_notify_down_body),
                        checked = settings.notifyOnDown,
                        onCheckedChange = onNotifyOnDownChange,
                    )
                    ToggleRow(
                        title = stringResource(R.string.settings_notify_recovery_title),
                        description = stringResource(R.string.settings_notify_recovery_body),
                        checked = settings.notifyOnRecovery,
                        onCheckedChange = onNotifyOnRecoveryChange,
                    )
                    ToggleRow(
                        title = stringResource(R.string.settings_notify_slow_title),
                        description = stringResource(R.string.settings_notify_slow_body),
                        checked = settings.notifyOnSlow,
                        onCheckedChange = onNotifyOnSlowChange,
                    )
                    HorizontalDivider(color = colors.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (notificationsEnabled) {
                                Icons.Outlined.NotificationsActive
                            } else {
                                Icons.Outlined.NotificationsOff
                            },
                            contentDescription = null,
                            tint = if (notificationsEnabled) colors.up else colors.down,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(
                                if (notificationsEnabled) {
                                    R.string.settings_permission_allowed
                                } else {
                                    R.string.settings_permission_denied
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (notificationsEnabled) colors.onSurfaceMuted else colors.down,
                        )
                    }
                    TextButton(
                        onClick = onOpenNotificationSettings,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_permission_open),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface,
                        )
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_data)) {
                SettingsCard {
                    CardLabel(stringResource(R.string.settings_retention_label))
                    OptionGrid(
                        options = SettingsOptions.RetentionDays,
                        selected = settings.retentionDays,
                        label = { days -> stringResource(R.string.settings_retention_days, days) },
                        onSelect = onRetentionDaysChange,
                    )
                    Text(
                        text = stringResource(R.string.settings_retention_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted,
                    )
                    HorizontalDivider(color = colors.outline)
                    Text(
                        text = stringResource(R.string.settings_clear_history_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted,
                    )
                    TextButton(
                        onClick = { showClearHistoryDialog = true },
                        enabled = !uiState.isClearingHistory,
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = colors.down,
                            disabledContentColor = colors.onSurfaceMuted,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(
                                if (uiState.isClearingHistory) {
                                    R.string.settings_clear_history_clearing
                                } else {
                                    R.string.settings_clear_history_button
                                },
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            if (showDebugTools) {
                SettingsSection(title = stringResource(R.string.settings_section_debug)) {
                    SettingsCard {
                        Text(
                            text = stringResource(R.string.settings_debug_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceMuted,
                        )
                        TextButton(
                            onClick = onSeedDemoData,
                            enabled = !uiState.isDemoBusy,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_debug_seed),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (uiState.isDemoBusy) colors.onSurfaceMuted else colors.onSurface,
                            )
                        }
                        TextButton(
                            onClick = onDeleteDemoData,
                            enabled = !uiState.isDemoBusy,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_debug_delete),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (uiState.isDemoBusy) colors.onSurfaceMuted else colors.onSurface,
                            )
                        }
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_about)) {
                SettingsCard {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_about_version, versionName),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted,
                    )
                    Text(
                        text = stringResource(R.string.settings_about_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted,
                    )
                }
            }
        }

        if (showClearHistoryDialog) {
            ClearHistoryDialog(
                onConfirm = {
                    showClearHistoryDialog = false
                    onClearHistory()
                },
                onDismiss = { showClearHistoryDialog = false },
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = title)
        content()
    }
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun CardLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.upWatchColors.onSurfaceMuted,
    )
}

/** Segmented control 3+ pilihan dengan target sentuh 48dp (gaya sama dengan RangeSelector). */
@Composable
private fun <T> SettingsSegmentedRow(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val outerShape = RoundedCornerShape(12.dp)
    val segmentShape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(colors.surfaceElevated)
            .border(1.dp, colors.outline, outerShape)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(segmentShape)
                    .background(if (isSelected) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) colors.accent.copy(alpha = 0.50f) else Color.Transparent,
                        shape = segmentShape,
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) colors.onSurface else colors.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

/** Grid 2 kolom buat opsi 4 nilai (interval/retensi) supaya teks tetap utuh di font scale 1.3. */
@Composable
private fun <T> OptionGrid(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowOptions.forEach { option ->
                    ChoiceChip(
                        label = label(option),
                        selected = option == selected,
                        onClick = { onSelect(option) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    )
                }
                if (rowOptions.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceMuted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = colors.accent,
                checkedBorderColor = colors.accent,
                uncheckedThumbColor = colors.onSurfaceMuted,
                uncheckedTrackColor = colors.surfaceElevated,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }
}

@Composable
private fun BatteryOptimizationCard(onOpenBatterySettings: () -> Unit) {
    val colors = MaterialTheme.upWatchColors
    SettingsCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.BatteryAlert,
                contentDescription = null,
                tint = colors.degraded,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(R.string.settings_battery_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
        }
        Text(
            text = stringResource(R.string.settings_battery_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceMuted,
        )
        TextButton(
            onClick = onOpenBatterySettings,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_battery_button),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
            )
        }
    }
}

@Composable
private fun ClearHistoryDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.upWatchColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceMuted,
        title = {
            Text(
                text = stringResource(R.string.settings_clear_history_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.settings_clear_history_dialog_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.down),
            ) {
                Text(
                    text = stringResource(R.string.settings_clear_history_confirm),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurface),
            ) {
                Text(
                    text = stringResource(R.string.delete_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
    )
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.DARK -> R.string.settings_theme_dark
    ThemeMode.LIGHT -> R.string.settings_theme_light
}

@Composable
private fun SettingsPreviewContent(
    modifier: Modifier = Modifier,
    uiState: SettingsUiState = SettingsUiState(
        settings = AppSettings(
            themeMode = ThemeMode.DARK,
            defaultIntervalMinutes = 30,
            liveModeEnabled = true,
            liveModeIntervalSec = 60,
            notifyOnSlow = true,
            retentionDays = 90,
        ),
    ),
    notificationsEnabled: Boolean = true,
    showDebugTools: Boolean = true,
) {
    UpWatchTheme {
        SettingsScreenContent(
            uiState = uiState,
            notificationsEnabled = notificationsEnabled,
            versionName = "1.0",
            showDebugTools = showDebugTools,
            onThemeModeChange = {},
            onDefaultIntervalChange = {},
            onLiveModeEnabledChange = {},
            onLiveModeIntervalChange = {},
            onNotifyOnDownChange = {},
            onNotifyOnRecoveryChange = {},
            onNotifyOnSlowChange = {},
            onRetentionDaysChange = {},
            onClearHistory = {},
            onSeedDemoData = {},
            onDeleteDemoData = {},
            onOpenNotificationSettings = {},
            onOpenBatterySettings = {},
            onMessageShown = {},
            modifier = modifier,
        )
    }
}

@ThemePreviews
@Composable
private fun SettingsScreenPreview() {
    SettingsPreviewContent()
}

@ThemePreviews
@Composable
private fun SettingsDefaultPreview() {
    // Default PRD + izin notifikasi mati + tanpa seksi Debug (gambaran build release).
    SettingsPreviewContent(
        uiState = SettingsUiState(),
        notificationsEnabled = false,
        showDebugTools = false,
    )
}

@ThemePreviews
@Composable
private fun ClearHistoryDialogPreview() {
    UpWatchTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.upWatchColors.background)
                .padding(16.dp),
        ) {
            ClearHistoryDialog(onConfirm = {}, onDismiss = {})
        }
    }
}
