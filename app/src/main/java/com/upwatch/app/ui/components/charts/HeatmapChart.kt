package com.upwatch.app.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.R
import com.upwatch.app.domain.logic.HeatmapData
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.JetBrainsMonoFontFamily
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography
import kotlin.math.roundToInt

private val CellHeight = 18.dp
private val CellGap = 2.dp
private val DayLabelWidth = 32.dp
private val DayLabelGap = 6.dp
private val GridHeight = CellHeight * 7 + CellGap * 6
private const val HOURS = 24
private const val DAYS = 7

/**
 * Heatmap kegagalan 7 hari x 24 jam (PRD §10.4-D & §11): sel rounded, satu hue `down`
 * dengan lightness naik mengikuti jumlah gagal, sel 0 netral. Tekan/geser memunculkan tooltip.
 */
@Composable
fun HeatmapChart(
    data: HeatmapData,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    LaunchedEffect(data, animationsEnabled) {
        if (animationsEnabled) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
            )
        } else {
            progress.snapTo(1f)
        }
    }

    val dayLabels = stringArrayResource(R.array.stats_heatmap_days)
    val hourMarks = stringArrayResource(R.array.stats_heatmap_hours)
    val resources = LocalResources.current
    val totalCells = data.cells
    val peakCell = data.peakCell
    val peakDay = peakCell?.let { dayLabels.getOrNull(it.dayOfWeek - 1) }.orEmpty()
    val peakHour = peakCell?.let {
        resources.getString(R.string.stats_heatmap_hour_label, it.hour)
    }.orEmpty()
    val hasFailures = data.totalFailures > 0 && peakCell != null
    val description = if (hasFailures) {
        resources.getString(R.string.stats_heatmap_cd, data.totalFailures, peakDay, peakHour, data.maxCount)
    } else {
        resources.getString(R.string.stats_heatmap_cd_empty)
    }
    val summaryText = if (hasFailures) {
        stringResource(R.string.stats_heatmap_summary, data.totalFailures, peakDay, peakHour, data.maxCount)
    } else {
        stringResource(R.string.stats_heatmap_empty)
    }

    // Warna netral sel 0 dibuat solid dari surface+outline supaya kelihatan di tema terang & gelap.
    val emptyColor = lerp(colors.surface, colors.outline, 0.6f)
    val failColor = colors.down

    var pressedCell by remember(data) { mutableStateOf<HeatmapDataCellKey?>(null) }
    var containerWidth by remember { mutableIntStateOf(0) }
    var tooltipWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val labelAreaPx = with(density) { (DayLabelWidth + DayLabelGap).toPx() }
    val cellGapPx = with(density) { CellGap.toPx() }
    val tooltipShape = RoundedCornerShape(8.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.width(DayLabelWidth),
                        verticalArrangement = Arrangement.spacedBy(CellGap),
                    ) {
                        dayLabels.forEach { label ->
                            Box(modifier = Modifier.height(CellHeight), contentAlignment = Alignment.CenterStart) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceMuted,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(DayLabelGap))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(GridHeight)
                                .onSizeChanged { containerWidth = it.width },
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(totalCells) {
                                        if (totalCells.isEmpty()) return@pointerInput
                                        fun cellAt(position: Offset): HeatmapDataCellKey? {
                                            if (size.width <= 0 || size.height <= 0) return null
                                            val gap = CellGap.toPx()
                                            val cellWidth = (size.width - gap * (HOURS - 1)) / HOURS
                                            val cellHeight = (size.height - gap * (DAYS - 1)) / DAYS
                                            if (cellWidth <= 0f || cellHeight <= 0f) return null
                                            val col = (position.x / (cellWidth + gap)).toInt().coerceIn(0, HOURS - 1)
                                            val row = (position.y / (cellHeight + gap)).toInt().coerceIn(0, DAYS - 1)
                                            val day = row + 1
                                            val cell = totalCells.getOrNull(row * HOURS + col)
                                                ?.takeIf { it.dayOfWeek == day && it.hour == col }
                                                ?: totalCells.firstOrNull { it.dayOfWeek == day && it.hour == col }
                                            return cell?.let { HeatmapDataCellKey(it.dayOfWeek, it.hour, it.count) }
                                        }
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            pressedCell = cellAt(down.position)
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                pressedCell = cellAt(change.position)
                                                if (!change.pressed) break
                                            }
                                            pressedCell = null
                                        }
                                    },
                            ) {
                                if (totalCells.isEmpty()) return@Canvas
                                val gap = CellGap.toPx()
                                val cellWidth = (size.width - gap * (HOURS - 1)) / HOURS
                                val cellHeight = (size.height - gap * (DAYS - 1)) / DAYS
                                if (cellWidth <= 0f || cellHeight <= 0f) return@Canvas
                                val radius = CornerRadius(3.dp.toPx())
                                val selected = pressedCell
                                clipRect(right = size.width * progress.value) {
                                    totalCells.forEach { cell ->
                                        val col = cell.hour
                                        val row = cell.dayOfWeek - 1
                                        if (col !in 0 until HOURS || row !in 0 until DAYS) return@forEach
                                        val left = col * (cellWidth + gap)
                                        val top = row * (cellHeight + gap)
                                        drawRoundRect(
                                            color = cellColor(cell.count, data.maxCount, emptyColor, failColor),
                                            topLeft = Offset(left, top),
                                            size = Size(cellWidth, cellHeight),
                                            cornerRadius = radius,
                                        )
                                    }
                                }
                                if (selected != null) {
                                    val col = selected.hour
                                    val row = selected.dayOfWeek - 1
                                    if (col in 0 until HOURS && row in 0 until DAYS && progress.value >= 1f) {
                                        val left = col * (cellWidth + gap)
                                        val top = row * (cellHeight + gap)
                                        drawRoundRect(
                                            color = colors.onSurface,
                                            topLeft = Offset(left, top),
                                            size = Size(cellWidth, cellHeight),
                                            cornerRadius = radius,
                                            style = Stroke(width = 1.5.dp.toPx()),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            hourMarks.forEach { mark ->
                                Text(
                                    text = mark,
                                    style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                    color = colors.onSurfaceMuted,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                pressedCell?.let { cell ->
                    val dayLabel = dayLabels.getOrNull(cell.dayOfWeek - 1).orEmpty()
                    val hour = resources.getString(R.string.stats_heatmap_hour_label, cell.hour)
                    val tooltipText = if (cell.count > 0) {
                        resources.getString(R.string.stats_heatmap_tooltip, dayLabel, hour, cell.count)
                    } else {
                        resources.getString(R.string.stats_heatmap_tooltip_empty, dayLabel, hour)
                    }
                    val cellWidthPx = (containerWidth - cellGapPx * (HOURS - 1)) / HOURS
                    val cellCenterX = labelAreaPx + cell.hour * (cellWidthPx + cellGapPx) + cellWidthPx / 2f
                    val outerWidth = labelAreaPx + containerWidth
                    val tooltipX = (cellCenterX - tooltipWidth / 2f)
                        .coerceIn(0f, (outerWidth - tooltipWidth).coerceAtLeast(0f))
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(tooltipX.roundToInt(), 0) }
                            .onSizeChanged { tooltipWidth = it.width }
                            .clip(tooltipShape)
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.outline, tooltipShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = tooltipText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                            ),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.stats_heatmap_less),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                )
                Canvas(modifier = Modifier.width(72.dp).height(8.dp)) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(emptyColor, failColor)),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
                Text(
                    text = stringResource(R.string.stats_heatmap_more),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                )
            }
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceMuted,
            )
    }
}

private data class HeatmapDataCellKey(val dayOfWeek: Int, val hour: Int, val count: Int)

private fun cellColor(count: Int, maxCount: Int, emptyColor: Color, failColor: Color): Color {
    if (count <= 0 || maxCount <= 0) return emptyColor
    val ratio = (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
    return lerp(emptyColor, failColor, 0.22f + 0.78f * ratio)
}

@ThemePreviews
@Composable
private fun HeatmapChartPreview() {
    UpWatchTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.upWatchColors.surface)
                .padding(16.dp),
        ) {
            HeatmapChart(data = PreviewData.statsContentState.data.heatmap)
        }
    }
}
