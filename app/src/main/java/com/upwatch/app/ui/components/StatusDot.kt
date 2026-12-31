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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors

/**
 * Titik status dengan ring berdenyut (PRD §10.5): UP pelan ±2 dtk, DOWN cepat ±1 dtk,
 * DEGRADED di antaranya; PAUSED/UNKNOWN diam. Ring statis kalau animasi sistem dimatikan.
 */
@Composable
fun StatusDot(
    status: MonitorDisplayStatus,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    contentDescription: String? = null,
) {
    val statusColor = status.color
    val periodMs = when (status) {
        MonitorDisplayStatus.UP -> 2_000
        MonitorDisplayStatus.DEGRADED -> 1_500
        MonitorDisplayStatus.DOWN -> 1_000
        MonitorDisplayStatus.PAUSED, MonitorDisplayStatus.UNKNOWN -> null
    }
    val animationsEnabled = rememberAnimationsEnabled()
    // Simpan sebagai State biar progress dibaca di fase draw, bukan memicu recomposition tiap frame.
    val pulseState: State<Float>? = if (periodMs != null && animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "statusDotPulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            // Linear biar ring mengembang konstan; periodenya yang bikin terasa pelan/cepat.
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = periodMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "statusDotProgress",
        )
    } else {
        null
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
    ) {
        val pulse = pulseState?.value
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val coreRadius = this.size.minDimension * 0.19f
        val maxRingRadius = this.size.minDimension / 2f - 1.dp.toPx()
        val strokeWidth = 1.5.dp.toPx()

        if (pulse != null) {
            val ringRadius = coreRadius + 2.dp.toPx() + (maxRingRadius - coreRadius - 2.dp.toPx()) * pulse
            drawCircle(
                color = statusColor.copy(alpha = (1f - pulse) * 0.6f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = strokeWidth),
            )
        } else {
            drawCircle(
                color = statusColor.copy(alpha = 0.28f),
                radius = coreRadius + 3.dp.toPx(),
                center = center,
                style = Stroke(width = strokeWidth),
            )
        }

        // Glow tipis di inti (PRD §10.1) + titik inti.
        val glowRadius = coreRadius * 2.6f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(statusColor.copy(alpha = 0.32f), Color.Transparent),
                center = center,
                radius = glowRadius,
            ),
            radius = glowRadius,
            center = center,
        )
        drawCircle(color = statusColor, radius = coreRadius, center = center)
    }
}

@ThemePreviews
@Composable
private fun StatusDotPreview() {
    UpWatchTheme {
        Row(
            modifier = Modifier
                .background(MaterialTheme.upWatchColors.surface)
                .padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MonitorDisplayStatus.entries.forEach { status ->
                StatusDot(status = status, size = 28.dp)
            }
        }
    }
}
