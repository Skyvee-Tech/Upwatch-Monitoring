package com.upwatch.app.ui.v2.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.upwatch.app.data.local.AppBackgroundStore
import com.upwatch.app.domain.model.AppBackgroundOption
import com.upwatch.app.ui.theme.upWatchColors
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Latar belakang prosedural statis sesuai pilihan pengguna; warnanya mengikuti tema aktif.
 * Tidak memakai Brush/gradien: Aurora memakai 2-3 bola aksen lembut dari lingkaran berlapis.
 * Latar Polos menonaktifkan kaca (Glass turun ke Solid) lewat state di V2NavApp.
 */
@Composable
fun AppBackground(
    backgroundId: String,
    modifier: Modifier = Modifier,
    backgroundUpdatedAt: Long = 0L,
) {
    val c = MaterialTheme.upWatchColors
    val option = AppBackgroundOption.fromId(backgroundId)
    if (option == AppBackgroundOption.CUSTOM) {
        CustomPhotoBackground(updatedAt = backgroundUpdatedAt, modifier = modifier)
        return
    }
    Canvas(modifier.fillMaxSize().background(c.background)) {
        if (option == AppBackgroundOption.PLAIN) return@Canvas
        val alphaScale = when {
            c.amoled -> 0.55f
            c.dark -> 0.85f
            else -> 0.55f
        }
        when (option) {
            AppBackgroundOption.PLAIN, AppBackgroundOption.CUSTOM -> Unit
            AppBackgroundOption.AURORA -> {
                val ball = c.primary
                drawAmbientBall(
                    center = Offset(size.width * 0.10f, size.height * 0.08f),
                    radius = size.width * 0.60f,
                    color = ball,
                    alpha = 0.28f * alphaScale,
                )
                drawAmbientBall(
                    center = Offset(size.width * 0.95f, size.height * 0.36f),
                    radius = size.width * 0.52f,
                    color = ball,
                    alpha = 0.24f * alphaScale,
                )
                drawAmbientBall(
                    center = Offset(size.width * 0.28f, size.height * 0.96f),
                    radius = size.width * 0.55f,
                    color = ball,
                    alpha = 0.22f * alphaScale,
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
                        1 -> c.primary.copy(alpha = 0.09f * alphaScale)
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

/** Bola cahaya aksen lembut: lingkaran konsentris berlapis (pengganti gradien radial). */
private fun DrawScope.drawAmbientBall(center: Offset, radius: Float, color: Color, alpha: Float) {
    val steps = 20
    val layer = alpha / steps
    for (i in steps downTo 1) {
        drawCircle(
            color = color.copy(alpha = layer),
            radius = radius * (i / steps.toFloat()),
            center = center,
        )
    }
}

/** Foto latar pilihan pengguna dari penyimpanan internal; diberi scrim solid agar kartu & teks tetap terbaca. */
@Composable
private fun CustomPhotoBackground(updatedAt: Long, modifier: Modifier) {
    val c = MaterialTheme.upWatchColors
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, context, updatedAt) {
        value = withContext(Dispatchers.IO) {
            AppBackgroundStore.load(context)?.asImageBitmap()
        }
    }
    Box(modifier.fillMaxSize().background(c.background)) {
        val image = bitmap ?: return@Box
        Image(
            bitmap = image,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.background.copy(alpha = if (c.dark) 0.58f else 0.46f)),
        )
    }
}
