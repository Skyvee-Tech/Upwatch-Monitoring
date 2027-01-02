package com.upwatch.app.ui.v2.kit

import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.upwatch.app.ui.theme.upWatchColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/** Tingkat permukaan: [Glass] memakai blur backdrop (API 31+), [Solid] selalu opaque. */
enum class GlassLevel { Glass, Solid }

/** Tampilan akhir sebuah permukaan setelah aturan fallback diterapkan. */
internal enum class GlassRendering { Blur, Translucent, Solid }

/**
 * Tentukan tampilan permukaan dari level, nesting, izin efek, dan dukungan platform.
 * Murni supaya aturan fallback bisa diuji di JVM tanpa perangkat.
 * API < 31 (atau Haze tidak tersedia) memakai [GlassRendering.Translucent]: bentuk, tint, dan rim sama tanpa blur.
 */
internal fun resolveGlassRendering(
    level: GlassLevel,
    nested: Boolean,
    effectsEnabled: Boolean,
    blurSupported: Boolean,
    hazeAvailable: Boolean,
): GlassRendering = when {
    level == GlassLevel.Solid || nested || !effectsEnabled -> GlassRendering.Solid
    blurSupported && hazeAvailable -> GlassRendering.Blur
    else -> GlassRendering.Translucent
}

/** State Haze bersama untuk seluruh layar; satu-satunya sumber backdrop ada di lapisan AppBackground. */
internal val LocalHazeState = compositionLocalOf<HazeState?> { null }

/** False saat latar Polos, Kurangi efek visual, hemat baterai, atau kontras tinggi aktif. */
internal val LocalGlassEffectsEnabled = compositionLocalOf { true }

/** Gaya blur bersama supaya semua permukaan kaca memakai konfigurasi identik. */
internal val LocalGlassBlurStyle = compositionLocalOf<HazeBlurStyle?> { null }

/** True di dalam permukaan kaca; kaca di dalam kaca turun ke Solid. */
internal val LocalInGlassSurface = compositionLocalOf { false }

/** Tinggi pill dock aktual (tanpa margin dan inset sistem). */
val DockHeight: Dp = 64.dp

/** Jarak tepi atas/bawah dock ke tepi layar/inset. */
val DockEdgePadding: Dp = 12.dp

/** Padding bawah konten tab = tinggi dock + margin + inset navigasi sistem. */
@Composable
fun rememberTabContentBottomPadding(): Dp {
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return DockHeight + DockEdgePadding * 2 + navInset
}

/** Gaya blur bersama: blur 18dp + saturasi backdrop sedikit dinaikkan. */
@Composable
internal fun rememberGlassBlurStyle(): HazeBlurStyle = remember {
    val saturation = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.18f) })
    HazeBlurStyle {
        blurEnabled(true)
        blurRadius(18.dp)
        noiseFactor(0f)
        backgroundColor(Color.Transparent)
        colorEffects(listOf(HazeColorEffect.colorFilter(saturation)))
    }
}

/**
 * Pantau hemat baterai dan kontras tinggi sistem; saat aktif kaca otomatis opaque.
 * Perubahan disimak lewat broadcast PowerManager dan ContentObserver Settings.Secure.
 */
@Composable
internal fun rememberSystemGlassSuppression(): Boolean {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val powerManager = remember(context) {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    var suppressed by remember(context) {
        mutableStateOf(readSystemGlassSuppression(powerManager, resolver))
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                suppressed = readSystemGlassSuppression(powerManager, resolver)
            }
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                suppressed = readSystemGlassSuppression(powerManager, resolver)
            }
        }
        runCatching {
            resolver.registerContentObserver(
                Settings.Secure.getUriFor("high_text_contrast_enabled"),
                false,
                observer,
            )
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }
    return suppressed
}

private fun readSystemGlassSuppression(pm: PowerManager?, resolver: ContentResolver): Boolean =
    pm?.isPowerSaveMode == true || runCatching {
        Settings.Secure.getInt(resolver, "high_text_contrast_enabled", 0) != 0
    }.getOrDefault(false)

/**
 * Satu-satunya permukaan kartu/chip/banner/modal/dock.
 * [Glass] = blur backdrop (Haze) + saturasi + tint tipis + rim 1dp kiri-atas + kilau atas;
 * [Solid] = isian token opaque + border 1dp + garis kilau atas, tanpa blur.
 * Semua Brush/gradien permukaan hanya hidup di file ini.
 */
@Composable
internal fun Modifier.glassSurface(
    level: GlassLevel,
    shape: Shape,
    tint: Color? = null,
    border: Color? = null,
    fillAlphaScale: Float? = null,
): Modifier {
    val c = MaterialTheme.upWatchColors
    val hazeState = LocalHazeState.current
    val blurStyle = LocalGlassBlurStyle.current ?: rememberGlassBlurStyle()
    val rendering = resolveGlassRendering(
        level = level,
        nested = LocalInGlassSurface.current,
        effectsEnabled = LocalGlassEffectsEnabled.current,
        blurSupported = Build.VERSION.SDK_INT >= 31,
        hazeAvailable = hazeState != null,
    )
    val sheen = if (c.dark) c.onSurface else c.surface
    val base = tint ?: when (rendering) {
        GlassRendering.Solid -> c.surfaceContainer
        GlassRendering.Blur, GlassRendering.Translucent -> c.surfaceContainerHigh
    }
    val fillScale = fillAlphaScale?.coerceIn(0f, 1f)
    val paint = GlassPaint(
        dark = c.dark,
        amoled = c.amoled,
        base = base,
        rim = border ?: c.outline,
        sheen = sheen,
        fillAlphaScale = fillScale,
    )
    // Opasitas permukaan ikut menipiskan lapisan blur Haze, bukan cuma tint.
    val scaledBlurStyle = remember(blurStyle, fillScale) {
        if (fillScale == null || fillScale >= 1f) blurStyle else blurStyle.then { alpha(fillScale) }
    }
    return when (rendering) {
        GlassRendering.Blur -> {
            clip(shape)
                .hazeBlur(
                    input = HazeInput.Sources(checkNotNull(hazeState)),
                    style = scaledBlurStyle,
                    performanceMode = HazePerformanceMode.Balanced,
                )
                .drawBehind { drawGlass(shape, paint, rendering) }
        }
        GlassRendering.Translucent, GlassRendering.Solid -> {
            clip(shape).drawBehind { drawGlass(shape, paint, rendering) }
        }
    }
}

private class GlassPaint(
    val dark: Boolean,
    val amoled: Boolean,
    val base: Color,
    val rim: Color,
    val sheen: Color,
    val fillAlphaScale: Float?,
)

/**
 * Opasitas isian saat [fillAlphaScale] diisi pemanggil (mis. slider opasitas dock).
 * Dipetakan ke rentang yang menjaga kontras teks di atas foto latar apa pun, sementara
 * `null` tetap memakai tingkat kaca bawaan per jenis rendering.
 */
internal fun controlledGlassFillAlpha(dark: Boolean, amoled: Boolean, fillAlphaScale: Float): Float {
    val scale = fillAlphaScale.coerceIn(0f, 1f)
    val min = if (dark) 0.68f else 0.58f
    val max = when {
        amoled -> 0.92f
        dark -> 0.90f
        else -> 0.92f
    }
    return min + (max - min) * scale
}

private fun DrawScope.drawGlass(shape: Shape, p: GlassPaint, rendering: GlassRendering) {
    val outline = shape.createOutline(size, layoutDirection, this)
    val layerScale = p.fillAlphaScale ?: 1f
    when (rendering) {
        GlassRendering.Solid -> {
            val solidAlpha = p.fillAlphaScale?.let {
                controlledGlassFillAlpha(p.dark, p.amoled, it)
            } ?: p.base.alpha
            drawOutline(outline = outline, color = p.base.copy(alpha = solidAlpha))
            val topEdge = Brush.horizontalGradient(
                colors = listOf(
                    p.sheen.copy(alpha = (if (p.dark) 0.16f else 0.60f) * layerScale),
                    Color.Transparent,
                ),
                startX = 0f,
                endX = size.width,
            )
            drawLine(
                brush = topEdge,
                start = Offset(size.width * 0.06f, 0.5.dp.toPx()),
                end = Offset(size.width * 0.94f, 0.5.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
            drawOutline(
                outline = outline,
                color = p.rim.copy(alpha = p.rim.alpha * layerScale),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        GlassRendering.Blur, GlassRendering.Translucent -> {
            val fillAlpha = p.fillAlphaScale?.let {
                controlledGlassFillAlpha(p.dark, p.amoled, it)
            } ?: if (rendering == GlassRendering.Blur) {
                when {
                    p.amoled -> 0.42f
                    p.dark -> 0.34f
                    else -> 0.42f
                }
            } else {
                when {
                    p.amoled -> 0.97f
                    p.dark -> 0.96f
                    else -> 0.96f
                }
            }
            drawOutline(outline = outline, color = p.base.copy(alpha = fillAlpha))
            // Kilau atas lembut dari tepi atas ke tengah.
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        p.sheen.copy(alpha = (if (p.dark) 0.10f else 0.42f) * layerScale),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.45f,
                ),
            )
            // Rim 1dp: terang di kiri-atas, memudar ke transparan di kanan-bawah.
            drawOutline(
                outline = outline,
                brush = Brush.linearGradient(
                    colors = listOf(
                        p.sheen.copy(alpha = (if (p.dark) 0.42f else 0.90f) * layerScale),
                        Color.Transparent,
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }
}

/**
 * Pembungkus [GlassSurface] untuk konten bebas (mis. modal/dock).
 * Anak di dalam permukaan Glass otomatis dianggap bertingkat sehingga kaca tidak menumpuk kaca.
 */
@Composable
fun GlassSurface(
    level: GlassLevel,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    tint: Color? = null,
    border: Color? = null,
    fillAlphaScale: Float? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val nested = LocalInGlassSurface.current
    // Hitung modifier di luar provider supaya permukaan ini membaca nesting milik induknya, bukan dirinya sendiri.
    val surfaceModifier = modifier.glassSurface(
        level = level,
        shape = shape,
        tint = tint,
        border = border,
        fillAlphaScale = fillAlphaScale,
    )
    CompositionLocalProvider(LocalInGlassSurface provides (nested || level == GlassLevel.Glass)) {
        Box(
            modifier = surfaceModifier,
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}
