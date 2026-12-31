package com.upwatch.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.upwatch.app.R
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors

/**
 * Empty state (FR-15): ilustrasi radar + denyut digambar Canvas, judul, keterangan, dan CTA.
 * Bisa di-scroll supaya tetap kepakai saat font scale besar.
 */
@Composable
fun EmptyState(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.upWatchColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RadarPulseIllustration()
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Radar berputar pelan + garis denyut jantung; kalau animasi mati, sapuan diam di posisi tetap. */
@Composable
private fun RadarPulseIllustration(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val sweepState: State<Float>? = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "radarSweep")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "radarSweepAngle",
        )
    } else {
        null
    }

    Canvas(modifier = modifier.size(168.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension / 2f - 2.dp.toPx()
        val ringColor = colors.outline

        listOf(0.34f, 0.60f, 0.84f, 1f).forEach { fraction ->
            drawCircle(
                color = ringColor.copy(alpha = if (fraction == 1f) 1f else 0.65f),
                radius = maxRadius * fraction,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        drawLine(
            color = ringColor.copy(alpha = 0.45f),
            start = Offset(center.x - maxRadius, center.y),
            end = Offset(center.x + maxRadius, center.y),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = ringColor.copy(alpha = 0.45f),
            start = Offset(center.x, center.y - maxRadius),
            end = Offset(center.x, center.y + maxRadius),
            strokeWidth = 1.dp.toPx(),
        )

        rotate(degrees = sweepState?.value ?: 34f, pivot = center) {
            val topLeft = Offset(center.x - maxRadius, center.y - maxRadius)
            val arcSize = Size(maxRadius * 2f, maxRadius * 2f)
            drawArc(
                brush = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.78f to Color.Transparent,
                    0.93f to colors.accent.copy(alpha = 0.10f),
                    1.00f to colors.accent.copy(alpha = 0.34f),
                    center = center,
                ),
                startAngle = -70f,
                sweepAngle = 70f,
                useCenter = true,
                topLeft = topLeft,
                size = arcSize,
            )
            drawLine(
                color = colors.accent.copy(alpha = 0.85f),
                start = center,
                end = Offset(center.x + maxRadius, center.y),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Garis denyut menyeberang radar dikit di bawah pusat biar pusatnya tetap kebaca.
        val pulseY = center.y + maxRadius * 0.18f
        val pulsePath = Path().apply {
            moveTo(center.x - maxRadius * 0.92f, pulseY)
            lineTo(center.x - maxRadius * 0.42f, pulseY)
            lineTo(center.x - maxRadius * 0.28f, pulseY - maxRadius * 0.12f)
            lineTo(center.x - maxRadius * 0.14f, pulseY + maxRadius * 0.30f)
            lineTo(center.x + maxRadius * 0.04f, pulseY - maxRadius * 0.46f)
            lineTo(center.x + maxRadius * 0.20f, pulseY + maxRadius * 0.08f)
            lineTo(center.x + maxRadius * 0.32f, pulseY)
            lineTo(center.x + maxRadius * 0.92f, pulseY)
        }
        drawPath(
            path = pulsePath,
            color = colors.up,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        drawCircle(color = colors.accent.copy(alpha = 0.24f), radius = 6.dp.toPx(), center = center)
        drawCircle(color = colors.accent, radius = 3.dp.toPx(), center = center)
    }
}

@ThemePreviews
@Composable
private fun EmptyStatePreview() {
    UpWatchTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            EmptyState(
                title = stringResource(R.string.empty_title),
                description = stringResource(R.string.empty_body),
                actionLabel = stringResource(R.string.empty_cta),
                onAction = {},
            )
        }
    }
}
