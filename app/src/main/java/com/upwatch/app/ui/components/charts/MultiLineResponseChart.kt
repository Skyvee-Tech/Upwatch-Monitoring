package com.upwatch.app.ui.components.charts

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLineComponent
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.LineCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.upwatch.app.R
import com.upwatch.app.core.util.formatMs
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.MultiLineChartData
import com.upwatch.app.domain.logic.MultiLineSeries
import com.upwatch.app.ui.components.descriptionRes
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.JetBrainsMonoFontFamily
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography
import kotlinx.coroutines.runBlocking
import kotlin.math.roundToInt

private val LegendSwatchWidth = 14.dp
private val LegendSwatchHeight = 4.dp

/**
 * Grafik respons multi-seri Vico (PRD §10.4-D & §11): maks 5 monitor paling lambat dari
 * [MultiLineChartData], warna kategorikal per monitor, legenda bisa di-toggle (target 48dp),
 * sumbu Y mulai 0, marker multi-baris, animasi 600 ms atau mati kalau animasi sistem off.
 */
@Composable
fun MultiLineResponseChart(
    data: MultiLineChartData,
    range: MonitorRange,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val palette = colors.chartSeries
    val series = data.series
    val colorByMonitor = remember(series, palette) {
        series.mapIndexed { index, item -> item.monitorId to palette[index % palette.size] }.toMap()
    }
    // Toggle legenda lokal layar; reset saat data/rentang berubah.
    var hiddenIds by remember(data) { mutableStateOf(emptySet<Long>()) }
    val visibleSeries = series.filter { it.monitorId !in hiddenIds }

    val rangeDescription = stringResource(range.descriptionRes())
    val allHiddenText = stringResource(R.string.stats_multi_line_all_hidden)
    val dataDescription = when {
        !data.hasAnyPoint -> stringResource(R.string.stats_multi_line_cd_empty, rangeDescription)
        series.size <= 1 -> series.firstOrNull()?.let { item ->
            stringResource(
                R.string.stats_multi_line_cd_single,
                rangeDescription,
                item.monitorName,
                formatMs(item.averageMs.roundToInt()),
            )
        } ?: stringResource(R.string.stats_multi_line_cd_empty, rangeDescription)

        else -> {
            val slowest = series.maxByOrNull { it.averageMs } ?: series.first()
            val fastest = series.minByOrNull { it.averageMs } ?: series.last()
            stringResource(
                R.string.stats_multi_line_cd,
                rangeDescription,
                series.size,
                slowest.monitorName,
                formatMs(slowest.averageMs.roundToInt()),
                fastest.monitorName,
                formatMs(fastest.averageMs.roundToInt()),
            )
        }
    }
    val chartDescription = if (data.hasAnyPoint && visibleSeries.isEmpty()) allHiddenText else dataDescription

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!data.hasAnyPoint) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clearAndSetSemantics { contentDescription = chartDescription },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.detail_chart_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceMuted,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clearAndSetSemantics { contentDescription = chartDescription },
                contentAlignment = Alignment.Center,
            ) {
                if (visibleSeries.isEmpty()) {
                    Text(
                        text = allHiddenText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceMuted,
                    )
                } else {
                    VicoMultiLineChart(
                        data = data,
                        visibleSeries = visibleSeries,
                        colorByMonitor = colorByMonitor,
                        range = range,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            MultiLineLegend(
                series = series,
                colorByMonitor = colorByMonitor,
                hiddenIds = hiddenIds,
                onToggle = { monitorId ->
                    hiddenIds = if (monitorId in hiddenIds) hiddenIds - monitorId else hiddenIds + monitorId
                },
            )
        }
    }
}

@Composable
private fun MultiLineLegend(
    series: List<MultiLineSeries>,
    colorByMonitor: Map<Long, Color>,
    hiddenIds: Set<Long>,
    onToggle: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        series.forEach { item ->
            val visible = item.monitorId !in hiddenIds
            val seriesColor = colorByMonitor[item.monitorId] ?: colors.accent
            val shape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(if (visible) colors.surfaceElevated else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (visible) colors.outline else colors.outline.copy(alpha = 0.55f),
                        shape = shape,
                    )
                    .toggleable(
                        value = visible,
                        role = Role.Checkbox,
                        onValueChange = { onToggle(item.monitorId) },
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Canvas(modifier = Modifier.size(width = LegendSwatchWidth, height = LegendSwatchHeight)) {
                    drawRoundRect(
                        color = if (visible) seriesColor else colors.onSurfaceMuted.copy(alpha = 0.6f),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
                Text(
                    text = item.monitorName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (visible) colors.onSurface else colors.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatMs(item.averageMs.roundToInt()),
                    style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun rememberSeriesLine(
    color: Color,
    singlePoint: Boolean,
    surfaceColor: Color,
): LineCartesianLayer.Line {
    val singlePointDot = rememberShapeComponent(
        fill = Fill(color),
        shape = CircleShape,
        strokeFill = Fill(surfaceColor),
        strokeThickness = 2.dp,
    )
    return LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(Fill(color)),
        stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.dp, cap = StrokeCap.Round),
        pointProvider = if (singlePoint) {
            LineCartesianLayer.PointProvider.single(LineCartesianLayer.Point(singlePointDot, 8.dp))
        } else {
            null
        },
        interpolator = LineCartesianLayer.Interpolator.cubic(),
    )
}

@Composable
private fun VicoMultiLineChart(
    data: MultiLineChartData,
    visibleSeries: List<MultiLineSeries>,
    colorByMonitor: Map<Long, Color>,
    range: MonitorRange,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val resources = LocalResources.current
    val animationsEnabled = rememberAnimationsEnabled()
    val modelProducer = remember { CartesianChartModelProducer() }

    if (LocalInspectionMode.current) {
        // Preview tidak mendukung submit async; remember harus mengembalikan non-Unit (lint).
        remember(modelProducer, visibleSeries) {
            runBlocking { modelProducer.submit(visibleSeries) }
            visibleSeries.size
        }
    } else {
        LaunchedEffect(modelProducer, visibleSeries) {
            modelProducer.submit(visibleSeries)
        }
    }

    // Semua seri dibuat stabil per monitorId (bukan per subset visible) supaya warna tidak
    // tertukar saat legenda di-toggle.
    val linesByMonitor = data.series.associate { item ->
        item.monitorId to rememberSeriesLine(
            color = colorByMonitor[item.monitorId] ?: colors.accent,
            singlePoint = item.points.size == 1,
            surfaceColor = colors.surface,
        )
    }
    val fallbackLine = linesByMonitor.values.firstOrNull() ?: return
    val lineProvider = remember(linesByMonitor, fallbackLine) {
        LineCartesianLayer.LineProvider { seriesKey, _, _ ->
            linesByMonitor[seriesKey] ?: fallbackLine
        }
    }

    val maxX = (data.bucketCount - 1).coerceAtLeast(1).toDouble()
    val rangeProvider = remember(data.maxY, maxX) {
        CartesianLayerRangeProvider.fixed(minX = 0.0, maxX = maxX, minY = 0.0, maxY = data.maxY)
    }
    val bucketMillis = ((data.windowEndMillis - data.windowStartMillis) / data.bucketCount.coerceAtLeast(1))
        .coerceAtLeast(1L)
    fun bucketTime(index: Int): Long {
        val safeIndex = index.coerceIn(0, (data.bucketCount - 1).coerceAtLeast(0))
        return data.windowStartMillis + bucketMillis * safeIndex
    }

    val axisLabelStyle = TextStyle(
        color = colors.onSurfaceMuted,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontFamily = JetBrainsMonoFontFamily,
    )
    val startAxis = VerticalAxis.rememberStart(
        line = null,
        label = rememberAxisLabelComponent(style = axisLabelStyle, margins = Insets(end = 6.dp)),
        tick = null,
        guideline = rememberAxisGuidelineComponent(
            fill = Fill(colors.outline.copy(alpha = 0.7f)),
            thickness = 1.dp,
        ),
        valueFormatter = remember { CartesianValueFormatter { _, value, _ -> formatMs(value.roundToInt()) } },
        itemPlacer = remember { VerticalAxis.ItemPlacer.count(count = { 4 }) },
    )
    val bottomAxis = HorizontalAxis.rememberBottom(
        line = rememberAxisLineComponent(fill = Fill(colors.outline), thickness = 1.dp),
        label = rememberAxisLabelComponent(style = axisLabelStyle, margins = Insets(top = 6.dp)),
        tick = null,
        guideline = null,
        valueFormatter = remember(data.windowStartMillis, data.bucketCount, range) {
            CartesianValueFormatter { _, value, _ ->
                formatAxisTime(bucketTime(value.roundToInt()), range)
            }
        },
        itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned(spacing = { 22 }) },
    )

    val palette = colors.chartSeries
    val surfaceFill = Fill(colors.surface)
    val indicatorByColor = mapOf(
        palette[0] to rememberShapeComponent(Fill(palette[0]), CircleShape, strokeFill = surfaceFill, strokeThickness = 2.dp),
        palette[1] to rememberShapeComponent(Fill(palette[1]), CircleShape, strokeFill = surfaceFill, strokeThickness = 2.dp),
        palette[2] to rememberShapeComponent(Fill(palette[2]), CircleShape, strokeFill = surfaceFill, strokeThickness = 2.dp),
        palette[3] to rememberShapeComponent(Fill(palette[3]), CircleShape, strokeFill = surfaceFill, strokeThickness = 2.dp),
        palette[4] to rememberShapeComponent(Fill(palette[4]), CircleShape, strokeFill = surfaceFill, strokeThickness = 2.dp),
    )
    val visibleById = remember(visibleSeries) { visibleSeries.associateBy { it.monitorId } }
    val markerValueFormatter = remember(visibleSeries, data, range, resources, visibleById) {
        DefaultCartesianMarker.ValueFormatter { _, targets ->
            val rawIndex = targets.firstOrNull()?.x?.roundToInt()
            if (rawIndex == null) {
                ""
            } else {
                val time = formatTooltipTime(bucketTime(rawIndex), range)
                val points = targets
                    .filterIsInstance<LineCartesianLayerMarkerTarget>()
                    .flatMap { it.points }
                val lines = ArrayList<CharSequence>(points.size + 1)
                lines += time
                points.forEach { point ->
                    val monitorId = point.entry.seriesKey as? Long
                    val seriesItem = visibleById[monitorId]
                    if (seriesItem != null) {
                        lines += resources.getString(
                            R.string.stats_multi_line_series_value,
                            seriesItem.monitorName,
                            formatMs(point.entry.y.roundToInt()),
                        )
                    }
                }
                lines.joinToString("\n")
            }
        }
    }
    val marker = rememberDefaultCartesianMarker(
        label = rememberTextComponent(
            style = TextStyle(
                color = colors.onSurface,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
            ),
            lineCount = 6,
            padding = Insets(horizontal = 8.dp, vertical = 4.dp),
            background = rememberShapeComponent(
                fill = Fill(colors.surfaceElevated),
                shape = RoundedCornerShape(8.dp),
                strokeFill = Fill(colors.outline),
                strokeThickness = 1.dp,
            ),
        ),
        valueFormatter = markerValueFormatter,
        indicator = { color -> indicatorByColor[color] ?: indicatorByColor.getValue(palette[0]) },
        indicatorSize = 10.dp,
        guideline = rememberLineComponent(
            fill = Fill(colors.onSurfaceMuted.copy(alpha = 0.4f)),
            thickness = 1.dp,
        ),
    )

    val chart = rememberCartesianChart(
        rememberLineCartesianLayer(
            lineProvider = lineProvider,
            rangeProvider = rangeProvider,
        ),
        startAxis = startAxis,
        bottomAxis = bottomAxis,
        marker = marker,
    )
    val animationSpec: AnimationSpec<Float>? = if (animationsEnabled) {
        tween(durationMillis = 600, easing = LinearOutSlowInEasing)
    } else {
        null
    }
    CartesianChartHost(
        chart = chart,
        modelProducer = modelProducer,
        modifier = modifier,
        scrollState = rememberVicoScrollState(scrollEnabled = false),
        zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
        animationSpec = animationSpec,
        initialAnimationSpec = animationSpec,
    )
}

private suspend fun CartesianChartModelProducer.submit(series: List<MultiLineSeries>) {
    runTransaction {
        lineModel {
            series.forEach { item ->
                if (item.points.isNotEmpty()) {
                    series(
                        item.points.map { it.x },
                        item.points.map { it.y },
                        key = item.monitorId,
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun MultiLineResponseChartPreview() {
    val state = PreviewData.statsContentState
    UpWatchTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.upWatchColors.surface)
                .padding(16.dp),
        ) {
            MultiLineResponseChart(
                data = state.data.multiLine,
                range = state.range,
            )
        }
    }
}
