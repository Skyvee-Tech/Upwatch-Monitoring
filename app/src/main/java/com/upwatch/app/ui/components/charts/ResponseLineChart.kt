package com.upwatch.app.ui.components.charts

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.DashedShape
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.Position
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.upwatch.app.R
import com.upwatch.app.core.util.formatMs
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.ResponseChartBuilder
import com.upwatch.app.domain.logic.ResponseChartData
import com.upwatch.app.domain.model.BucketStatus
import com.upwatch.app.domain.model.ResponseStats
import com.upwatch.app.domain.model.SeriesBucket
import com.upwatch.app.ui.components.descriptionRes
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.JetBrainsMonoFontFamily
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import kotlin.math.roundToInt
import kotlinx.coroutines.runBlocking

private const val SERIES_RESPONSE = "response"
private const val SERIES_FAILURE = "failure"

/**
 * Grafik respons Vico (PRD 15): gradient fill, garis batas lambat putus-putus, titik gagal merah,
 * marker/tooltip saat ditekan, dan animasi draw-in. Semua sumbu memakai bucket dari Downsampler.
 * Ringkasan grafik buat TalkBack diambil dari [stats] supaya sama dengan kartu statistik.
 */
@Composable
fun ResponseLineChart(
    buckets: List<SeriesBucket>,
    range: MonitorRange,
    slowThresholdMs: Int,
    stats: ResponseStats?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val data = remember(buckets, slowThresholdMs) { ResponseChartBuilder.build(buckets, slowThresholdMs) }
    val rangeDescription = stringResource(range.descriptionRes())
    val description = if (data.hasAnyPoint) {
        stringResource(
            R.string.detail_chart_cd,
            rangeDescription,
            formatMs(stats?.averageMs?.roundToInt()),
            formatMs(stats?.maxMs),
            formatMs(slowThresholdMs),
            data.failurePoints.size,
        )
    } else {
        stringResource(R.string.detail_chart_cd_empty, rangeDescription)
    }

    Box(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (data.hasAnyPoint) {
            VicoResponseChart(
                data = data,
                buckets = buckets,
                range = range,
                slowThresholdMs = slowThresholdMs,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = stringResource(R.string.detail_chart_empty),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun VicoResponseChart(
    data: ResponseChartData,
    buckets: List<SeriesBucket>,
    range: MonitorRange,
    slowThresholdMs: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    // LocalResources (bukan LocalContext) biar string ikut tema/bahasa saat konfigurasi berubah.
    val resources = LocalResources.current
    val animationsEnabled = rememberAnimationsEnabled()
    val modelProducer = remember { CartesianChartModelProducer() }

    if (LocalInspectionMode.current) {
        // Preview nggak dukung eksekusi async; contoh resmi Vico pakai runBlocking di sini saja.
        remember(modelProducer, data) {
            runBlocking { modelProducer.submit(data) }
            data
        }
    } else {
        LaunchedEffect(modelProducer, data) {
            modelProducer.submit(data)
        }
    }

    val accent = colors.accent
    val slowColor = colors.degraded
    val axisLabelStyle = TextStyle(
        color = colors.onSurfaceMuted,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontFamily = JetBrainsMonoFontFamily,
    )

    val successDot = rememberShapeComponent(Fill(accent), CircleShape)
    val failureDot = rememberShapeComponent(Fill(colors.down), CircleShape)
    // Indikator marker dibuat sekali; lambda indicator cuma mengembalikan komponen ini.
    val markerIndicator = rememberShapeComponent(
        fill = Fill(accent),
        shape = CircleShape,
        strokeFill = Fill(colors.surface),
        strokeThickness = 2.dp,
    )
    val successLine = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(Fill(accent)),
        stroke = LineCartesianLayer.LineStroke.Continuous(thickness = 2.dp, cap = StrokeCap.Round),
        areaFill = LineCartesianLayer.AreaFill.single(
            Fill(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.02f)),
                ),
            ),
        ),
        // Satu titik sukses nggak menghasilkan garis, jadi dikasih titik penanda.
        pointProvider = if (data.successPoints.size == 1) {
            LineCartesianLayer.PointProvider.single(LineCartesianLayer.Point(successDot, 8.dp))
        } else {
            null
        },
        interpolator = LineCartesianLayer.Interpolator.cubic(),
    )
    // Seri gagal cuma menyumbang titik merah di baseline; garis penghubungnya transparan.
    val failureLine = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(Fill(Color.Transparent)),
        pointProvider = LineCartesianLayer.PointProvider.single(
            LineCartesianLayer.Point(failureDot, 8.dp),
        ),
    )
    val lineProvider = remember(successLine, failureLine) {
        LineCartesianLayer.LineProvider { seriesKey, _, _ ->
            if (seriesKey == SERIES_FAILURE) failureLine else successLine
        }
    }

    val maxX = (buckets.size - 1).coerceAtLeast(1).toDouble()
    val rangeProvider = remember(data.maxY, maxX) {
        CartesianLayerRangeProvider.fixed(minX = 0.0, maxX = maxX, minY = 0.0, maxY = data.maxY)
    }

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
        valueFormatter = remember(buckets, range) {
            CartesianValueFormatter { _, value, _ ->
                val bucket = buckets.getOrNull(value.roundToInt().coerceIn(0, buckets.lastIndex.coerceAtLeast(0)))
                bucket?.let { formatAxisTime(it.startMillis, range) }.orEmpty()
            }
        },
        itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned(spacing = { 22 }) },
    )

    val slowLine = rememberLineComponent(
        fill = Fill(slowColor),
        thickness = 1.5.dp,
        shape = DashedShape(dashLength = 5.dp, gapLength = 4.dp),
    )
    val slowLabelText = stringResource(R.string.detail_chart_legend_slow, formatMs(slowThresholdMs))
    val slowLabelComponent = rememberTextComponent(
        style = TextStyle(color = slowColor, fontSize = 10.sp, lineHeight = 12.sp, fontFamily = JetBrainsMonoFontFamily),
        padding = Insets(horizontal = 4.dp, vertical = 1.dp),
        background = rememberShapeComponent(Fill(colors.surface), RoundedCornerShape(4.dp)),
    )
    val slowDecorations = remember(slowLine, slowLabelComponent, slowLabelText, slowThresholdMs) {
        listOf(
            HorizontalLine(
                y = { slowThresholdMs.toDouble() },
                line = slowLine,
                labelComponent = slowLabelComponent,
                label = { slowLabelText },
                horizontalLabelPosition = Position.Horizontal.End,
                verticalLabelPosition = Position.Vertical.Bottom,
            ),
        )
    }

    val markerValueFormatter = remember(buckets, range, resources) {
        DefaultCartesianMarker.ValueFormatter { _, targets ->
            val index = targets.firstOrNull()?.x?.roundToInt()
            if (index == null || buckets.isEmpty()) {
                ""
            } else {
                val bucket = buckets[index.coerceIn(0, buckets.lastIndex)]
                val time = formatTooltipTime(bucket.startMillis, range)
                val value = if (bucket.status == BucketStatus.DOWN) {
                    resources.getString(R.string.detail_chart_legend_failure)
                } else {
                    bucket.averageResponseMs?.let { formatMs(it.roundToInt()) }
                        ?: resources.getString(R.string.value_empty)
                }
                resources.getString(R.string.detail_tooltip, time, value)
            }
        }
    }
    val marker = rememberDefaultCartesianMarker(
        label = rememberTextComponent(
            style = TextStyle(
                color = colors.onSurface,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Medium,
            ),
            padding = Insets(horizontal = 8.dp, vertical = 4.dp),
            background = rememberShapeComponent(
                fill = Fill(colors.surfaceElevated),
                shape = RoundedCornerShape(8.dp),
                strokeFill = Fill(colors.outline),
                strokeThickness = 1.dp,
            ),
        ),
        valueFormatter = markerValueFormatter,
        indicator = { markerIndicator },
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
        decorations = slowDecorations,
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
        // Zoom.Content memastikan 90 bucket selalu muat di lebar kartu.
        zoomState = rememberVicoZoomState(zoomEnabled = false, initialZoom = Zoom.Content),
        animationSpec = animationSpec,
        initialAnimationSpec = animationSpec,
    )
}

private suspend fun CartesianChartModelProducer.submit(data: ResponseChartData) {
    runTransaction {
        lineModel {
            if (data.successPoints.isNotEmpty()) {
                series(
                    data.successPoints.map { it.x },
                    data.successPoints.map { it.y },
                    key = SERIES_RESPONSE,
                )
            }
            if (data.failurePoints.isNotEmpty()) {
                series(
                    data.failurePoints.map { it.x },
                    data.failurePoints.map { it.y },
                    key = SERIES_FAILURE,
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun ResponseLineChartPreview() {
    val state = PreviewData.incidentDetailState
    UpWatchTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.upWatchColors.surface)
                .padding(16.dp),
        ) {
            ResponseLineChart(
                buckets = state.series,
                range = state.range,
                slowThresholdMs = state.monitor?.slowThresholdMs ?: 2_000,
                stats = state.stats,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun ResponseLineChartEmptyPreview() {
    val state = PreviewData.emptyDetailState
    UpWatchTheme {
        Box(
            modifier = Modifier
                .background(MaterialTheme.upWatchColors.surface)
                .padding(16.dp),
        ) {
            ResponseLineChart(
                buckets = state.series,
                range = state.range,
                slowThresholdMs = 2_000,
                stats = state.stats,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
            )
        }
    }
}
