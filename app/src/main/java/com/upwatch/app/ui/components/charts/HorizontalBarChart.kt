package com.upwatch.app.ui.components.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.R
import com.upwatch.app.core.util.formatPercent
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.MonitorUptimeBar
import com.upwatch.app.ui.components.descriptionRes
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import com.upwatch.app.ui.theme.upWatchTypography

/**
 * Bar uptime horizontal per monitor (PRD §10.4-D & §11), urut dari data (terendah dulu,
 * tanpa data paling bawah). Gradient satu hue, label persen mono di ujung baris, draw-in 600 ms.
 */
@Composable
fun HorizontalBarChart(
    bars: List<MonitorUptimeBar>,
    range: MonitorRange,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    LaunchedEffect(bars, animationsEnabled) {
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

    val resources = LocalResources.current
    val rangeDescription = stringResource(range.descriptionRes())
    val withData = bars.filter { it.uptimePercent != null }
    val description = if (withData.isEmpty()) {
        resources.getString(R.string.stats_uptime_bar_cd_empty, rangeDescription)
    } else {
        val lowest = withData.first()
        val highest = withData.last()
        resources.getString(
            R.string.stats_uptime_bar_cd,
            bars.size,
            rangeDescription,
            lowest.monitorName,
            formatPercent(lowest.uptimePercent),
            highest.monitorName,
            formatPercent(highest.uptimePercent),
        )
    }
    val trackColor = colors.surfaceElevated
    val barGradient = listOf(colors.accent.copy(alpha = 0.55f), colors.accent)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        bars.forEach { bar ->
            val percent = bar.uptimePercent
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = bar.monitorName,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatPercent(percent),
                        style = MaterialTheme.upWatchTypography.numeric.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = if (percent == null) colors.onSurfaceMuted else colors.onSurface,
                        maxLines = 1,
                    )
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                    val radius = CornerRadius(size.height / 2f)
                    drawRoundRect(color = trackColor, cornerRadius = radius)
                    if (percent == null) return@Canvas
                    val fraction = (percent / 100.0).toFloat().coerceIn(0f, 1f) * progress.value
                    val fillWidth = size.width * fraction
                    if (fillWidth <= 0f) return@Canvas
                    drawRoundRect(
                        brush = Brush.horizontalGradient(colors = barGradient, startX = 0f, endX = size.width),
                        topLeft = Offset.Zero,
                        size = Size(fillWidth, size.height),
                        cornerRadius = radius,
                    )
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun HorizontalBarChartPreview() {
    val state = PreviewData.statsContentState
    UpWatchTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.upWatchColors.surface)
                .padding(16.dp),
        ) {
            HorizontalBarChart(
                bars = state.data.uptimeBars,
                range = state.range,
            )
        }
    }
}
