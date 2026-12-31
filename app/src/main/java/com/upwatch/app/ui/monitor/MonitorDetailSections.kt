package com.upwatch.app.ui.monitor

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.R
import com.upwatch.app.core.util.displayTarget
import com.upwatch.app.core.util.formatDateTime
import com.upwatch.app.core.util.formatMs
import com.upwatch.app.core.util.formatPercent
import com.upwatch.app.domain.logic.DurationParts
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.ResponseChartBuilder
import com.upwatch.app.domain.logic.incidentDuration
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.ResponseStats
import com.upwatch.app.domain.model.SeriesBucket
import com.upwatch.app.domain.model.displayStatus
import com.upwatch.app.ui.components.SectionHeader
import com.upwatch.app.ui.components.StatusBadge
import com.upwatch.app.ui.components.SummaryStatCard
import com.upwatch.app.ui.components.durationText
import com.upwatch.app.ui.components.charts.ResponseLineChart
import com.upwatch.app.ui.components.charts.UptimeBar
import com.upwatch.app.ui.components.relativeTimeText
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography
import kotlin.math.roundToInt

/** Header Detail (PRD §10.4-C): nama, target mono, badge besar, respons terakhir besar, cek terakhir, tombol cek. */
@Composable
internal fun DetailHeaderCard(
    monitor: Monitor,
    nowMillis: Long,
    isChecking: Boolean,
    onCheckNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(20.dp)
    val checkedRelative = relativeTimeText(monitor.lastCheckedAt, nowMillis)
    val checkedText = if (checkedRelative != null) {
        stringResource(R.string.monitor_checked, checkedRelative)
    } else {
        stringResource(R.string.monitor_never_checked)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = monitor.name,
                    style = MaterialTheme.typography.titleLarge,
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
            }
            Spacer(Modifier.width(10.dp))
            StatusBadge(status = monitor.displayStatus(), large = true)
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.monitor_response_label),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceMuted,
            )
            Text(
                text = formatMs(monitor.lastResponseTimeMs),
                style = MaterialTheme.upWatchTypography.numeric.copy(
                    fontSize = 40.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = if (monitor.lastResponseTimeMs == null) colors.onSurfaceMuted else colors.onSurface,
                maxLines = 1,
            )
            Text(
                text = checkedText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceMuted,
            )
        }

        Button(
            onClick = onCheckNow,
            enabled = !isChecking && monitor.isActive,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = colors.surfaceElevated,
                disabledContentColor = colors.onSurfaceMuted,
            ),
        ) {
            if (isChecking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.detail_checking))
            } else {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.detail_check_now))
            }
        }
    }
}

/** Kartu grafik respons: judul, legenda ringkas, dan chart Vico dengan tooltip (PRD §10.4-C, §11). */
@Composable
internal fun DetailChartCard(
    monitor: Monitor,
    series: List<SeriesBucket>,
    range: MonitorRange,
    stats: ResponseStats?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(16.dp)
    val chartData = remember(series, monitor.slowThresholdMs) {
        ResponseChartBuilder.build(series, monitor.slowThresholdMs)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.detail_chart_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
        )
        if (chartData.hasAnyPoint) {
            ChartLegend(slowThresholdMs = monitor.slowThresholdMs)
        }
        ResponseLineChart(
            buckets = series,
            range = range,
            slowThresholdMs = monitor.slowThresholdMs,
            stats = stats,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartLegend(slowThresholdMs: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.upWatchColors
    val labelStyle = MaterialTheme.typography.labelSmall
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(colors.accent))
            Text(stringResource(R.string.detail_chart_legend_response), style = labelStyle, color = colors.onSurfaceMuted)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Canvas(Modifier.size(width = 18.dp, height = 6.dp)) {
                drawLine(
                    color = colors.degraded,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                    ),
                )
            }
            Text(
                text = stringResource(R.string.detail_chart_legend_slow, formatMs(slowThresholdMs)),
                style = labelStyle,
                color = colors.onSurfaceMuted,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(colors.down))
            Text(stringResource(R.string.detail_chart_legend_failure), style = labelStyle, color = colors.onSurfaceMuted)
        }
    }
}

/** Kartu uptime bar: judul + 90 segmen Canvas dengan tooltip dan ringkasan TalkBack (PRD §11). */
@Composable
internal fun DetailUptimeCard(
    series: List<SeriesBucket>,
    uptimePercent: Double?,
    incidentCount: Int,
    range: MonitorRange,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.detail_uptime_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
        )
        UptimeBar(
            buckets = series,
            uptimePercent = uptimePercent,
            incidentCount = incidentCount,
            range = range,
        )
    }
}

/** Lima kartu statistik rentang aktif; uptime 2 desimal, sisanya count-up lewat [SummaryStatCard]. */
@Composable
internal fun DetailStatsGrid(
    uptimePercent: Double?,
    stats: ResponseStats?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UptimeStatCard(uptimePercent = uptimePercent, modifier = Modifier.weight(1f))
            SummaryStatCard(
                label = stringResource(R.string.detail_stat_avg),
                value = stats?.averageMs?.roundToInt(),
                modifier = Modifier.weight(1f),
                valueSuffix = stringResource(R.string.unit_ms),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStatCard(
                label = stringResource(R.string.detail_stat_min),
                value = stats?.minMs,
                modifier = Modifier.weight(1f),
                valueSuffix = stringResource(R.string.unit_ms),
            )
            SummaryStatCard(
                label = stringResource(R.string.detail_stat_max),
                value = stats?.maxMs,
                modifier = Modifier.weight(1f),
                valueSuffix = stringResource(R.string.unit_ms),
            )
            SummaryStatCard(
                label = stringResource(R.string.detail_stat_p95),
                value = stats?.p95Ms,
                modifier = Modifier.weight(1f),
                valueSuffix = stringResource(R.string.unit_ms),
            )
        }
    }
}

/** Kartu uptime persen; count-up desimal karena SummaryStatCard cuma menerima Int. */
@Composable
private fun UptimeStatCard(uptimePercent: Double?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val animatedValue = remember {
        Animatable(if (animationsEnabled) 0f else (uptimePercent ?: 0.0).toFloat())
    }
    LaunchedEffect(uptimePercent, animationsEnabled) {
        val target = uptimePercent ?: return@LaunchedEffect
        if (animationsEnabled) {
            animatedValue.animateTo(
                targetValue = target.toFloat(),
                animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
            )
        } else {
            animatedValue.snapTo(target.toFloat())
        }
    }
    val emptyText = stringResource(R.string.value_empty)
    val noDataCd = stringResource(R.string.value_no_data_cd)
    val displayed = if (uptimePercent == null) emptyText else formatPercent(animatedValue.value.toDouble())
    val description = if (uptimePercent == null) noDataCd else formatPercent(uptimePercent)
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline, shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.detail_stat_uptime),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceMuted,
            maxLines = 1,
        )
        Text(
            text = displayed,
            style = MaterialTheme.upWatchTypography.numeric.copy(
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = if (uptimePercent == null) colors.onSurfaceMuted else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        )
    }
}

/** Daftar insiden bertimeline; insiden aktif berdenyut merah dan garis penghubungnya nyambung. */
@Composable
internal fun DetailIncidentsSection(
    incidents: List<Incident>,
    nowMillis: Long,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = stringResource(R.string.detail_incidents_title),
            trailing = stringResource(R.string.detail_incidents_count, incidents.size),
        )
        if (incidents.isEmpty()) {
            Text(
                text = stringResource(R.string.detail_incidents_empty),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceMuted,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            )
        } else {
            Column {
                incidents.forEachIndexed { index, incident ->
                    IncidentTimelineItem(
                        incident = incident,
                        nowMillis = nowMillis,
                        isLast = index == incidents.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
private fun IncidentTimelineItem(
    incident: Incident,
    nowMillis: Long,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val ongoing = incident.endedAt == null
    val animationsEnabled = rememberAnimationsEnabled()
    val pulseAlpha = if (ongoing && animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "incidentPulse")
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "incidentPulseAlpha",
        ).value
    } else {
        1f
    }
    val durationText = incidentDurationText(
        incidentDuration(incident.startedAt, incident.endedAt, nowMillis),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (isLast) return@drawBehind
                val railX = 9.dp.toPx()
                drawLine(
                    color = colors.outline,
                    start = Offset(railX, 11.dp.toPx()),
                    end = Offset(railX, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            },
    ) {
        Box(
            modifier = Modifier
                .width(18.dp)
                .padding(top = 3.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (ongoing) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(colors.down.copy(alpha = 0.18f * pulseAlpha)),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (ongoing) colors.down else colors.paused),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(reasonLabelRes(incident.reason)),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (ongoing) {
                    Text(
                        text = stringResource(R.string.detail_incident_ongoing),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.down,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = durationText,
                    style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                )
            }
            Text(
                text = stringResource(R.string.detail_incident_started, formatDateTime(incident.startedAt)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceMuted,
            )
            Text(
                text = if (incident.endedAt != null) {
                    stringResource(R.string.detail_incident_ended, formatDateTime(incident.endedAt))
                } else {
                    stringResource(R.string.detail_incident_ongoing_end)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (ongoing) colors.down else colors.onSurfaceMuted,
            )
        }
    }
}

/** Satu baris riwayat check: ikon status, waktu, kode/penyebab, dan respons mono. */
@Composable
internal fun CheckHistoryRow(
    check: CheckResult,
    slowThresholdMs: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val slow = check.isSuccess && (check.responseTimeMs ?: 0) > slowThresholdMs
    val statusColor = when {
        !check.isSuccess -> colors.down
        slow -> colors.degraded
        else -> colors.up
    }
    val icon = when {
        !check.isSuccess -> Icons.Outlined.Error
        slow -> Icons.Outlined.Warning
        else -> Icons.Outlined.CheckCircle
    }
    val detailText = buildList {
        check.statusCode?.let { add(stringResource(R.string.detail_check_code, it)) }
        when {
            !check.isSuccess -> add(stringResource(reasonLabelRes(check.errorType)))
            slow -> add(stringResource(R.string.detail_check_slow))
            else -> add(stringResource(R.string.detail_check_ok))
        }
    }.joinToString(" · ")

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = statusColor,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = formatDateTime(check.timestamp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurface,
                maxLines = 1,
            )
            Text(
                text = detailText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = formatMs(check.responseTimeMs),
            style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = if (check.isSuccess) colors.onSurface else colors.onSurfaceMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun incidentDurationText(parts: DurationParts): String =
    durationText(parts, LocalResources.current)

@StringRes
private fun reasonLabelRes(reason: String): Int =
    reasonLabelRes(runCatching { CheckErrorType.valueOf(reason) }.getOrNull())

@StringRes
private fun reasonLabelRes(type: CheckErrorType?): Int = when (type) {
    CheckErrorType.TIMEOUT -> R.string.reason_timeout
    CheckErrorType.DNS -> R.string.reason_dns
    CheckErrorType.CONNECTION -> R.string.reason_connection
    CheckErrorType.SSL -> R.string.reason_ssl
    CheckErrorType.HTTP_STATUS -> R.string.reason_http_status
    CheckErrorType.KEYWORD -> R.string.reason_keyword
    CheckErrorType.UNKNOWN, null -> R.string.reason_unknown
}
