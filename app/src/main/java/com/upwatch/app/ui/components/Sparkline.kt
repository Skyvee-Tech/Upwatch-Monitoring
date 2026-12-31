package com.upwatch.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.upwatch.app.R
import com.upwatch.app.core.util.formatMs
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors

/**
 * Sparkline 30 check terakhir (Canvas, PRD §11): garis 2dp, area gradient tipis,
 * segmen gagal merah, titik terakhir menonjol. Data urut lama -> baru.
 */
@Composable
fun Sparkline(
    checks: List<CheckResult>,
    status: MonitorDisplayStatus,
    modifier: Modifier = Modifier,
    animateDrawIn: Boolean = true,
    uptimeDescription: String? = null,
) {
    val colors = MaterialTheme.upWatchColors
    val successColor = when (status) {
        MonitorDisplayStatus.DEGRADED -> colors.degraded
        MonitorDisplayStatus.PAUSED -> colors.paused
        MonitorDisplayStatus.UNKNOWN -> colors.unknown
        MonitorDisplayStatus.UP, MonitorDisplayStatus.DOWN -> colors.up
    }
    val failureColor = colors.down
    val animationsEnabled = rememberAnimationsEnabled()
    val drawProgress = remember {
        Animatable(if (animateDrawIn && animationsEnabled) 0f else 1f)
    }
    LaunchedEffect(animateDrawIn, animationsEnabled) {
        if (animateDrawIn && animationsEnabled) {
            drawProgress.snapTo(0f)
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = LinearOutSlowInEasing),
            )
        } else {
            drawProgress.snapTo(1f)
        }
    }

    val successCount = checks.count { it.isSuccess }
    val failureCount = checks.size - successCount
    val lastResponseText = checks.lastOrNull()?.responseTimeMs?.let { formatMs(it) }
        ?: stringResource(R.string.sparkline_last_response_none)
    val chartDescription = if (checks.isEmpty()) {
        stringResource(R.string.sparkline_cd_empty)
    } else if (uptimeDescription != null) {
        stringResource(
            R.string.sparkline_cd_uptime,
            uptimeDescription,
            checks.size,
            successCount,
            failureCount,
            lastResponseText,
        )
    } else {
        stringResource(R.string.sparkline_cd, checks.size, successCount, failureCount, lastResponseText)
    }

    Canvas(
        modifier = modifier.semantics { contentDescription = chartDescription },
    ) {
        if (checks.isEmpty()) return@Canvas
        val progress = drawProgress.value
        val inset = 6.dp.toPx()
        val plotLeft = inset
        val plotRight = size.width - inset
        val plotTop = inset
        val plotBottom = size.height - inset
        val plotWidth = plotRight - plotLeft
        val plotHeight = plotBottom - plotTop
        if (plotWidth <= 0f || plotHeight <= 0f) return@Canvas

        // Skala 0..nilai tertinggi: area dari baseline bikin perbedaan latensi kebaca jujur.
        val values = checks.map { check ->
            if (check.isSuccess) check.responseTimeMs?.coerceAtLeast(0)?.toFloat() else null
        }
        val maxValue = values.filterNotNull().maxOrNull()?.takeIf { it > 0f } ?: 1f
        val stepX = if (checks.size == 1) 0f else plotWidth / (checks.size - 1).toFloat()
        val points = checks.indices.map { index ->
            val x = if (checks.size == 1) (plotLeft + plotRight) / 2f else plotLeft + stepX * index
            val value = values[index] ?: 0f
            Offset(x, plotBottom - (value / maxValue) * plotHeight)
        }

        val revealX = plotLeft + (plotWidth + inset) * progress
        clipRect(right = revealX.coerceAtMost(size.width)) {
            // Area gradient tipis di bawah segmen yang sukses semua.
            var index = 0
            while (index < checks.size) {
                if (!checks[index].isSuccess) {
                    index++
                    continue
                }
                var end = index
                while (end + 1 < checks.size && checks[end + 1].isSuccess) end++
                if (end > index) {
                    val fillPath = Path().apply {
                        moveTo(points[index].x, plotBottom)
                        lineTo(points[index].x, points[index].y)
                        for (pointIndex in index + 1..end) {
                            lineTo(points[pointIndex].x, points[pointIndex].y)
                        }
                        lineTo(points[end].x, plotBottom)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                successColor.copy(alpha = 0.22f),
                                successColor.copy(alpha = 0.02f),
                            ),
                            startY = plotTop,
                            endY = plotBottom,
                        ),
                    )
                }
                index = end + 1
            }

            // Garis: segmen yang menyentuh check gagal selalu merah.
            for (index in 1 until checks.size) {
                val failedSegment = !checks[index].isSuccess || !checks[index - 1].isSuccess
                drawLine(
                    color = if (failedSegment) failureColor else successColor,
                    start = points[index - 1],
                    end = points[index],
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            checks.forEachIndexed { index, check ->
                if (!check.isSuccess) {
                    drawCircle(color = failureColor, radius = 1.75.dp.toPx(), center = points[index])
                }
            }

            // Titik terakhir menonjol; ring warna permukaan kartu biar kebaca di atas garis.
            val lastColor = if (checks.last().isSuccess) successColor else failureColor
            val dotAlpha = ((progress - 0.65f) / 0.35f).coerceIn(0f, 1f)
            if (dotAlpha > 0f) {
                drawCircle(color = colors.surface, radius = 6.dp.toPx(), center = points.last(), alpha = dotAlpha)
                drawCircle(color = lastColor, radius = 4.dp.toPx(), center = points.last(), alpha = dotAlpha)
            }
        }
    }
}

@ThemePreviews
@Composable
private fun SparklinePreview() {
    UpWatchTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.upWatchColors.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Sparkline(
                checks = PreviewData.sparkline(baseMs = 210),
                status = MonitorDisplayStatus.UP,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                animateDrawIn = false,
            )
            Sparkline(
                checks = PreviewData.sparkline(failures = setOf(8), baseMs = 300),
                status = MonitorDisplayStatus.UP,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                animateDrawIn = false,
            )
            Sparkline(
                checks = PreviewData.sparkline(baseMs = 2_400),
                status = MonitorDisplayStatus.DEGRADED,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                animateDrawIn = false,
            )
            Sparkline(
                checks = PreviewData.sparkline(failures = (24..29).toSet(), baseMs = 215),
                status = MonitorDisplayStatus.DOWN,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                animateDrawIn = false,
            )
        }
    }
}
