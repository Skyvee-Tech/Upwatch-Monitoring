package com.upwatch.app.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.R
import com.upwatch.app.domain.logic.StatusCount
import com.upwatch.app.ui.components.color
import com.upwatch.app.ui.components.icon
import com.upwatch.app.ui.components.labelRes
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography

private val DonutSize = 168.dp
private val DonutStroke = 24.dp
private const val DONUT_START_ANGLE = -90f

// Celah kecil biar irisan nyambung tetap kebaca terpisah tanpa membuang proporsi.
private const val DONUT_GAP_DEGREES = 3f

/**
 * Donut distribusi status (PRD §10.4-D & §11): arc per status, celah kecil, total di tengah.
 * Legenda wajib ikon + teks karena warna status bukan satu-satunya penanda.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DonutChart(
    statusCounts: List<StatusCount>,
    totalMonitors: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    LaunchedEffect(statusCounts, animationsEnabled) {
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

    val total = statusCounts.sumOf { it.count }
    // Warna status diambil di fase komposisi; draw scope Canvas bukan @Composable.
    val slices = statusCounts.map { slice -> slice to slice.status.color }
    val resources = LocalResources.current
    val description = if (total <= 0) {
        resources.getString(R.string.stats_donut_cd_empty, totalMonitors)
    } else {
        val breakdown = statusCounts.joinToString(", ") { slice ->
            "${resources.getString(slice.status.labelRes())} ${slice.count}"
        }
        resources.getString(R.string.stats_donut_cd, totalMonitors, breakdown)
    }
    val trackColor = colors.surfaceElevated

    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(modifier = Modifier.size(DonutSize), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = DonutStroke.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                val arcTopLeft = Offset(inset, inset)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                )
                if (total <= 0) return@Canvas
                val gap = if (slices.size > 1) DONUT_GAP_DEGREES else 0f
                var cumulativeFraction = 0f
                slices.forEach { (slice, sliceColor) ->
                    val fraction = slice.count / total.toFloat()
                    val startAngle = DONUT_START_ANGLE + cumulativeFraction * 360f * progress.value + gap / 2f
                    val sweepAngle = (fraction * 360f * progress.value - gap).coerceAtLeast(0f)
                    if (sweepAngle > 0f) {
                        drawArc(
                            color = sliceColor,
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                        )
                    }
                    cumulativeFraction += fraction
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = totalMonitors.toString(),
                    style = MaterialTheme.upWatchTypography.numeric.copy(
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = colors.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.stats_monitor_unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                )
            }
        }
        if (statusCounts.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                statusCounts.forEach { slice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = slice.status.icon(),
                            contentDescription = null,
                            tint = slice.status.color,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(slice.status.labelRes()),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = slice.count.toString(),
                            style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 12.sp, lineHeight = 16.sp),
                            color = colors.onSurfaceMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun DonutChartPreview() {
    val data = PreviewData.statsContentState.data
    UpWatchTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            DonutChart(
                statusCounts = data.statusCounts,
                totalMonitors = data.totalMonitors,
            )
        }
    }
}
