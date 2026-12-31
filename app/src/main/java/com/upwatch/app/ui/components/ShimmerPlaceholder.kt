package com.upwatch.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.upwatch.app.ui.theme.ThemePreviews
import com.upwatch.app.ui.theme.UpWatchTheme
import com.upwatch.app.ui.theme.upWatchColors

/**
 * Kerangka loading dengan sapuan shimmer 1,5 dtk (FR-15); kalau animasi sistem mati,
 * tampil sebagai blok statis. Progress dibaca di fase draw supaya nggak recompose tiap frame.
 */
@Composable
fun ShimmerPlaceholder(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    val colors = MaterialTheme.upWatchColors
    val animationsEnabled = rememberAnimationsEnabled()
    val progressState: State<Float>? = if (animationsEnabled) {
        val transition = rememberInfiniteTransition(label = "shimmer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "shimmerProgress",
        )
    } else {
        null
    }
    val base = colors.surfaceElevated
    val highlight = colors.onSurface.copy(alpha = 0.07f)
    val borderColor = colors.outline.copy(alpha = 0.75f)

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(base)
                val progress = progressState?.value
                if (progress != null) {
                    val sweep = size.width.coerceAtLeast(1f) * 0.6f
                    val startX = -sweep + (size.width + sweep) * progress
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, highlight, Color.Transparent),
                            start = Offset(startX, 0f),
                            end = Offset(startX + sweep, 0f),
                        ),
                    )
                }
            }
            .border(1.dp, borderColor, shape),
    )
}

@ThemePreviews
@Composable
private fun ShimmerPlaceholderPreview() {
    UpWatchTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ShimmerPlaceholder(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                shape = RoundedCornerShape(20.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerPlaceholder(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = RoundedCornerShape(16.dp),
                )
                ShimmerPlaceholder(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = RoundedCornerShape(16.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerPlaceholder(
                    modifier = Modifier
                        .width(72.dp)
                        .height(36.dp),
                    shape = RoundedCornerShape(percent = 50),
                )
                ShimmerPlaceholder(
                    modifier = Modifier
                        .width(64.dp)
                        .height(36.dp),
                    shape = RoundedCornerShape(percent = 50),
                )
                ShimmerPlaceholder(
                    modifier = Modifier
                        .width(80.dp)
                        .height(36.dp),
                    shape = RoundedCornerShape(percent = 50),
                )
            }
            ShimmerPlaceholder(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                shape = RoundedCornerShape(20.dp),
            )
        }
    }
}
