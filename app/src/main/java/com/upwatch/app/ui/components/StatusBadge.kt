package com.upwatch.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors

/**
 * Lencana status: ikon + teks (nggak cuma warna, PRD §10.6) dengan tint status tipis dan border hairline.
 * Teks pakai onSurface biar kontras tetap AA di dua tema, termasuk untuk status paused.
 */
@Composable
fun StatusBadge(
    status: MonitorDisplayStatus,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val colors = MaterialTheme.upWatchColors
    val statusColor = status.color
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(statusColor.copy(alpha = 0.12f))
            .border(1.dp, statusColor.copy(alpha = if (large) 0.38f else 0.28f), shape)
            .padding(
                horizontal = if (large) 14.dp else 9.dp,
                vertical = if (large) 7.dp else 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (large) 7.dp else 4.dp),
    ) {
        Icon(
            imageVector = status.icon(),
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(if (large) 20.dp else 14.dp),
        )
        Text(
            text = stringResource(status.labelRes()),
            style = if (large) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            fontWeight = if (large) FontWeight.SemiBold else FontWeight.Medium,
            color = colors.onSurface,
            maxLines = 1,
        )
    }
}

@ThemePreviews
@Composable
private fun StatusBadgePreview() {
    UpWatchTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.upWatchColors.background)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(MonitorDisplayStatus.UP)
                StatusBadge(MonitorDisplayStatus.DOWN)
                StatusBadge(MonitorDisplayStatus.DEGRADED)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(MonitorDisplayStatus.PAUSED)
                StatusBadge(MonitorDisplayStatus.UNKNOWN)
            }
        }
    }
}
