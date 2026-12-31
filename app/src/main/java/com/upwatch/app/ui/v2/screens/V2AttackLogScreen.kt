package com.upwatch.app.ui.v2.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upwatch.app.domain.logic.AttackLogExport
import com.upwatch.app.domain.logic.SecurityDemo
import com.upwatch.app.domain.model.AttackCategory
import com.upwatch.app.domain.model.AttackLog
import com.upwatch.app.domain.model.LogBadgeKind
import com.upwatch.app.domain.model.LogExportFormat
import com.upwatch.app.domain.model.SecurityProvider
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.AttackLogUiState
import com.upwatch.app.ui.v2.V2AttackLogViewModel
import com.upwatch.app.ui.v2.kit.BackTopBar
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconBoxButton
import com.upwatch.app.ui.v2.kit.MonoLabel
import com.upwatch.app.ui.v2.kit.MonoTitleMd
import com.upwatch.app.ui.v2.kit.PrimaryButton
import com.upwatch.app.ui.v2.kit.SecuritySectionRow
import com.upwatch.app.ui.v2.kit.SecuritySmallButton
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.V2Divider
import com.upwatch.app.ui.v2.kit.V2TextField
import com.upwatch.app.ui.v2.kit.attackLogIcon
import com.upwatch.app.ui.v2.kit.toneColor

/** Log Serangan: ringkasan 24 jam, pencarian & filter kategori, ekspor CSV/JSON, tarik log. */
@Composable
fun V2AttackLogScreen(
    host: String,
    onBack: () -> Unit,
    onOpenIntegration: () -> Unit,
    viewModel: V2AttackLogViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(LogExportFormat.CSV.mimeType),
    ) { uri ->
        if (uri != null) {
            viewModel.exportFinished(
                LogExportFormat.CSV,
                writeAttackLog(context, uri, AttackLogExport.csv(state.rows)),
            )
        }
    }
    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(LogExportFormat.JSON.mimeType),
    ) { uri ->
        if (uri != null) {
            viewModel.exportFinished(
                LogExportFormat.JSON,
                writeAttackLog(context, uri, AttackLogExport.json(state.rows)),
            )
        }
    }

    AttackLogContent(
        state = state,
        host = host,
        onBack = onBack,
        onOpenIntegration = onOpenIntegration,
        onQueryChange = viewModel::onQueryChange,
        onSelectCategory = viewModel::selectCategory,
        onPull = viewModel::pullLogs,
        onExport = { format ->
            viewModel.startExport(format)
            val extension = if (format == LogExportFormat.CSV) "csv" else "json"
            val name = "upwatch-log-${System.currentTimeMillis()}.$extension"
            try {
                when (format) {
                    LogExportFormat.CSV -> csvLauncher.launch(name)
                    LogExportFormat.JSON -> jsonLauncher.launch(name)
                }
            } catch (_: Exception) {
                viewModel.exportFinished(format, false)
            }
        },
        onMessageShown = viewModel::messageShown,
    )
}

private fun writeAttackLog(context: Context, uri: Uri, content: String): Boolean = try {
    context.contentResolver.openOutputStream(uri, "wt")?.use { stream ->
        stream.write(content.toByteArray(Charsets.UTF_8))
        true
    } ?: false
} catch (_: Exception) {
    false
}

@Composable
private fun AttackLogContent(
    state: AttackLogUiState,
    host: String,
    onBack: () -> Unit,
    onOpenIntegration: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (AttackCategory?) -> Unit,
    onPull: () -> Unit,
    onExport: (LogExportFormat) -> Unit,
    onMessageShown: () -> Unit,
) {
    val c = MaterialTheme.upWatchColors
    val snackbar = remember { SnackbarHostState() }
    V2SnackbarEffect(state.message, snackbar, onMessageShown)

    val displayHost = host.ifBlank { "server" }
    val summary = if (state.demoActive) SecurityDemo.logSummary else null

    Box(Modifier.fillMaxSize().background(c.background)) {
        Column(Modifier.fillMaxSize()) {
            BackTopBar(
                title = "Log Serangan",
                onBack = onBack,
                subtitle = "$displayHost \u00b7 ${state.provider.providerSubtitle}",
                titleStyle = AppText.titleMd,
                actions = {
                    IconBoxButton(Ic.Tune, "Pengaturan Keamanan", onOpenIntegration)
                },
            )
            if (state.isLoading) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.primary, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Ringkasan 3 kolom
                    V2Card(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            SummaryCell("Total (24J)", summary?.total ?: "\u2014", c.onSurface, Modifier.weight(1f))
                            Box(Modifier.width(1.dp).fillMaxHeight().background(c.outline))
                            SummaryCell("Diblokir", summary?.blocked ?: "\u2014", c.statusDown, Modifier.weight(1f))
                            Box(Modifier.width(1.dp).fillMaxHeight().background(c.outline))
                            SummaryCell("Tantangan", summary?.challenge ?: "\u2014", c.statusSlow, Modifier.weight(1f))
                        }
                    }

                    // Pencarian & tab kategori
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        V2TextField(
                            value = state.query,
                            onValueChange = onQueryChange,
                            leadingIcon = Ic.Search,
                            placeholder = "Cari IP, negara, ASN, atau endpoint...",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.surfaceContainer)
                                .border(1.dp, c.outline, RoundedCornerShape(16.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val filters: List<Pair<String, AttackCategory?>> =
                                listOf("Semua" to null) + AttackCategory.entries.map { it.label to it }
                            filters.forEach { (label, category) ->
                                val selected = state.category == category
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) c.onSurface else Color.Transparent)
                                        .clickable { onSelectCategory(category) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        label,
                                        style = AppText.labelSm,
                                        color = if (selected) c.surface else c.onSurfaceMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Daftar kejadian
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "RIWAYAT KEJADIAN",
                                style = AppText.labelSm,
                                color = c.onSurfaceMuted,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${state.rows.size} kejadian",
                                style = AppText.labelSm,
                                color = c.onSurfaceMuted,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(8.dp))
                            SecuritySmallButton(
                                text = "CSV",
                                onClick = { onExport(LogExportFormat.CSV) },
                                mono = true,
                            )
                            Spacer(Modifier.width(4.dp))
                            SecuritySmallButton(
                                text = "JSON",
                                onClick = { onExport(LogExportFormat.JSON) },
                                mono = true,
                            )
                        }
                        V2ListCard(modifier = Modifier.fillMaxWidth()) {
                            if (state.rows.isEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        if (state.demoActive) "Tidak ada log yang cocok" else "Belum ada log serangan",
                                        style = AppText.titleMd,
                                        color = c.onSurface,
                                    )
                                    Text(
                                        if (state.demoActive) {
                                            "Ubah kata kunci pencarian atau pilih kategori lain."
                                        } else {
                                            "Hubungkan penyedia keamanan di Integrasi Keamanan lalu tarik log terbaru."
                                        },
                                        style = AppText.bodyMd,
                                        color = c.onSurfaceMuted,
                                    )
                                }
                            } else {
                                state.rows.forEachIndexed { index, log ->
                                    if (index > 0) V2Divider()
                                    AttackLogRow(log)
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding()) {
                V2Divider()
                Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    PrimaryButton(
                        text = state.footerMessage
                            ?: if (state.pulling) "Menarik log dari ${state.provider.displayName}..." else "Tarik Log Terbaru",
                        onClick = onPull,
                        enabled = !state.pulling,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

@Composable
private fun SummaryCell(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    Column(
        modifier = modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = AppText.labelSm, color = c.onSurfaceMuted, maxLines = 1)
        Text(value, style = MonoTitleMd, color = valueColor, maxLines = 1)
    }
}

@Composable
private fun AttackLogRow(log: AttackLog) {
    val c = MaterialTheme.upWatchColors
    val titleColor = toneColor(log.titleTone, c)
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        attackLogIcon(log.icon),
                        contentDescription = null,
                        tint = titleColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(log.title, style = AppText.labelSm, color = titleColor, maxLines = 1)
                }
                Text(
                    "${log.ip} \u00b7 ${log.countryCode}",
                    style = AppText.monoSm,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Spacer(Modifier.width(8.dp))
            LogBadge(log.badgeKind, log.badgeText)
        }
        Text(
            log.detail,
            style = AppText.monoSm,
            color = c.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                log.meta,
                style = MonoLabel,
                color = c.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(log.timeLabel, style = MonoLabel, color = c.onSurfaceMuted, maxLines = 1)
        }
    }
}

@Composable
private fun LogBadge(kind: LogBadgeKind, text: String) {
    val c = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(8.dp)
    val blocked = kind == LogBadgeKind.BLOCKED
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (blocked) c.errorContainer else c.surfaceContainerHigh)
            .border(1.dp, if (blocked) c.errorBorder else c.outline, shape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text,
            style = AppText.labelSm,
            color = if (blocked) c.statusDown else c.statusSlow,
            maxLines = 1,
        )
    }
}

private fun attackLogPreviewState(): AttackLogUiState = AttackLogUiState(
    isLoading = false,
    demoActive = true,
    aiBlocked = false,
    provider = SecurityProvider.CLOUDFLARE,
    rows = SecurityDemo.attackLogs(false),
)

@ThemePreviews
@Composable
private fun AttackLogPreview() {
    UpWatchTheme {
        AttackLogContent(
            state = attackLogPreviewState(),
            host = "api.example.com",
            onBack = {},
            onOpenIntegration = {},
            onQueryChange = {},
            onSelectCategory = {},
            onPull = {},
            onExport = {},
            onMessageShown = {},
        )
    }
}
