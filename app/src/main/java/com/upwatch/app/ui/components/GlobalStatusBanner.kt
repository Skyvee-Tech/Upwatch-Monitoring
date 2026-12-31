package com.upwatch.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.upwatch.app.R
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.ui.dashboard.DashboardSummary
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors

/** Nada visual banner global; mengikuti makna status (hijau/kuning/merah). */
enum class BannerTone { HEALTHY, WARNING, CRITICAL }

/** Isi banner global: nada + jumlah layanan yang dihitung (down atau perlu perhatian). */
data class BannerStatus(val tone: BannerTone, val count: Int)

/**
 * Turunkan banner dari ringkasan: layanan DOWN jadi merah; kalau nggak ada DOWN tapi belum
 * semua UP (degraded/paused/unknown) jadi kuning; hijau hanya kalau semua UP.
 */
fun bannerStatusFor(summary: DashboardSummary): BannerStatus = when {
    summary.down > 0 -> BannerStatus(BannerTone.CRITICAL, summary.down)
    summary.up < summary.total -> BannerStatus(BannerTone.WARNING, summary.total - summary.up)
    else -> BannerStatus(BannerTone.HEALTHY, 0)
}

/**
 * Banner status global besar (PRD §10.4-A): ring berdenyut + judul + "Terakhir dicek ... lalu".
 * Warna hanya penguat; judul teks selalu menyampaikan statusnya.
 */
@Composable
fun GlobalStatusBanner(
    summary: DashboardSummary,
    nowMillis: Long,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val banner = bannerStatusFor(summary)
    val toneColor = when (banner.tone) {
        BannerTone.HEALTHY -> colors.up
        BannerTone.WARNING -> colors.degraded
        BannerTone.CRITICAL -> colors.down
    }
    val dotStatus = when (banner.tone) {
        BannerTone.HEALTHY -> MonitorDisplayStatus.UP
        BannerTone.WARNING -> MonitorDisplayStatus.DEGRADED
        BannerTone.CRITICAL -> MonitorDisplayStatus.DOWN
    }
    val title = when (banner.tone) {
        BannerTone.HEALTHY -> stringResource(R.string.banner_all_normal)
        BannerTone.WARNING -> stringResource(R.string.banner_services_attention, banner.count)
        BannerTone.CRITICAL -> stringResource(R.string.banner_services_down, banner.count)
    }
    val relative = relativeTimeText(summary.lastCheckedAt, nowMillis)
    val subtitle = if (relative != null) {
        stringResource(R.string.banner_last_checked, relative)
    } else {
        stringResource(R.string.banner_never_checked)
    }
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(toneColor.copy(alpha = 0.10f))
            .border(1.dp, toneColor.copy(alpha = 0.30f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatusDot(status = dotStatus, size = 28.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted,
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun GlobalStatusBannerPreview() {
    UpWatchTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlobalStatusBanner(
                summary = DashboardSummary(
                    total = 7,
                    up = 4,
                    down = 1,
                    averageResponseMs = 579,
                    lastCheckedAt = PreviewData.NOW - 60_000L,
                ),
                nowMillis = PreviewData.NOW,
            )
            GlobalStatusBanner(
                summary = DashboardSummary(
                    total = 5,
                    up = 3,
                    down = 0,
                    averageResponseMs = 180,
                    lastCheckedAt = PreviewData.NOW - 45_000L,
                ),
                nowMillis = PreviewData.NOW,
            )
            GlobalStatusBanner(
                summary = DashboardSummary(
                    total = 4,
                    up = 4,
                    down = 0,
                    averageResponseMs = 150,
                    lastCheckedAt = PreviewData.NOW - 8_000L,
                ),
                nowMillis = PreviewData.NOW,
            )
        }
    }
}
