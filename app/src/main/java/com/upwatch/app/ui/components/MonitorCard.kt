package com.upwatch.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.R
import com.upwatch.app.core.util.displayTarget
import com.upwatch.app.core.util.formatMs
import com.upwatch.app.core.util.formatPercent
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.ui.dashboard.DashboardMonitorItem
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography

/**
 * Kartu monitor dashboard (PRD §10.4-A): StatusDot, nama, host mono redup, badge status,
 * respons terakhir, uptime 24 jam, sparkline, dan waktu cek relatif.
 * Tap membuka detail; press feedback scale 0.98 (kalau animasi sistem aktif).
 */
@Composable
fun MonitorCard(
    item: DashboardMonitorItem,
    nowMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val monitor = item.monitor
    val statusColor = item.displayStatus.color
    val shape = RoundedCornerShape(20.dp)
    val animationsEnabled = rememberAnimationsEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && animationsEnabled) 0.98f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "monitorCardPressScale",
    )
    val checkedRelative = relativeTimeText(monitor.lastCheckedAt, nowMillis)
    val checkedText = if (checkedRelative != null) {
        stringResource(R.string.monitor_checked, checkedRelative)
    } else {
        stringResource(R.string.monitor_never_checked)
    }
    val unencrypted = monitor.type == MonitorType.HTTP &&
        monitor.target.startsWith("http://", ignoreCase = true)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {},
    ) {
        // Aksen kiri + glow tipis sesuai status, digambar di atas permukaan kartu.
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val stripWidth = 3.dp.toPx()
                    drawRect(color = statusColor, size = Size(stripWidth, size.height))
                    val glowWidth = 64.dp.toPx().coerceAtMost(size.width)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(statusColor.copy(alpha = 0.12f), Color.Transparent),
                            startX = 0f,
                            endX = glowWidth,
                        ),
                        size = Size(glowWidth, size.height),
                    )
                },
        )
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 14.dp, top = 13.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                StatusDot(
                    status = item.displayStatus,
                    modifier = Modifier.padding(top = 1.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = monitor.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = displayTarget(monitor.target, monitor.type),
                        style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = colors.onSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (unencrypted) {
                        UnencryptedBadge(modifier = Modifier.padding(top = 2.dp))
                    }
                }
                Spacer(Modifier.width(8.dp))
                StatusBadge(status = item.displayStatus, modifier = Modifier.padding(top = 1.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                MetricBlock(
                    label = stringResource(R.string.monitor_response_label),
                    value = formatMs(monitor.lastResponseTimeMs),
                )
                MetricBlock(
                    label = stringResource(R.string.monitor_uptime_label),
                    value = formatPercent(item.uptime24hPercent),
                )
            }

            Sparkline(
                checks = item.sparkline,
                status = item.displayStatus,
                animateDrawIn = animationsEnabled,
                uptimeDescription = item.uptime24hPercent?.let(::formatPercent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
            )

            Text(
                text = checkedText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun MetricBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.upWatchTypography.numeric.copy(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Penanda kecil buat target http:// (PRD §13), teksnya tetap ada biar nggak cuma ikon. */
@Composable
private fun UnencryptedBadge(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.upWatchColors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.degraded.copy(alpha = 0.12f))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.LockOpen,
            contentDescription = null,
            tint = colors.degraded,
            modifier = Modifier.size(11.dp),
        )
        Text(
            text = stringResource(R.string.monitor_unencrypted),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = colors.onSurface,
            maxLines = 1,
        )
    }
}

@ThemePreviews
@Composable
private fun MonitorCardUpPreview() {
    UpWatchTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MonitorCard(
                item = PreviewData.websiteItem,
                nowMillis = PreviewData.NOW,
                onClick = {},
            )
        }
    }
}

@ThemePreviews
@Composable
private fun MonitorCardDownPreview() {
    UpWatchTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MonitorCard(
                item = PreviewData.databaseItem,
                nowMillis = PreviewData.NOW,
                onClick = {},
            )
        }
    }
}
