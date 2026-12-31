package com.upwatch.app.ui.v2.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.domain.logic.HeatmapData
import com.upwatch.app.domain.logic.StatusCount
import com.upwatch.app.domain.model.BucketStatus
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.SeriesBucket
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.v2.DayBar
import kotlin.math.floor
import kotlin.math.max

/** Tujuh bar mini uptime harian di kartu monitor (w-1 h-2.5 rounded-full, jarak 3dp). */
@Composable
fun DayBars(bars: List<DayBar>, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        bars.forEach { bar ->
            val color = when (bar) {
                DayBar.UP -> c.statusNormal
                DayBar.SLOW -> c.statusSlow
                DayBar.DOWN -> c.statusDown
                DayBar.PAUSED, DayBar.NONE -> c.outline
            }
            Box(
                Modifier
                    .width(4.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color),
            )
        }
    }
}

/**
 * Grafik garis waktu respons dari bucket Downsampler.
 * Garis tipis + isi datar transparan, ambang lambat putus-putus, titik merah untuk bucket gagal.
 */
@Composable
fun ResponseChart(
    series: List<SeriesBucket>,
    thresholdMs: Int?,
    modifier: Modifier = Modifier,
    lineColor: Color? = null,
    fillColor: Color? = null,
    gridLines: Boolean = false,
    strokeWidth: Dp = 1.5.dp,
) {
    val c = MaterialTheme.upWatchColors
    val line = lineColor ?: c.onSurface
    val fill = fillColor ?: line.copy(alpha = 0.05f)
    Canvas(modifier = modifier) {
        val n = series.size
        if (n == 0) return@Canvas
        val w = size.width
        val h = size.height
        val topPad = 6.dp.toPx()
        val bottomPad = 4.dp.toPx()
        val usableH = (h - topPad - bottomPad).coerceAtLeast(1f)
        val values = series.mapNotNull { it.averageResponseMs }
        val threshold = thresholdMs?.toDouble()
        val maxValue = max(values.maxOrNull() ?: 1.0, max(threshold ?: 0.0, 1.0)) * 1.15
        fun xFor(index: Int): Float = if (n == 1) w / 2f else index.toFloat() / (n - 1) * w
        fun yFor(value: Double): Float = topPad + (1.0 - value / maxValue).toFloat().coerceIn(0f, 1f) * usableH

        if (gridLines) {
            val gridColor = c.outline
            listOf(0.5f, 0.82f).forEach { frac ->
                drawLine(gridColor, Offset(0f, topPad + usableH * frac), Offset(w, topPad + usableH * frac), strokeWidth = 1.dp.toPx())
            }
        }
        if (threshold != null && threshold > 0) {
            val y = yFor(threshold)
            drawLine(
                color = c.statusSlow.copy(alpha = 0.65f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f),
            )
        }

        // Titik yang punya nilai respons; bucket kosong/gagal tanpa respons dilewati, garis menyambung.
        val points = ArrayList<Pair<Float, Float>>(n)
        val failures = ArrayList<Pair<Float, Float>>()
        for (i in 0 until n) {
            val bucket = series[i]
            val avg = bucket.averageResponseMs
            if (bucket.status == BucketStatus.DOWN) {
                failures += xFor(i) to if (avg != null) yFor(avg) else topPad
            }
            if (avg != null) points += xFor(i) to yFor(avg)
        }
        if (points.size >= 2) {
            val fillPath = Path().apply {
                moveTo(points.first().first, h)
                points.forEach { (x, y) -> lineTo(x, y) }
                lineTo(points.last().first, h)
                close()
            }
            drawPath(fillPath, fill)
            val linePath = Path().apply {
                moveTo(points.first().first, points.first().second)
                for (i in 1 until points.size) lineTo(points[i].first, points[i].second)
            }
            drawPath(
                linePath,
                line,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        } else if (points.size == 1) {
            drawCircle(line, radius = 2.dp.toPx(), center = Offset(points[0].first, points[0].second))
        }
        failures.forEach { (x, y) ->
            drawCircle(c.statusDown, radius = 3.5.dp.toPx(), center = Offset(x, y))
        }
    }
}

/** Strip 60 bar vertikal status pengecekan (gelap = sukses, merah = ada gagal di bucket itu). */
@Composable
fun UptimeStrip(series: List<SeriesBucket>, modifier: Modifier = Modifier, barCount: Int = 60) {
    val c = MaterialTheme.upWatchColors
    val down = rememberDownFlags(series, barCount)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until barCount) {
            Box(
                Modifier
                    .weight(1f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (down[i]) c.statusDown else c.outline),
            )
        }
    }
}

@Composable
private fun rememberDownFlags(series: List<SeriesBucket>, barCount: Int): List<Boolean> {
    if (series.isEmpty()) return List(barCount) { false }
    return List(barCount) { slot ->
        val start = floor(slot * series.size.toDouble() / barCount).toInt().coerceIn(0, series.size - 1)
        val end = (((slot + 1) * series.size.toDouble() / barCount).toInt()).coerceIn(start + 1, series.size)
        (start until end).any { series[it].status == BucketStatus.DOWN }
    }
}

/** Timeline blok Online/Offline (template PC / perangkat rumah). */
@Composable
fun StatusTimeline(series: List<SeriesBucket>, modifier: Modifier = Modifier, blocks: Int = 26) {
    val c = MaterialTheme.upWatchColors
    val states = List(blocks) { slot ->
        val start = floor(slot * series.size.toDouble() / blocks).toInt().coerceIn(0, (series.size - 1).coerceAtLeast(0))
        val end = (((slot + 1) * series.size.toDouble() / blocks).toInt()).coerceIn(start + 1, series.size.coerceAtLeast(1))
        val slice = series.subList(start.coerceAtMost(series.size), end.coerceAtMost(series.size))
        when {
            slice.any { it.status == BucketStatus.DOWN } -> TimelineBlock.OFFLINE
            slice.any { it.status != BucketStatus.NODATA } -> TimelineBlock.ONLINE
            else -> TimelineBlock.EMPTY
        }
    }
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        states.forEach { state ->
            val color = when (state) {
                TimelineBlock.ONLINE -> c.onSurfaceMuted.copy(alpha = 0.45f)
                TimelineBlock.OFFLINE -> c.statusDown
                TimelineBlock.EMPTY -> c.outline
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color),
            )
        }
    }
}

private enum class TimelineBlock { ONLINE, OFFLINE, EMPTY }

/** Diagram donat distribusi status + angka total di tengah. */
@Composable
fun DonutChart(counts: List<StatusCount>, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    val visible = counts.filter { it.count > 0 }
    val total = visible.sumOf { it.count }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.15f
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = c.surfaceContainerHigh,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke),
            )
            if (total > 0) {
                var start = -90f
                visible.forEach { slice ->
                    val sweep = slice.count.toFloat() / total * 360f
                    drawArc(
                        color = statusColorFor(slice.status, c),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt),
                    )
                    start += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(total.toString(), style = AppText.titleLg, color = c.onSurface)
            Text("Total", style = AppText.labelSm.copy(fontSize = 10.sp, lineHeight = 12.sp), color = c.onSurfaceMuted)
        }
    }
}

private fun statusColorFor(status: MonitorDisplayStatus, c: com.upwatch.app.ui.theme.UpWatchColors): Color = when (status) {
    MonitorDisplayStatus.UP -> c.statusNormal
    MonitorDisplayStatus.DEGRADED -> c.statusSlow
    MonitorDisplayStatus.DOWN -> c.statusDown
    MonitorDisplayStatus.PAUSED, MonitorDisplayStatus.UNKNOWN -> c.statusPaused
}

/** Peta panas 7 hari x 24 jam kegagalan (satu hue status DOWN, intensitas bertingkat). */
@Composable
fun HeatmapChart(data: HeatmapData, modifier: Modifier = Modifier) {
    val c = MaterialTheme.upWatchColors
    val counts = data.cells.associate { (it.dayOfWeek to it.hour) to it.count }
    val maxCount = max(data.maxCount, 1)
    val dayLabels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    Column(modifier = modifier.fillMaxWidth()) {
        dayLabels.forEachIndexed { row, label ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontSize = 9.sp, lineHeight = 10.sp, color = c.onSurfaceMuted, modifier = Modifier.width(28.dp))
                Row(
                    modifier = Modifier.weight(1f).height(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    for (hour in 0 until 24) {
                        val count = counts[(row + 1) to hour] ?: 0
                        val color = when {
                            count <= 0 -> c.surfaceContainerHigh
                            else -> {
                                val ratio = count.toFloat() / maxCount
                                c.statusDown.copy(alpha = if (ratio <= 0.34f) 0.35f else if (ratio <= 0.67f) 0.65f else 1f)
                            }
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.5.dp))
                                .background(color),
                        )
                    }
                }
            }
            if (row < dayLabels.lastIndex) Spacer(Modifier.height(2.dp))
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(28.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("00", "06", "12", "18", "23").forEach { hour ->
                    Text(hour, fontSize = 9.sp, lineHeight = 11.sp, color = c.onSurfaceMuted, style = AppText.monoXs.copy(fontSize = 9.sp, lineHeight = 11.sp))
                }
            }
        }
    }
}

/** Bar progres tipis 4dp dengan ujung membulat (uptime per monitor, bobot RTT hop). */
@Composable
fun V2ProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
) {
    val c = MaterialTheme.upWatchColors
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(c.surfaceContainerHigh),
    ) {
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color),
            )
        }
    }
}

/** Garis pemisah vertikal 1dp untuk sel grid statistik. */
@Composable
fun V2VerticalDivider(modifier: Modifier = Modifier, height: Dp = 56.dp) {
    val c = MaterialTheme.upWatchColors
    Box(modifier.width(1.dp).height(height).background(c.outline))
}
