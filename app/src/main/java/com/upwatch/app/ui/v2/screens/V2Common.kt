package com.upwatch.app.ui.v2.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.HomeMonitorItem
import com.upwatch.app.ui.v2.kit.DayBars
import com.upwatch.app.ui.v2.kit.Ic
import com.upwatch.app.ui.v2.kit.IconTile
import com.upwatch.app.ui.v2.kit.MonitorIconTile
import com.upwatch.app.ui.v2.kit.MonitorStatusLine
import com.upwatch.app.ui.v2.kit.V2Card
import com.upwatch.app.ui.v2.kit.formatUptimeShort
import com.upwatch.app.ui.v2.kit.lastCheckSummary

/** Tampilkan pesan snackbar satu kali lalu panggil [onShown] untuk membersihkan state. */
@Composable
fun V2SnackbarEffect(message: String?, host: SnackbarHostState, onShown: () -> Unit) {
    LaunchedEffect(message) {
        if (message != null) {
            host.showSnackbar(message)
            onShown()
        }
    }
}

/** Kartu satu monitor di daftar Home / Detail Grup (gaya Stitch: tile ikon + status + uptime + 7 bar). */
@Composable
fun V2MonitorCard(
    item: HomeMonitorItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val monitor = item.monitor
    val isDown = item.status == MonitorDisplayStatus.DOWN
    V2Card(
        modifier = modifier.fillMaxWidth(),
        background = if (isDown) c.errorContainer else c.surfaceContainer,
        border = if (isDown) c.errorBorder else c.outline,
        radius = 18.dp,
        padding = PaddingValues(16.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonitorIconTile(
                monitor = monitor,
                tint = if (isDown) c.statusDown else c.onSurfaceMuted,
                background = if (isDown) c.errorContainer else c.surfaceContainerHigh,
                border = if (isDown) c.errorBorder else c.outline,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    monitor.name,
                    style = AppText.monoMd,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonitorStatusLine(
                        status = item.status,
                        summary = lastCheckSummary(monitor, item.lastErrorName),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatUptimeShort(item.uptime24h),
                        style = AppText.monoSm,
                        color = c.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    DayBars(bars = item.bars)
                }
                Spacer(Modifier.width(8.dp))
                Icon(Ic.ChevronRight, contentDescription = null, tint = c.onSurfaceMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Kartu berisi daftar baris dipisah hairline; padding luar nol. */
@Composable
fun V2ListCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = MaterialTheme.upWatchColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surfaceContainer)
            .border(1.dp, c.outline, RoundedCornerShape(18.dp)),
    ) {
        content()
    }
}

/** Label status ringkas + ikon untuk header detail (varian "Online" untuk PC rumah). */
@Composable
fun V2InlineStatusLabel(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = AppText.titleMd, color = color)
    }
}
