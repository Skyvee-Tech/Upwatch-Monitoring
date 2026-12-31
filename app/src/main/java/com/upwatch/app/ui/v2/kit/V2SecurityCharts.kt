package com.upwatch.app.ui.v2.kit

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upwatch.app.domain.logic.VisitorGlobe
import com.upwatch.app.domain.model.GlobeOrigin
import com.upwatch.app.domain.model.TrafficKind
import com.upwatch.app.domain.model.TrafficLiveBar
import com.upwatch.app.ui.theme.AppText
import com.upwatch.app.ui.theme.UpWatchColors
import com.upwatch.app.ui.theme.upWatchColors

/** Warna semantik grafik keamanan/trafik; dipakai bareng di layar dan legenda. */
internal fun trafficKindColor(kind: TrafficKind, c: UpWatchColors): Color = when (kind) {
    TrafficKind.HUMAN -> c.statusNormal
    TrafficKind.BOT -> c.statusSlow
    TrafficKind.AI -> c.statusDown
}

/** Grafik 24 batang aktivitas serangan: batang lonjakan (spike) merah, sisanya outline. */
@Composable
fun ThreatActivityChart(
    bars: List<Int>,
    spikes: Set<Int>,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val maxValue = (bars.maxOrNull() ?: 1).coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth().height(96.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEachIndexed { index, value ->
            val fraction = (value.toFloat() / maxValue).coerceIn(0.08f, 1f)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (index in spikes) c.statusDown else c.outline),
            )
        }
    }
}

/** Bar proporsi bertumpuk Manusia / Bot / AI (tinggi 10dp, ujung membulat). */
@Composable
fun TrafficProportionBar(
    humanPercent: Int,
    botPercent: Int,
    aiPercent: Int,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(c.surfaceContainerHigh),
    ) {
        if (humanPercent > 0) {
            Box(Modifier.weight(humanPercent.toFloat()).fillMaxHeight().background(c.statusNormal))
        }
        if (botPercent > 0) {
            Box(Modifier.weight(botPercent.toFloat()).fillMaxHeight().background(c.statusSlow))
        }
        if (aiPercent > 0) {
            Box(Modifier.weight(aiPercent.toFloat()).fillMaxHeight().background(c.statusDown))
        }
    }
}

/**
 * Grafik live 24 batang req/dtk dengan label sumbu Y (0/100/200) dan X (-36 dtk .. Sekarang).
 * Warna batang mengikuti jenis trafik (Manusia/Bot/AI), sama seperti desain Stitch.
 */
@Composable
fun TrafficLiveChart(
    bars: List<TrafficLiveBar>,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    val gridDash = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(112.dp)) {
            Column(
                modifier = Modifier.width(24.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                listOf("200", "100", "0").forEach { label ->
                    Text(
                        label,
                        style = AppText.monoXs.copy(fontSize = 10.sp, lineHeight = 11.sp),
                        color = c.onSurfaceMuted,
                        textAlign = TextAlign.End,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Canvas(Modifier.weight(1f).fillMaxHeight()) {
                val bottomY = size.height - 1.dp.toPx()
                val plotHeight = bottomY
                // Grid putus-putus di 100 & 200, garis dasar solid.
                listOf(0f, plotHeight / 2f).forEach { y ->
                    drawLine(
                        color = c.outline.copy(alpha = 0.6f),
                        start = Offset(0f, y + 0.5.dp.toPx()),
                        end = Offset(size.width, y + 0.5.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = gridDash,
                    )
                }
                drawLine(
                    color = c.outline,
                    start = Offset(0f, bottomY),
                    end = Offset(size.width, bottomY),
                    strokeWidth = 1.dp.toPx(),
                )
                if (bars.isEmpty()) return@Canvas
                val slot = size.width / bars.size
                val gap = 3.dp.toPx()
                val barWidth = (slot - gap).coerceAtLeast(1f)
                val radius = 2.dp.toPx()
                val zero = CornerRadius.Zero
                bars.forEachIndexed { index, bar ->
                    val fraction = (bar.rps / 200f).coerceIn(0.06f, 0.98f)
                    val height = fraction * plotHeight
                    val left = index * slot + (slot - barWidth) / 2f
                    val top = bottomY - height
                    val color = trafficKindColor(bar.kind, c)
                    val alpha = if (index == bars.lastIndex) 1f else 0.8f
                    val path = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(left, top, left + barWidth, bottomY),
                                topLeft = CornerRadius(radius, radius),
                                topRight = CornerRadius(radius, radius),
                                bottomLeft = zero,
                                bottomRight = zero,
                            ),
                        )
                    }
                    drawPath(path, color.copy(alpha = alpha))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().padding(start = 30.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("-36 dtk", "-18 dtk", "Sekarang").forEach { label ->
                Text(
                    label,
                    style = AppText.monoXs.copy(fontSize = 10.sp, lineHeight = 12.sp),
                    color = c.onSurfaceMuted,
                )
            }
        }
    }
}

/**
 * Globe ortografis 240x240: titik daratan, graticule, dan titik asal pengunjung.
 * Bisa di-drag; berputar otomatis 14°/dtk saat tidak disentuh. Koordinat tampil di kanan bawah.
 */
@Composable
fun TrafficGlobe(
    origins: List<GlobeOrigin>,
    modifier: Modifier = Modifier,
) {
    val c = MaterialTheme.upWatchColors
    var rotLon by remember { mutableFloatStateOf(95f) }
    var rotLat by remember { mutableFloatStateOf(8f) }
    var dragging by remember { mutableStateOf(false) }
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
    }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            if (!dragging) {
                val dt = (now - last) / 1_000_000_000f
                rotLon = VisitorGlobe.normalizeLon((rotLon + dt * 14f).toDouble()).toFloat()
            }
            last = now
        }
    }

    Box(modifier = modifier.size(240.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            rotLon = (rotLon - dragAmount.x * 0.65f).coerceIn(-540f, 540f)
                            rotLat = (rotLat + dragAmount.y * 0.5f).coerceIn(-60f, 60f)
                        },
                    )
                },
        ) {
            val center = Offset(VisitorGlobe.CENTER, VisitorGlobe.CENTER)
            val radius = VisitorGlobe.RADIUS
            val lon = rotLon.toDouble()
            val lat = rotLat.toDouble()

            drawCircle(c.surface, radius = radius, center = center)
            drawCircle(c.outline, radius = radius, center = center, style = Stroke(width = 1.dp.toPx()))

            // Graticule: paralel -45/0/45 dan meridian tiap 45 derajat.
            val gridStroke = Stroke(width = 0.75.dp.toPx())
            listOf(-45.0, 0.0, 45.0).forEach { gLat ->
                val path = Path()
                var started = false
                var gLon = -180.0
                while (gLon <= 180.0) {
                    val p = VisitorGlobe.project(gLat, gLon, lat, lon)
                    if (p != null) {
                        if (!started) {
                            path.moveTo(p.x, p.y)
                            started = true
                        } else {
                            path.lineTo(p.x, p.y)
                        }
                    } else {
                        started = false
                    }
                    gLon += 6.0
                }
                drawPath(path, c.surfaceContainerHigh, style = gridStroke)
            }
            var gLon = -135.0
            while (gLon <= 180.0) {
                val path = Path()
                var started = false
                var gLat = -84.0
                while (gLat <= 84.0) {
                    val p = VisitorGlobe.project(gLat, gLon, lat, lon)
                    if (p != null) {
                        if (!started) {
                            path.moveTo(p.x, p.y)
                            started = true
                        } else {
                            path.lineTo(p.x, p.y)
                        }
                    } else {
                        started = false
                    }
                    gLat += 6.0
                }
                drawPath(path, c.surfaceContainerHigh, style = gridStroke)
                gLon += 45.0
            }

            // Titik daratan.
            val dotRadius = 1.3.dp.toPx()
            for ((dLat, dLon) in VisitorGlobe.landPoints) {
                val p = VisitorGlobe.project(dLat, dLon, lat, lon) ?: continue
                drawCircle(c.onSurfaceMuted, radius = dotRadius, center = Offset(p.x, p.y))
            }

            // Titik asal pengunjung + label kode negara.
            labelPaint.color = c.onSurface.toArgb()
            labelPaint.textSize = 9.sp.toPx()
            val ringColor = c.background
            val ringGap = 2.dp.toPx()
            origins.forEach { origin ->
                val p = VisitorGlobe.project(origin.lat, origin.lon, lat, lon) ?: return@forEach
                val r = origin.radius.dp.toPx()
                val color = trafficKindColor(origin.kind, c)
                val pos = Offset(p.x, p.y)
                drawCircle(ringColor, radius = r + ringGap, center = pos)
                drawCircle(color, radius = r, center = pos)
                if (origin.showLabel && p.z > 0.35f) {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawText(origin.code, p.x + r + 3.dp.toPx(), p.y + 3.dp.toPx(), labelPaint)
                    }
                }
            }
            drawCircle(c.outline, radius = radius, center = center, style = Stroke(width = 1.dp.toPx()))
        }
        Text(
            VisitorGlobe.formatCoordinate(rotLat.toDouble(), rotLon.toDouble()),
            style = AppText.monoXs.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = c.onSurfaceMuted,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 2.dp),
        )
    }
}

/** Swatch legenda kecil 2x2dp membulat. */
@Composable
internal fun LegendSwatch(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(8.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(color),
    )
}

/** Garis putus-putus horizontal kecil (dipakai di legenda grafik bila perlu). */
@Composable
internal fun LegendDash(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 10.dp, height = 2.dp)) {
        drawLine(
            color,
            Offset(0f, size.height / 2f),
            Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
