package com.upwatch.app.ui.v2.screens

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.upwatch.app.domain.logic.ExportCoverage
import com.upwatch.app.domain.logic.ExportEstimator
import com.upwatch.app.domain.logic.IntervalOptionsLogic
import com.upwatch.app.domain.logic.IntervalUnit
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.ExportUiState
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.InfoNote
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecondaryButton
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2Modal
import com.upwatch.app.ui.v2.kit.V2TextField
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Flying Card: Interval Default (desain Stitch 33/37)
// ---------------------------------------------------------------------------

@Composable
internal fun IntervalDefaultModal(
    initial: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    V2Modal(onDismissRequest = onDismiss) {
        IntervalModalCard(initial = initial, onDismiss = onDismiss, onSave = onSave)
    }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
internal fun IntervalModalCard(
    initial: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    val initialCustom = remember(initial) { IntervalOptionsLogic.fromMinutes(initial) }
    var customMode by remember(initial) { mutableStateOf(initial !in IntervalOptionsLogic.PresetMinutes) }
    var presetSelected by remember(initial) {
        mutableIntStateOf(initial.takeIf { it in IntervalOptionsLogic.PresetMinutes } ?: 15)
    }
    var valueText by remember(initial) { mutableStateOf(initialCustom.value.toString()) }
    var unit by remember(initial) { mutableStateOf(initialCustom.unit) }

    val parsed = valueText.toIntOrNull()
    val customMinutes = parsed?.let { IntervalOptionsLogic.customToMinutes(it, unit) }
    val customError = when {
        parsed == null -> null
        customMinutes == null -> "Melebihi batas 1.440 menit"
        else -> null
    }
    val selectedMinutes = if (customMode) customMinutes else presetSelected

    Column(Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Ic.Schedule, tint = c.primary, size = 40.dp, iconSize = 20.dp, radius = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Interval Default", style = AppText.titleLg, color = c.onSurface)
                Text("Frekuensi cek monitor baru", style = AppText.bodyMd, color = c.onSurfaceMuted)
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
        Spacer(Modifier.height(16.dp))
        ModalTabs(
            options = listOf("Preset", "Kustom"),
            selectedIndex = if (customMode) 1 else 0,
            onSelect = { customMode = it == 1 },
        )
        Spacer(Modifier.height(12.dp))
        if (!customMode) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IntervalOptionsLogic.PresetMinutes.forEach { minutes ->
                    val selected = presetSelected == minutes
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (selected) c.surfaceContainerHigh else c.background)
                            .border(1.dp, if (selected) c.primary else c.outline, shape)
                            .clickable { presetSelected = minutes }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                IntervalOptionsLogic.presetTitle(minutes),
                                style = AppText.titleMd,
                                color = c.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                IntervalOptionsLogic.presetDescription(minutes),
                                style = AppText.labelSm,
                                color = c.onSurfaceMuted,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            if (selected) Ic.CheckCircle else Ic.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (selected) c.primary else c.onSurfaceMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        } else {
            val panelShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(panelShape)
                    .background(c.background)
                    .border(1.dp, c.outline, panelShape)
                    .padding(12.dp),
            ) {
                Text("NILAI INTERVAL", style = AppText.labelSm, color = c.onSurfaceMuted)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    V2TextField(
                        value = valueText,
                        onValueChange = { raw -> valueText = raw.filter { it.isDigit() }.take(4) },
                        modifier = Modifier.weight(1f),
                        mono = true,
                        isError = customError != null,
                        keyboardType = KeyboardType.Number,
                    )
                    IntervalUnitSelector(
                        selected = unit,
                        onSelect = { unit = it },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (customError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(customError, style = AppText.labelSm, color = c.statusDown)
                }
                Spacer(Modifier.height(12.dp))
                V2Divider()
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "ESTIMASI CEK",
                        style = AppText.labelSm,
                        color = c.onSurfaceMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        parsed?.let { IntervalOptionsLogic.customSummary(it, unit) } ?: "\u2014",
                        style = AppText.monoSm,
                        color = if (customMinutes == null) c.onSurfaceMuted else c.onSurface,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        InfoNote(
            "Cek latar belakang mengikuti batas WorkManager Android (minimum 15 menit). " +
                "Input detik dibulatkan ke atas ke menit saat disimpan.",
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Batal", onClick = onDismiss, modifier = Modifier.weight(1f))
            PrimaryButton(
                "Simpan",
                onClick = { selectedMinutes?.let(onSave) },
                enabled = selectedMinutes != null,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ModalTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.background)
            .border(1.dp, c.outline, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) c.primary else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = AppText.labelMd,
                    color = if (selected) c.onPrimary else c.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun IntervalUnitSelector(
    selected: IntervalUnit,
    onSelect: (IntervalUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(c.background)
            .border(1.dp, c.outline, shape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IntervalUnit.entries.forEach { unit ->
            val active = unit == selected
            val pill = RoundedCornerShape(8.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(pill)
                    .background(if (active) c.surfaceContainerHigh else Color.Transparent)
                    .then(if (active) Modifier.border(1.dp, c.outline, pill) else Modifier)
                    .clickable { onSelect(unit) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    unit.chipLabel,
                    style = AppText.labelSm,
                    color = if (active) c.onSurface else c.onSurfaceMuted,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Flying Card: Ekspor Data (desain Stitch 32/36)
// ---------------------------------------------------------------------------

@Composable
internal fun ExportDataModal(
    exportState: ExportUiState,
    onDismiss: () -> Unit,
    onJson: (Boolean) -> Unit,
    onExport: () -> Unit,
    onSavedShown: () -> Unit,
) {
    V2Modal(onDismissRequest = { if (!exportState.exporting && !exportState.saved) onDismiss() }) {
        ExportModalCard(
            exportState = exportState,
            onDismiss = onDismiss,
            onJson = onJson,
            onExport = onExport,
            onSavedShown = onSavedShown,
        )
    }
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
internal fun ExportModalCard(
    exportState: ExportUiState,
    onDismiss: () -> Unit,
    onJson: (Boolean) -> Unit,
    onExport: () -> Unit,
    onSavedShown: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    val busy = exportState.exporting || exportState.saved

    LaunchedEffect(exportState.saved) {
        if (exportState.saved) {
            delay(1_200)
            onSavedShown()
            onDismiss()
        }
    }

    Column(Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Ic.Download, tint = c.primary, size = 40.dp, iconSize = 20.dp, radius = 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Ekspor Data", style = AppText.titleLg, color = c.onSurface)
                Text("Pilih format berkas", style = AppText.bodyMd, color = c.onSurfaceMuted)
            }
            IconBoxButton(
                Ic.Close,
                "Tutup",
                { if (!busy) onDismiss() },
                containerColor = c.surfaceContainerHigh,
                borderColor = c.outline,
                tint = c.onSurfaceMuted,
                size = 36.dp,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExportFormatCard(
                title = "JSON",
                description = "Struktur lengkap",
                selected = exportState.json,
                enabled = !busy,
                onClick = { onJson(true) },
                modifier = Modifier.weight(1f),
            )
            ExportFormatCard(
                title = "CSV",
                description = "Spreadsheet tabel",
                selected = !exportState.json,
                enabled = !busy,
                onClick = { onJson(false) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        val panelShape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(panelShape)
                .background(c.background)
                .border(1.dp, c.outline, panelShape)
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "CAKUPAN DATA",
                    style = AppText.labelSm,
                    color = c.onSurfaceMuted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    ExportEstimator.formatSize(exportState.estimateBytes),
                    style = AppText.monoSm,
                    color = c.onSurface,
                )
            }
            Spacer(Modifier.height(8.dp))
            val coverage = exportState.coverage
            if (coverage == null) {
                Text("Menghitung cakupan data...", style = AppText.bodyMd, color = c.onSurfaceMuted)
            } else {
                CoverageLine("${coverage.monitorCount} Monitor & Riwayat 30H")
                Spacer(Modifier.height(6.dp))
                CoverageLine(
                    if (exportState.json) "Log Insiden & Status SSL/DNS" else "Riwayat pengecekan saja",
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "30 hari terakhir. Token & rahasia tidak ikut diekspor.",
            style = AppText.labelSm,
            color = c.onSurfaceMuted,
        )
        if (exportState.error != null) {
            Spacer(Modifier.height(8.dp))
            Text(exportState.error, style = AppText.labelMd, color = c.statusDown)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(
                text = "Batal",
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text = when {
                    exportState.exporting -> "Mengekspor..."
                    exportState.saved -> "Tersimpan!"
                    exportState.json -> "Ekspor JSON"
                    else -> "Ekspor CSV"
                },
                onClick = { if (!exportState.saved) onExport() },
                enabled = !exportState.exporting,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ExportFormatCard(
    title: String,
    description: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) c.surfaceContainerHigh else c.background)
            .border(1.dp, if (selected) c.primary else c.outline, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(title, style = AppText.monoMd, color = c.onSurface, modifier = Modifier.weight(1f))
            Icon(
                imageVector = if (selected) Ic.CheckCircle else Ic.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) c.primary else c.onSurfaceMuted,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(description, style = AppText.labelSm, color = c.onSurfaceMuted)
    }
}

@Composable
private fun CoverageLine(text: String) {
    val c = MaterialTheme.upWatchColors
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = AppText.bodyMd, color = c.onSurfaceMuted, modifier = Modifier.weight(1f))
        Icon(Ic.Check, contentDescription = null, tint = c.statusNormal, modifier = Modifier.size(16.dp))
    }
}

@ThemePreviews
@Composable
private fun IntervalModalPreview() {
    UpWatchTheme {
        Box(Modifier.background(MaterialTheme.upWatchColors.background).padding(16.dp)) {
            IntervalModalCard(initial = 15, onDismiss = {}, onSave = {})
        }
    }
}

@ThemePreviews
@Composable
private fun ExportModalPreview() {
    UpWatchTheme {
        Box(Modifier.background(MaterialTheme.upWatchColors.background).padding(16.dp)) {
            ExportModalCard(
                exportState = ExportUiState(
                    json = true,
                    coverage = ExportCoverage(monitorCount = 12, checkCount = 4_200, incidentCount = 3),
                ),
                onDismiss = {},
                onJson = {},
                onExport = {},
                onSavedShown = {},
            )
        }
    }
}
