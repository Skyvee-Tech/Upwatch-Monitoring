package com.upwatch.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.upwatch.app.R
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.ui.theme.upWatchColors

/** Warna semantik status; selalu dipasangkan dengan ikon/teks (bukan satu-satunya penanda). */
internal val MonitorDisplayStatus.color: Color
    @Composable
    @ReadOnlyComposable
    get() = when (this) {
        MonitorDisplayStatus.UP -> MaterialTheme.upWatchColors.up
        MonitorDisplayStatus.DOWN -> MaterialTheme.upWatchColors.down
        MonitorDisplayStatus.DEGRADED -> MaterialTheme.upWatchColors.degraded
        MonitorDisplayStatus.PAUSED -> MaterialTheme.upWatchColors.paused
        MonitorDisplayStatus.UNKNOWN -> MaterialTheme.upWatchColors.unknown
    }

/** Label teks Indonesia buat tiap status tampilan. */
@StringRes
internal fun MonitorDisplayStatus.labelRes(): Int = when (this) {
    MonitorDisplayStatus.UP -> R.string.status_up
    MonitorDisplayStatus.DOWN -> R.string.status_down
    MonitorDisplayStatus.DEGRADED -> R.string.status_degraded
    MonitorDisplayStatus.PAUSED -> R.string.status_paused
    MonitorDisplayStatus.UNKNOWN -> R.string.status_unknown
}

/** Ikon status biar makna nggak cuma dari warna (PRD §10.6). */
internal fun MonitorDisplayStatus.icon(): ImageVector = when (this) {
    MonitorDisplayStatus.UP -> Icons.Outlined.CheckCircle
    MonitorDisplayStatus.DOWN -> Icons.Outlined.Error
    MonitorDisplayStatus.DEGRADED -> Icons.Outlined.Warning
    MonitorDisplayStatus.PAUSED -> Icons.Outlined.PauseCircle
    MonitorDisplayStatus.UNKNOWN -> Icons.Outlined.HelpOutline
}
