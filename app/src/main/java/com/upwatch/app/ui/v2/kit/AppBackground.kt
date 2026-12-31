package com.upwatch.app.ui.v2.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.upwatch.app.domain.model.AppBackgroundOption
import com.upwatch.app.ui.theme.upWatchColors
import kotlin.math.PI
import kotlin.math.sin

/** Latar belakang prosedural statis sesuai pilihan pengguna; warnanya mengikuti tema aktif. */
@Composable
fun AppBackground(
    backgroundId: String,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val option = AppBackgroundOption.fromId(backgroundId)
    Canvas(modifier.fillMaxSize().background(c.background)) {
        if (option == AppBackgroundOption.PLAIN) return@Canvas
        val alphaScale = when {
            c.amoled -> 0.55f
            c.dark -> 0.85f
            else -> 0.55f
        }
        when (option) {
            AppBackgroundOption.PLAIN -> Unit
            AppBackgroundOption.AURORA -> {
                val accent = c.primary.copy(alpha = 0.20f * alphaScale)
                val cool = c.statusNormal.copy(alpha = 0.13f * alphaScale)
                val warm = c.statusSlow.copy(alpha = 0.10f * alphaScale)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(accent, Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.10f),
                        radius = size.width * 0.95f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(cool, Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.34f),
                        radius = size.width * 0.80f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(warm, Color.Transparent),
                        center = Offset(size.width * 0.30f, size.height * 0.95f),
                        radius = size.width * 0.85f,
                    ),
                )
            }
            AppBackgroundOption.GRID -> {
                val spacing = 28.dp.toPx()
                val line = c.outline.copy(alpha = if (c.dark) 0.55f else 0.80f)
                val strong = c.outline.copy(alpha = if (c.dark) 0.90f else 1f)
                var x = 0f
                var index = 0
                while (x <= size.width) {
                    drawLine(
                        color = if (index % 4 == 0) strong else line,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = if (index % 4 == 0) 1.2.dp.toPx() else 0.8.dp.toPx(),
                    )
                    x += spacing
                    index++
                }
                var y = 0f
                index = 0
                while (y <= size.height) {
                    drawLine(
                        color = if (index % 4 == 0) strong else line,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = if (index % 4 == 0) 1.2.dp.toPx() else 0.8.dp.toPx(),
                    )
                    y += spacing
                    index++
                }
            }
            AppBackgroundOption.WAVES -> {
                val stroke = 1.4.dp.toPx()
                repeat(5) { band ->
                    val baseY = size.height * (0.16f + band * 0.17f)
                    val amplitude = size.height * (0.025f + band * 0.004f)
                    val wavelength = size.width * (0.95f + band * 0.12f)
                    val path = Path()
                    val steps = 48
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val x = size.width * t
                        val y = baseY + sin((t * 2f * PI + band * 0.7f)).toFloat() * amplitude
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    val color = when (band % 3) {
                        0 -> c.primary.copy(alpha = 0.14f * alphaScale)
                        1 -> c.statusNormal.copy(alpha = 0.10f * alphaScale)
                        else -> c.outline.copy(alpha = if (c.dark) 0.75f * alphaScale else 0.9f)
                    }
                    drawPath(path, color = color, style = Stroke(width = stroke))
                }
            }
            AppBackgroundOption.DOTS -> {
                val spacing = 24.dp.toPx()
                val radius = 1.3.dp.toPx()
                val dot = c.onSurfaceMuted.copy(alpha = (if (c.dark) 0.22f else 0.20f) * alphaScale)
                val accentEvery = 4
                var row = 0
                var y = spacing / 2f
                while (y <= size.height) {
                    var col = 0
                    var x = spacing / 2f
                    while (x <= size.width) {
                        val isAccent = row % accentEvery == 0 && col % accentEvery == 0
                        drawCircle(
                            color = if (isAccent) c.primary.copy(alpha = 0.32f * alphaScale) else dot,
                            radius = if (isAccent) radius * 1.4f else radius,
                            center = Offset(x, y),
                        )
                        x += spacing
                        col++
                    }
                    y += spacing
                    row++
                }
            }
        }
    }
}
