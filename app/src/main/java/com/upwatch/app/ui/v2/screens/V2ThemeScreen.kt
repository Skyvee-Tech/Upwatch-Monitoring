package com.upwatch.app.ui.v2.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.model.StatusColorSlot
import com.upwatch.app.domain.model.ThemeMode
import com.upwatch.app.ui.theme.AccentPreset
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.V2ThemeViewModel
import com.upwatch.app.ui.v2.kit.AccentSegmented
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.BrandWordmark
import com.upwatch.app.ui.v2.kit.Chevron
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.ToggleRow
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2Modal
import com.upwatch.app.ui.v2.kit.V2TextField
import java.util.Locale

private val ThemeModeOptions = listOf("Sistem", "Terang", "Gelap")

/** Warna pengganti status yang bisa dipilih user (disimpan sebagai ARGB). */
private val StatusColorSwatches: List<Long> = listOf(
    0xFF3FB97AL, 0xFF22C55EL, 0xFF16A34AL, 0xFF0EA5E9L,
    0xFF3B82F6L, 0xFF6366F1L, 0xFF8B5CF6L, 0xFFEC4899L,
    0xFFE0A526L, 0xFFF59E0BL, 0xFFF97316L, 0xFFF0434BL,
    0xFFEF4444L, 0xFFDC2626L, 0xFF8E8E93L, 0xFF9A9AA0L,
)

private fun hexOf(argb: Long): String =
    String.format(Locale.US, "#%06X", 0xFFFFFF and argb.toInt())

private fun modeIndex(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> 0
    ThemeMode.LIGHT -> 1
    ThemeMode.DARK -> 2
}

/** Layar Tema & Warna: pratinjau, mode, AMOLED, warna dinamis, aksen preset/kustom, dan warna status. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun V2ThemeScreen(
    onBack: () -> Unit,
    viewModel: V2ThemeViewModel = hiltViewModel(),
) {
    val c = MaterialTheme.upWatchColors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val dark = c.dark
    val snackbar = remember { SnackbarHostState() }
    var statusExpanded by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<StatusColorSlot?>(null) }

    V2SnackbarEffect(state.message, snackbar, viewModel::messageShown)

    Box(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.fillMaxSize()) {
            BackTopBar(title = "Tema & Warna", onBack = onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ThemePreviewCard()
                Text("Pratinjau langsung", style = AppText.labelMd, color = c.onSurfaceMuted)

                Text("Mode tema", style = AppText.titleMd, color = c.onSurface)
                AccentSegmented(
                    options = ThemeModeOptions,
                    selectedIndex = modeIndex(settings.themeMode),
                    onSelect = { index ->
                        val mode = when (index) {
                            0 -> ThemeMode.SYSTEM
                            1 -> ThemeMode.LIGHT
                            else -> ThemeMode.DARK
                        }
                        viewModel.setThemeMode(mode)
                    },
                )

                V2Card(padding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp)) {
                    ToggleRow(
                        title = "Hitam pekat (AMOLED)",
                        subtitle = "Hemat baterai di layar OLED",
                        checked = settings.amoled,
                        onCheckedChange = viewModel::setAmoled,
                    )
                }

                Text("Warna dinamis", style = AppText.titleMd, color = c.onSurface)
                V2Card(padding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp)) {
                    ToggleRow(
                        title = "Ikuti warna wallpaper",
                        subtitle = "Android 12 ke atas. Mematikan pilihan warna aksen di bawah.",
                        checked = settings.dynamicColor,
                        onCheckedChange = viewModel::setDynamicColor,
                    )
                }

                // --- Warna aksen ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Warna aksen", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
                    Text(hexOf(settings.accentArgb), style = AppText.monoSm, color = c.onSurfaceMuted)
                }
                if (settings.dynamicColor) {
                    Text(
                        "Pilihan aksen manual dinonaktifkan karena mengikuti warna wallpaper.",
                        style = AppText.labelMd,
                        color = c.onSurfaceMuted,
                    )
                }
                val selectedPreset = AccentPreset.fromStoredArgb(settings.accentArgb)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentPreset.entries.chunked(3).forEach { rowPresets ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowPresets.forEach { preset ->
                                AccentSwatchCard(
                                    preset = preset,
                                    selected = selectedPreset == preset,
                                    dark = dark,
                                    enabled = !settings.dynamicColor,
                                    onClick = { viewModel.setAccent(preset.darkArgb) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - rowPresets.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // --- Warna kustom ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = Ic.Palette, size = 36.dp, iconSize = 18.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Kustom", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(settings.accentArgb))
                            .border(1.dp, c.outline, RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.width(10.dp))
                    SecondaryButton(
                        text = "Simpan warna",
                        onClick = { viewModel.saveCustomColor(settings.accentArgb) },
                        enabled = !settings.dynamicColor,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("Tersimpan (maks. 5)", style = AppText.labelMd, color = c.onSurfaceMuted)
                if (settings.savedCustomColors.isEmpty()) {
                    Text("-", style = AppText.bodyMd, color = c.onSurfaceMuted)
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        settings.savedCustomColors.forEach { argb ->
                            val shape = RoundedCornerShape(999.dp)
                            Row(
                                modifier = Modifier
                                    .clip(shape)
                                    .background(c.surfaceContainer)
                                    .border(1.dp, c.outline, shape)
                                    .clickable(enabled = !settings.dynamicColor) { viewModel.setAccent(argb) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb)),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(hexOf(argb), style = AppText.monoXs, color = c.onSurface)
                            }
                        }
                    }
                }

                // --- Penjaga kontras ---
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (c.contrastAdjusted) Ic.Warning else Ic.CheckCircle,
                        contentDescription = null,
                        tint = if (c.contrastAdjusted) c.statusSlow else c.statusNormal,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (c.contrastAdjusted) "Kontras: disesuaikan otomatis" else "Kontras: Bagus",
                        style = AppText.bodyMd,
                        color = c.onSurface,
                    )
                }

                // --- Warna status (lanjutan) ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { statusExpanded = !statusExpanded }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Warna status (lanjutan)", style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = if (statusExpanded) Ic.ExpandLess else Ic.ExpandMore,
                        contentDescription = null,
                        tint = c.onSurfaceMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (statusExpanded) {
                    val slotColors = listOf(
                        StatusColorSlot.NORMAL to c.statusNormal,
                        StatusColorSlot.SLOW to c.statusSlow,
                        StatusColorSlot.DOWN to c.statusDown,
                        StatusColorSlot.PAUSED to c.statusPaused,
                    )
                    V2ListCard {
                        slotColors.forEachIndexed { index, (slot, color) ->
                            if (index > 0) V2Divider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingSlot = slot }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(slot.label, style = AppText.titleMd, color = c.onSurface, modifier = Modifier.weight(1f))
                                Text(hexOf(color.toArgb().toLong()), style = AppText.monoSm, color = c.onSurfaceMuted)
                                Spacer(Modifier.width(8.dp))
                                Chevron()
                            }
                        }
                    }
                    Text(
                        "Disarankan tetap beda dari warna aksen supaya status mudah dibedakan. Override tetap melewati penjaga kontras.",
                        style = AppText.labelSm,
                        color = c.onSurfaceMuted,
                    )
                    V2Card(padding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp)) {
                        ToggleRow(
                            title = "Palet ramah buta warna",
                            checked = settings.colorBlindSafe,
                            onCheckedChange = viewModel::setColorBlindSafe,
                        )
                    }
                    SecondaryButton(
                        text = "Kembalikan ke default",
                        onClick = viewModel::resetStatusColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    editingSlot?.let { slot ->
        StatusColorDialog(
            slot = slot,
            onPick = { argb ->
                viewModel.setStatusColor(slot, argb)
                editingSlot = null
            },
            onDismiss = { editingSlot = null },
        )
    }
}

@Composable
private fun ThemePreviewCard() {
    val c = MaterialTheme.upWatchColors
    V2Card(padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandWordmark(style = AppText.titleMd)
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(c.primary)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Cek Sekarang", style = AppText.labelSm, color = c.onPrimary)
            }
        }
        Spacer(Modifier.height(12.dp))
        PreviewMonitorRow(
            name = "api.example.com",
            statusText = "Normal \u00b7 142 ms",
            statusColor = c.statusNormal,
            isDown = false,
        )
        Spacer(Modifier.height(8.dp))
        PreviewMonitorRow(
            name = "blog.example.org",
            statusText = "Down",
            statusColor = c.statusDown,
            isDown = true,
        )
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            PreviewNavItem(icon = Ic.Home, label = "Home", selected = true)
            PreviewNavItem(icon = Ic.Folder, label = "Grup", selected = false)
            PreviewNavItem(icon = Ic.BarChart, label = "Statistik", selected = false)
            PreviewNavItem(icon = Ic.Settings, label = "Pengaturan", selected = false)
        }
    }
}

@Composable
private fun PreviewNavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean) {
    val c = MaterialTheme.upWatchColors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) c.primary else c.onSurfaceMuted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(label, style = AppText.labelSm, color = if (selected) c.primary else c.onSurfaceMuted)
    }
}

@Composable
private fun PreviewMonitorRow(name: String, statusText: String, statusColor: Color, isDown: Boolean) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isDown) c.errorContainer else c.surfaceContainer)
            .border(1.dp, if (isDown) c.errorBorder else c.outline, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            name,
            style = AppText.monoSm,
            color = c.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = if (isDown) Ic.Warning else Ic.CheckCircle,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(statusText, style = AppText.labelMd, color = if (isDown) c.statusDown else c.onSurface)
    }
}

@Composable
private fun AccentSwatchCard(
    preset: AccentPreset,
    selected: Boolean,
    dark: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(12.dp)
    val swatch = Color(if (dark) preset.darkArgb else preset.lightArgb)
    val borderColor = when {
        !enabled -> c.outline
        selected -> c.onSurface
        else -> c.outline
    }
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (selected) c.surfaceContainerHigh else c.surfaceContainer)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (enabled) swatch else swatch.copy(alpha = 0.45f))
                .border(1.dp, c.outline, RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            if (preset == AccentPreset.MONOKROM) "Putih" else preset.label,
            style = AppText.labelMd,
            color = if (enabled) c.onSurface else c.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusColorDialog(
    slot: StatusColorSlot,
    onPick: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    V2Modal(onDismissRequest = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = Ic.Palette, tint = c.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Warna ${slot.label}", style = AppText.titleLg, color = c.onSurface)
                Text("Pilih warna untuk status ${slot.label}.", style = AppText.bodyMd, color = c.onSurfaceMuted)
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusColorSwatches.chunked(4).forEach { rowColors ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    rowColors.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(argb))
                                .border(1.dp, c.outline, RoundedCornerShape(12.dp))
                                .clickable { onPick(argb) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(
                text = "Pakai default",
                onClick = { onPick(null) },
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = "Batal",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
