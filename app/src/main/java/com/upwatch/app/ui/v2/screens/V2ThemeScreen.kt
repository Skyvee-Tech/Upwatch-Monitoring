package com.upwatch.app.ui.v2.screens

import android.app.ActivityManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.R
import com.upwatch.app.domain.logic.ColorPickerLogic
import com.upwatch.app.domain.logic.DevicePerformance
import com.upwatch.app.domain.logic.HsvColor
import com.upwatch.app.domain.model.AppBackgroundOption
import com.upwatch.app.domain.model.LauncherIconOption
import com.upwatch.app.domain.model.SettingsOptions
import com.upwatch.app.domain.model.StatusColorSlot
import com.upwatch.app.domain.model.ThemeMode
import com.upwatch.app.ui.theme.AccentPreset
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.V2ThemeViewModel
import com.upwatch.app.ui.v2.kit.AccentSegmented
import com.upwatch.app.ui.v2.kit.AppBackground
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.BrandWordmark
import com.upwatch.app.ui.v2.kit.Chevron
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.ToggleRow
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2Modal
import com.upwatch.app.ui.v2.kit.V2Switch
import com.upwatch.app.ui.v2.kit.V2TextField
import kotlin.math.roundToInt

private val ThemeModeOptions = listOf("Sistem", "Terang", "Gelap")

/** Warna pengganti status yang bisa dipilih user (disimpan sebagai ARGB). */
private val StatusColorSwatches: List<Long> = listOf(
    0xFF3FB97AL, 0xFF22C55EL, 0xFF16A34AL, 0xFF0EA5E9L,
    0xFF3B82F6L, 0xFF6366F1L, 0xFF8B5CF6L, 0xFFEC4899L,
    0xFFE0A526L, 0xFFF59E0BL, 0xFFF97316L, 0xFFF0434BL,
    0xFFEF4444L, 0xFFDC2626L, 0xFF8E8E93L, 0xFF9A9AA0L,
)

private fun hexOf(argb: Long): String = ColorPickerLogic.hexOf(argb)

private fun modeIndex(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> 0
    ThemeMode.LIGHT -> 1
    ThemeMode.DARK -> 2
}

/** Layar Tema & Warna: pratinjau, mode, AMOLED, warna dinamis, aksen + pemilih HSV, latar & ikon. */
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
    var statusExpanded by remember { mutableStateOf(true) }
    var editingSlot by remember { mutableStateOf<StatusColorSlot?>(null) }
    var navOpacityDraft by remember(settings.navOpacityPercent) {
        mutableStateOf(settings.navOpacityPercent.toFloat())
    }
    val lowSpecDevice = rememberLowSpecDevice()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.pickBackgroundPhoto(uri)
    }

    V2SnackbarEffect(state.message, snackbar, viewModel::messageShown)

    Box(Modifier.fillMaxSize()) {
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
                Text("Pratinjau langsung", style = AppText.labelMd, color = c.onSurface)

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

                V2Card(padding = PaddingValues(vertical = 6.dp)) {
                    ToggleRow(
                        title = "Hitam pekat (AMOLED)",
                        subtitle = if (dark) "Hemat baterai di layar OLED" else "Hanya berlaku saat tema efektif gelap",
                        checked = settings.amoled,
                        enabled = dark,
                        onCheckedChange = viewModel::setAmoled,
                    )
                }

                Text("Warna dinamis", style = AppText.titleMd, color = c.onSurface)
                V2Card(padding = PaddingValues(vertical = 6.dp)) {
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
                val presetsAndCustom = AccentPreset.entries.toList()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetsAndCustom.chunked(3).forEachIndexed { rowIndex, rowPresets ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowPresets.forEach { preset ->
                                AccentSwatchCard(
                                    preset = preset,
                                    selected = selectedPreset == preset,
                                    dark = dark,
                                    enabled = !settings.dynamicColor,
                                    onClick = { viewModel.setAccent(if (dark) preset.darkArgb else preset.lightArgb) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            // Baris terakhir punya 2 preset; slot ketiga untuk ubin Kustom.
                            if (rowPresets.size == 2) {
                                CustomAccentSwatch(
                                    selected = selectedPreset == null,
                                    enabled = !settings.dynamicColor,
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                repeat(3 - rowPresets.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                // --- Pemilih warna kustom (HSV + hex) ---
                key(settings.accentArgb) {
                    ColorPickerPanel(
                        initialArgb = settings.accentArgb,
                        enabled = !settings.dynamicColor,
                        adjusted = c.contrastAdjusted,
                        savedColors = settings.savedCustomColors,
                        onSave = viewModel::saveCustomColor,
                        onApplySaved = viewModel::setAccent,
                    )
                }

                // --- Warna status (lanjutan) di dalam kartu ---
                V2Card(padding = PaddingValues(0.dp)) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { statusExpanded = !statusExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Warna status (lanjutan)",
                                style = AppText.titleMd,
                                color = c.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (statusExpanded) Ic.ExpandLess else Ic.ExpandMore,
                                contentDescription = null,
                                tint = c.onSurfaceMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (statusExpanded) {
                            V2Divider()
                            val slotColors = listOf(
                                StatusColorSlot.NORMAL to c.statusNormal,
                                StatusColorSlot.SLOW to c.statusSlow,
                                StatusColorSlot.DOWN to c.statusDown,
                                StatusColorSlot.PAUSED to c.statusPaused,
                            )
                            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                slotColors.forEach { (slot, color) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { editingSlot = slot }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(color)
                                                .border(1.dp, c.outline, RoundedCornerShape(6.dp)),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(slot.label, style = AppText.bodyMd, color = c.onSurface, modifier = Modifier.weight(1f))
                                        Text(hexOf(color.toArgb().toLong()), style = AppText.monoSm, color = c.onSurfaceMuted)
                                        Spacer(Modifier.width(8.dp))
                                        Chevron()
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Disarankan tetap beda dari warna aksen supaya status mudah dibedakan. " +
                                        "Override tetap melewati penjaga kontras.",
                                    style = AppText.bodyMd,
                                    color = c.onSurfaceMuted,
                                )
                                Spacer(Modifier.height(10.dp))
                                V2Divider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Palet ramah buta warna",
                                        style = AppText.bodyMd,
                                        color = c.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    V2Switch(
                                        checked = settings.colorBlindSafe,
                                        onCheckedChange = viewModel::setColorBlindSafe,
                                    )
                                }
                            }
                        }
                    }
                }
                SecondaryButton(
                    text = "Kembalikan ke default",
                    onClick = viewModel::resetStatusColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                // --- Latar belakang aplikasi ---
                Text("Latar belakang aplikasi", style = AppText.titleMd, color = c.onSurface)
                Text(
                    "Pola bawaan mengikuti tema aktif (Terang, Gelap, AMOLED), atau pakai foto dari galeri.",
                    style = AppText.labelSm,
                    color = c.onSurfaceMuted,
                )
                AppBackgroundOption.entries.chunked(2).forEach { rowOptions ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        rowOptions.forEach { option ->
                            BackgroundOptionCard(
                                option = option,
                                selected = settings.backgroundId == option.id,
                                backgroundUpdatedAt = settings.backgroundUpdatedAt,
                                onClick = {
                                    if (option == AppBackgroundOption.CUSTOM) photoPicker.launch("image/*")
                                    else viewModel.setBackgroundId(option.id)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowOptions.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                // --- Opasitas dock bawah ---
                Text("Opasitas dock", style = AppText.titleMd, color = c.onSurface)
                Text(
                    "Atur seberapa tembus pandang latar dock navigasi bawah.",
                    style = AppText.labelSm,
                    color = c.onSurfaceMuted,
                )
                V2Card(padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Tingkat opasitas",
                                style = AppText.bodyMd,
                                color = c.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${navOpacityDraft.roundToInt()}%",
                                style = AppText.labelMd,
                                color = c.primary,
                            )
                        }
                        Slider(
                            value = navOpacityDraft,
                            onValueChange = { navOpacityDraft = it },
                            onValueChangeFinished = {
                                viewModel.setNavOpacity(navOpacityDraft.roundToInt())
                            },
                            valueRange = SettingsOptions.NAV_OPACITY_MIN.toFloat()..SettingsOptions.NAV_OPACITY_MAX.toFloat(),
                        )
                        Text(
                            "Makin rendah makin transparan, seperti kaca.",
                            style = AppText.labelSm,
                            color = c.onSurfaceMuted,
                        )
                    }
                }

                // --- Efek visual (di atas pilihan ikon) ---
                V2Card(padding = PaddingValues(vertical = 6.dp)) {
                    ToggleRow(
                        title = "Kurangi efek visual",
                        subtitle = "Mematikan animasi shimmer, transisi layar, dan efek kaca.",
                        checked = settings.reduceEffects,
                        onCheckedChange = viewModel::setReduceEffects,
                    )
                    if (lowSpecDevice && !settings.reduceEffects) {
                        V2Divider()
                        Text(
                            "Perangkat ini tergolong berspesifikasi rendah. Efek kaca dan animasi bisa terasa berat; " +
                                "aktifkan Kurangi efek visual bila terasa lambat.",
                            style = AppText.labelSm,
                            color = c.statusSlow,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }

                // --- Ikon launcher ---
                Text("Ikon launcher", style = AppText.titleMd, color = c.onSurface)
                Text(
                    "Ikon bawaan; launcher bisa memperbarui tampilan beberapa saat setelah dipilih.",
                    style = AppText.labelSm,
                    color = c.onSurfaceMuted,
                )
                V2Card(padding = PaddingValues(0.dp)) {
                    Column {
                        LauncherIconOption.entries.forEachIndexed { index, option ->
                            if (index > 0) V2Divider()
                            val selected = settings.launcherIconId == option.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable(enabled = !selected) { viewModel.setLauncherIcon(option.id) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LauncherIconPreview(option = option)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(option.label, style = AppText.titleMd, color = c.onSurface)
                                    Text(option.description, style = AppText.labelSm, color = c.onSurfaceMuted)
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Ic.CheckCircle,
                                        contentDescription = "Aktif",
                                        tint = c.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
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

/** Deteksi sekali per layar apakah perangkat berisiko berat menjalankan efek kaca/animasi. */
@Composable
private fun rememberLowSpecDevice(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        DevicePerformance.isLowSpec(
            totalRamBytes = info.totalMem,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            isLowRamDevice = am?.isLowRamDevice == true,
        )
    }
}

/** Pratinjau ikon launcher asli: latar + foreground adaptif sesuai resource tiap pilihan. */
@Composable
private fun LauncherIconPreview(option: LauncherIconOption, modifier: Modifier = Modifier) {
    val (backgroundRes, foregroundRes) = when (option) {
        LauncherIconOption.DEFAULT -> R.color.ic_launcher_background to R.drawable.ic_launcher_foreground
        LauncherIconOption.MONOKROM -> R.color.ic_launcher_monokrom_background to R.drawable.ic_launcher_monochrome
        LauncherIconOption.MERAH -> R.color.ic_launcher_merah_background to R.drawable.ic_launcher_monochrome
        LauncherIconOption.SIAN -> R.color.ic_launcher_sian_background to R.drawable.ic_launcher_foreground_dark
        LauncherIconOption.MALAM -> R.color.ic_launcher_malam_background to R.drawable.ic_launcher_foreground
    }
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colorResource(backgroundRes)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(foregroundRes),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun ThemePreviewCard() {
    val c = MaterialTheme.upWatchColors
    V2Card(padding = PaddingValues(16.dp)) {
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
    val borderColor = if (selected) c.onSurface else c.outline
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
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
private fun CustomAccentSwatch(
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) c.surfaceContainerHigh else c.surfaceContainer)
            .border(1.dp, if (selected) c.onSurface else c.outline, shape)
            .clickable(enabled = enabled) { }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(c.surfaceContainerHigh)
                .border(1.dp, c.outline, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Ic.Palette, contentDescription = null, tint = c.onSurface, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(
            "Kustom",
            style = AppText.labelMd,
            color = if (enabled) c.onSurface else c.onSurfaceMuted,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPickerPanel(
    initialArgb: Long,
    enabled: Boolean,
    adjusted: Boolean,
    savedColors: List<Long>,
    onSave: (Long) -> Unit,
    onApplySaved: (Long) -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    var hsv by remember { mutableStateOf(ColorPickerLogic.argbToHsv(initialArgb)) }
    var hexText by remember { mutableStateOf(ColorPickerLogic.hexOf(initialArgb)) }
    val draftArgb = ColorPickerLogic.hsvToArgb(hsv.hue, hsv.saturation, hsv.value)
    val hexValid = ColorPickerLogic.normalizeHex(hexText) != null

    V2Card(padding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Kotak saturasi (x) dan kecerahan (y).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, c.outline, RoundedCornerShape(12.dp))
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        awaitEachGesture {
                            fun apply(pos: Offset) {
                                val sat = (pos.x / size.width).coerceIn(0f, 1f)
                                val value = (1f - pos.y / size.height).coerceIn(0f, 1f)
                                hsv = hsv.copy(saturation = sat, value = value)
                                hexText = ColorPickerLogic.hexOf(
                                    ColorPickerLogic.hsvToArgb(hsv.hue, sat, value),
                                )
                            }
                            val down = awaitFirstDown(requireUnconsumed = false)
                            apply(down.position)
                            drag(down.id) { change ->
                                apply(change.position)
                                change.consume()
                            }
                        }
                    },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val hueColor = Color(ColorPickerLogic.hsvToArgb(hsv.hue, 1f, 1f))
                    drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val marker = Offset(
                        x = size.width * hsv.saturation,
                        y = size.height * (1f - hsv.value),
                    )
                    val radius = 8.dp.toPx()
                    drawCircle(Color.White, radius = radius, center = marker, style = Stroke(2.dp.toPx()))
                    drawCircle(Color(draftArgb), radius = radius - 2.dp.toPx(), center = marker)
                }
            }

            // Slider hue.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, c.outline, RoundedCornerShape(999.dp))
                    .pointerInput(enabled) {
                        if (!enabled) return@pointerInput
                        awaitEachGesture {
                            fun apply(pos: Offset) {
                                val hue = (pos.x / size.width).coerceIn(0f, 1f) * 360f
                                hsv = hsv.copy(hue = hue)
                                hexText = ColorPickerLogic.hexOf(
                                    ColorPickerLogic.hsvToArgb(hue, hsv.saturation, hsv.value),
                                )
                            }
                            val down = awaitFirstDown(requireUnconsumed = false)
                            apply(down.position)
                            drag(down.id) { change ->
                                apply(change.position)
                                change.consume()
                            }
                        }
                    },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Red, Color.Yellow, Color.Green,
                                Color.Cyan, Color.Blue, Color.Magenta, Color.Red,
                            ),
                        ),
                    )
                    val radius = 8.dp.toPx()
                    val x = (size.width * (hsv.hue / 360f)).coerceIn(radius, size.width - radius)
                    drawCircle(Color.White, radius = radius, center = Offset(x, size.height / 2f))
                    drawCircle(Color(draftArgb), radius = radius - 2.dp.toPx(), center = Offset(x, size.height / 2f))
                }
            }

            // Input hex + simpan.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(draftArgb))
                        .border(1.dp, c.outline, RoundedCornerShape(8.dp)),
                )
                V2TextField(
                    value = hexText,
                    onValueChange = { input ->
                        if (!enabled) return@V2TextField
                        hexText = input.take(7)
                        val normalized = ColorPickerLogic.normalizeHex(hexText)
                        val digits = hexText.trim().removePrefix("#")
                        if (normalized != null && digits.length == 6) {
                            hsv = ColorPickerLogic.argbToHsv(normalized)
                        }
                    },
                    mono = true,
                    isError = hexText.isNotEmpty() && !hexValid,
                    keyboardType = KeyboardType.Ascii,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    text = "Simpan warna",
                    onClick = {
                        val normalized = ColorPickerLogic.normalizeHex(hexText) ?: draftArgb
                        onSave(normalized)
                    },
                    enabled = enabled && hexValid,
                    height = 48.dp,
                )
            }

            Text("Tersimpan (maks. 5)", style = AppText.labelMd, color = c.onSurfaceMuted)
            if (savedColors.isEmpty()) {
                Text("-", style = AppText.bodyMd, color = c.onSurfaceMuted)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    savedColors.take(5).forEach { argb ->
                        val shape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(shape)
                                .background(c.surfaceContainer)
                                .border(1.dp, c.outline, shape)
                                .clickable(enabled = enabled) { onApplySaved(argb) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(argb))
                                    .border(1.dp, c.outline, RoundedCornerShape(8.dp)),
                            )
                        }
                    }
                }
            }

            V2Divider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (adjusted) Ic.Tune else Ic.CheckCircle,
                    contentDescription = null,
                    tint = if (adjusted) c.statusSlow else c.statusNormal,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (adjusted) "Kontras: disesuaikan otomatis" else "Kontras: Bagus",
                    style = AppText.labelMd,
                    color = if (adjusted) c.statusSlow else c.statusNormal,
                )
            }
        }
    }
}

@Composable
private fun BackgroundOptionCard(
    option: AppBackgroundOption,
    selected: Boolean,
    backgroundUpdatedAt: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(shape)
            .background(if (selected) c.surfaceContainerHigh else c.surfaceContainer)
            .border(1.dp, if (selected) c.onSurface else c.outline, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, c.outline, RoundedCornerShape(10.dp)),
        ) {
            AppBackground(
                backgroundId = option.id,
                modifier = Modifier.fillMaxSize(),
                backgroundUpdatedAt = backgroundUpdatedAt,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                option.label,
                style = AppText.labelLg,
                color = c.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            if (selected) {
                Icon(
                    imageVector = Ic.CheckCircle,
                    contentDescription = "Aktif",
                    tint = c.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            option.description,
            style = AppText.labelSm,
            color = c.onSurfaceMuted,
            maxLines = 2,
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
                                .height(48.dp)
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
