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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.R
import com.upwatch.app.core.util.formatPercent
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.model.BucketStatus
import com.upwatch.app.domain.model.SeriesBucket
import com.upwatch.app.ui.components.descriptionRes
import com.upwatch.app.ui.components.rememberAnimationsEnabled
import com.upwatch.app.ui.preview.PreviewData
import com.upwatch.app.ui.theme.JetBrainsMonoFontFamily
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors
import kotlin.math.roundToInt

private val BarHeight = 34.dp
private val BarAreaHeight = 64.dp

/**
 * Uptime bar gaya status page (PRD §11): satu segmen rounded per bucket, warna mengikuti
 * status bucket, tooltip saat ditekan/di-scrub. Ringkasan TalkBack dibaca dari satu
 * contentDescription supaya 90 segmen nggak dibacakan satu per satu.
 */
@Composable
fun UptimeBar(
    buckets: List<SeriesBucket>,
    uptimePercent: Double?,
    incidentCount: Int,
    range: MonitorRange,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val progress = remember { Animatable(if (animationsEnabled) 0f else 1f) }
    LaunchedEffect(buckets, animationsEnabled) {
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

    val rangeDescription = stringResource(range.descriptionRes())
    val description = if (uptimePercent != null) {
        stringResource(
            R.string.detail_uptime_cd,
            formatPercent(uptimePercent),
            rangeDescription,
            incidentCount,
        )
    } else {
        stringResource(R.string.detail_uptime_cd_empty, rangeDescription, incidentCount)
    }

    var pressedIndex by remember(buckets) { mutableStateOf<Int?>(null) }
    var containerWidth by remember { mutableIntStateOf(0) }
    var tooltipWidth by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BarAreaHeight)
            .onSizeChanged { containerWidth = it.width }
            .clearAndSetSemantics { contentDescription = description },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .align(Alignment.BottomStart)
                .pointerInput(buckets) {
                    if (buckets.isEmpty()) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun indexAt(x: Float): Int {
                            val fraction = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 0.9999f)
                            return (fraction * buckets.size).toInt().coerceIn(0, buckets.lastIndex)
                        }
                        pressedIndex = indexAt(down.position.x)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            pressedIndex = indexAt(change.position.x)
                            if (!change.pressed) break
                        }
                        pressedIndex = null
                    }
                },
        ) {
            if (buckets.isEmpty()) return@Canvas
            val count = buckets.size
            // Gap proporsional biar 90 segmen tetap kebaca di layar sempit tanpa jadi garis rambut.
            val gap = size.width / count * 0.3f
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(0.5f)
            val radius = CornerRadius((barWidth / 2f).coerceAtMost(2.dp.toPx()))
            val slot = barWidth + gap
            val selected = pressedIndex

            val revealRight = (size.width + gap) * progress.value
            clipRect(right = revealRight.coerceAtMost(size.width)) {
                if (selected != null && selected in buckets.indices) {
                    drawRoundRect(
                        color = colors.onSurface.copy(alpha = 0.12f),
                        topLeft = Offset(selected * slot - gap / 2f, 0f),
                        size = Size(slot, size.height),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                }
                buckets.forEachIndexed { index, bucket ->
                    val color = when (bucket.status) {
                        BucketStatus.UP -> colors.up
                        BucketStatus.DEGRADED -> colors.degraded
                        BucketStatus.DOWN -> colors.down
                        BucketStatus.NODATA -> colors.paused
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(index * slot, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = radius,
                    )
                }
            }
            if (selected != null && selected in buckets.indices) {
                // Outline tipis di sekitar slot terpilih biar posisi jari kelihatan saat scrub.
                drawRoundRect(
                    color = colors.onSurface.copy(alpha = 0.75f),
                    topLeft = Offset(selected * slot - gap / 2f, 0f),
                    size = Size(slot, size.height),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }

        pressedIndex?.let { index ->
            val bucket = buckets.getOrNull(index) ?: return@let
            val statusLabel = when (bucket.status) {
                BucketStatus.UP -> stringResource(R.string.status_up)
                BucketStatus.DEGRADED -> stringResource(R.string.status_degraded)
                BucketStatus.DOWN -> stringResource(R.string.status_down)
                BucketStatus.NODATA -> stringResource(R.string.detail_uptime_nodata)
            }
            val tooltipText = stringResource(
                R.string.detail_uptime_tooltip,
                formatUptimeTooltipTime(bucket.startMillis, range),
                formatUptimeTooltipTime(bucket.endMillis, range),
                statusLabel,
            )
            val tooltipShape = RoundedCornerShape(8.dp)
            val slotCenter = containerWidth.toFloat() / buckets.size * (index + 0.5f)
            val tooltipX = (slotCenter - tooltipWidth / 2f)
                .coerceIn(0f, (containerWidth - tooltipWidth).coerceAtLeast(0).toFloat())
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
}

@ThemePreviews
@Composable
private fun UptimeBarPreview() {
    val state = PreviewData.incidentDetailState
    UpWatchTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.upWatchColors.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            UptimeBar(
                buckets = state.series,
                uptimePercent = state.uptimePercent,
                incidentCount = state.incidents.size,
                range = state.range,
            )
            UptimeBar(
                buckets = PreviewData.downDetailState.series,
                uptimePercent = PreviewData.downDetailState.uptimePercent,
                incidentCount = PreviewData.downDetailState.incidents.size,
                range = PreviewData.downDetailState.range,
            )
            UptimeBar(
                buckets = PreviewData.emptyDetailState.series,
                uptimePercent = null,
                incidentCount = 0,
                range = MonitorRange.HOURS_24,
            )
        }
    }
}
